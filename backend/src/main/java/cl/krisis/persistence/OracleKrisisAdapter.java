package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import org.springframework.context.annotation.Profile;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.core.simple.SimpleJdbcInsert;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.sql.DataSource;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.sql.CallableStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Oracle-backed persistence adapter for the relational KRISIS schema.
 * Audio blobs are deliberately excluded: they remain in browser IndexedDB.
 * Catalog metadata is read from Oracle for this integration phase; it can later
 * move behind CatalogRepositoryPort to MongoDB without changing the REST API.
 */
@Repository
@Profile("oracle")
public class OracleKrisisAdapter implements KrisisRepositoryPort {
    private static final Logger log = LoggerFactory.getLogger(OracleKrisisAdapter.class);
    private static final int SESSION_HOURS = 12;
    private static final int PREMIUM_DEMO_PRICE = 4990; // Existing prototype value; confirm before real billing.

    private final JdbcTemplate jdbc;
    private final DataSource dataSource;
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final SecureRandom secureRandom = new SecureRandom();

    private final SimpleJdbcInsert userInsert;
    private final SimpleJdbcInsert playlistInsert;
    private final SimpleJdbcInsert inventoryInsert;
    private final SimpleJdbcInsert paymentMethodInsert;
    private final SimpleJdbcInsert transactionInsert;
    private final SimpleJdbcInsert streamInsert;
    private final SimpleJdbcInsert localTrackInsert;
    private final SimpleJdbcInsert localHistoryInsert;

    public OracleKrisisAdapter(JdbcTemplate jdbc, DataSource dataSource) {
        this.jdbc = jdbc;
        this.dataSource = dataSource;
        this.userInsert = new SimpleJdbcInsert(dataSource)
            .withTableName("USUARIO")
            // Explicitly omit FECHA_REGISTRO and FECHA_INICIO_MEMBRESIA so
            // Oracle applies their DEFAULT SYSTIMESTAMP values.
            .usingColumns("NOMBRE_USUARIO", "EMAIL", "PASSWORD", "FECHA_NACIMIENTO",
                "PAIS_ID_PAIS", "ES_PREMIUM", "COSMETICO_ID")
            .usingGeneratedKeyColumns("ID_USUARIO");
        this.playlistInsert = new SimpleJdbcInsert(dataSource).withTableName("PLAYLIST").usingGeneratedKeyColumns("ID_PLAYLIST");
        this.inventoryInsert = new SimpleJdbcInsert(dataSource).withTableName("INVENTARIO_USUARIO").usingGeneratedKeyColumns("ID");
        this.paymentMethodInsert = new SimpleJdbcInsert(dataSource).withTableName("METODO_PAGO").usingGeneratedKeyColumns("ID_METODO_PAGO");
        this.transactionInsert = new SimpleJdbcInsert(dataSource).withTableName("TRANSACCION_PAGO").usingGeneratedKeyColumns("ID_PAGO");
        this.streamInsert = new SimpleJdbcInsert(dataSource).withTableName("STREAM_LOG").usingGeneratedKeyColumns("ID_LOG");
        this.localTrackInsert = new SimpleJdbcInsert(dataSource).withTableName("ARCHIVO_LOCAL_USUARIO")
            .usingColumns("ID_USUARIO", "HASH_SHA256", "NOMBRE_ARCHIVO", "TITULO", "ARTISTA", "ALBUM", "GENERO", "TIPO_MIME", "TAMANO_BYTES", "DURACION_SEGUNDOS")
            .usingGeneratedKeyColumns("ID_ARCHIVO_LOCAL");
        this.localHistoryInsert = new SimpleJdbcInsert(dataSource).withTableName("HISTORIAL_ARCHIVO_LOCAL")
            .usingColumns("ID_USUARIO", "ARCHIVO_LOCAL_ID", "SEGUNDOS_REPRODUCIDOS")
            .usingGeneratedKeyColumns("ID_REPRODUCCION");
    }

    // ---------------------------------------------------------------------
    // Catalogo relacional temporal: se migrara a MongoDB en la siguiente etapa.
    // ---------------------------------------------------------------------

    private static final String SONG_SELECT = """
        SELECT c.id_cancion, c.titulo, c.duracion_segundos, c.es_explicita,
               c.fecha_lanzamiento_oficial, al.titulo AS album,
               (SELECT LISTAGG(ar.nombre_artistico, ' / ') WITHIN GROUP (ORDER BY ar.nombre_artistico)
                  FROM cancion_artista ca JOIN artista ar ON ar.id_artista = ca.artista_id_artista
                 WHERE ca.cancion_id_cancion = c.id_cancion) AS artists_text,
               (SELECT LISTAGG(TO_CHAR(ar.id_artista), ',') WITHIN GROUP (ORDER BY ar.id_artista)
                  FROM cancion_artista ca JOIN artista ar ON ar.id_artista = ca.artista_id_artista
                 WHERE ca.cancion_id_cancion = c.id_cancion) AS artist_ids,
               (SELECT LISTAGG(g.nombre, ' / ') WITHIN GROUP (ORDER BY g.nombre)
                  FROM cancion_genero cg JOIN genero g ON g.id_genero = cg.genero_id_genero
                 WHERE cg.cancion_id_cancion = c.id_cancion) AS genres_text,
               (SELECT LISTAGG(TO_CHAR(g.id_genero), ',') WITHIN GROUP (ORDER BY g.id_genero)
                  FROM cancion_genero cg JOIN genero g ON g.id_genero = cg.genero_id_genero
                 WHERE cg.cancion_id_cancion = c.id_cancion) AS genre_ids
          FROM cancion c JOIN album al ON al.id_album = c.id_album
        """;

    @Override
    public List<SongDto> findSongs(String q, String genre) {
        String normalizedQuery = blankToNull(q);
        String normalizedGenre = blankToNull(genre);
        StringBuilder sql = new StringBuilder(SONG_SELECT).append(" WHERE 1=1 ");
        List<Object> args = new ArrayList<>();
        if (normalizedQuery != null) {
            String pattern = "%" + normalizedQuery.toUpperCase(Locale.ROOT) + "%";
            sql.append(" AND (UPPER(c.titulo) LIKE ? OR EXISTS (SELECT 1 FROM cancion_artista ca JOIN artista ar ON ar.id_artista=ca.artista_id_artista WHERE ca.cancion_id_cancion=c.id_cancion AND UPPER(ar.nombre_artistico) LIKE ?) OR UPPER(al.titulo) LIKE ?) ");
            args.add(pattern); args.add(pattern); args.add(pattern);
        }
        if (normalizedGenre != null) {
            sql.append(" AND EXISTS (SELECT 1 FROM cancion_genero cg JOIN genero g ON g.id_genero=cg.genero_id_genero WHERE cg.cancion_id_cancion=c.id_cancion AND UPPER(g.nombre)=UPPER(?)) ");
            args.add(normalizedGenre);
        }
        sql.append(" ORDER BY c.id_cancion");
        return jdbc.query(sql.toString(), songMapper(), args.toArray());
    }

    @Override
    public SongDto findSong(String id) {
        long numericId = parseId(id, "canción");
        try {
            return jdbc.queryForObject(SONG_SELECT + " WHERE c.id_cancion = ?", songMapper(), numericId);
        } catch (EmptyResultDataAccessException ex) {
            throw notFound("Canción no encontrada");
        }
    }

    private RowMapper<SongDto> songMapper() {
        return (rs, row) -> new SongDto(
            Long.toString(rs.getLong("id_cancion")),
            rs.getString("titulo"),
            nullSafe(rs.getString("artists_text"), "Artista sin asignar"),
            rs.getString("album"),
            nullSafe(rs.getString("genres_text"), "Sin género"),
            null,
            null,
            rs.getInt("duracion_segundos"),
            "1".equals(rs.getString("es_explicita")),
            dateString(rs.getDate("fecha_lanzamiento_oficial")),
            csvLongIds(rs.getString("artist_ids")),
            csvLongIds(rs.getString("genre_ids"))
        );
    }

    @Override
    public List<ArtistDto> findArtists(String q) {
        String value = blankToNull(q);
        String sql = """
            SELECT a.id_artista, a.nombre_artistico, a.biografia, a.verificado,
                   (SELECT COUNT(DISTINCT ca.cancion_id_cancion) FROM cancion_artista ca WHERE ca.artista_id_artista=a.id_artista) song_count,
                   (SELECT COUNT(DISTINCT aa.album_id_album) FROM album_artista aa WHERE aa.artista_id_artista=a.id_artista) album_count
              FROM artista a
            """;
        if (value != null) sql += " WHERE UPPER(a.nombre_artistico) LIKE ? ";
        sql += " ORDER BY a.nombre_artistico";
        RowMapper<ArtistDto> mapper = (rs, row) -> new ArtistDto(
            Long.toString(rs.getLong("id_artista")), rs.getString("nombre_artistico"), rs.getString("biografia"),
            "1".equals(rs.getString("verificado")), rs.getInt("song_count"), rs.getInt("album_count")
        );
        if (value == null) return jdbc.query(sql, mapper);
        return jdbc.query(sql, mapper, "%" + value.toUpperCase(Locale.ROOT) + "%");
    }

    @Override
    public List<AlbumDto> findAlbums(String q) {
        String value = blankToNull(q);
        String sql = """
            SELECT al.id_album, al.titulo, al.fecha_lanzamiento, d.nombre AS label,
                   (SELECT LISTAGG(ar.nombre_artistico, ' / ') WITHIN GROUP (ORDER BY ar.nombre_artistico)
                      FROM album_artista aa JOIN artista ar ON ar.id_artista=aa.artista_id_artista
                     WHERE aa.album_id_album=al.id_album) artists_text,
                   (SELECT LISTAGG(TO_CHAR(ar.id_artista), ',') WITHIN GROUP (ORDER BY ar.id_artista)
                      FROM album_artista aa JOIN artista ar ON ar.id_artista=aa.artista_id_artista
                     WHERE aa.album_id_album=al.id_album) artist_ids,
                   (SELECT COUNT(*) FROM cancion c WHERE c.id_album=al.id_album) song_count
              FROM album al JOIN discografica d ON d.id_discografica=al.id_discografica
            """;
        if (value != null) sql += " WHERE (UPPER(al.titulo) LIKE ? OR EXISTS (SELECT 1 FROM album_artista aa JOIN artista ar ON ar.id_artista=aa.artista_id_artista WHERE aa.album_id_album=al.id_album AND UPPER(ar.nombre_artistico) LIKE ?)) ";
        sql += " ORDER BY al.fecha_lanzamiento DESC NULLS LAST, al.titulo";
        RowMapper<AlbumDto> mapper = (rs, row) -> new AlbumDto(
            Long.toString(rs.getLong("id_album")), rs.getString("titulo"),
            nullSafe(rs.getString("artists_text"), "Artista sin asignar"), rs.getString("label"),
            dateString(rs.getDate("fecha_lanzamiento")), rs.getInt("song_count"), null,
            csvLongIds(rs.getString("artist_ids"))
        );
        if (value == null) return jdbc.query(sql, mapper);
        String pattern = "%" + value.toUpperCase(Locale.ROOT) + "%";
        return jdbc.query(sql, mapper, pattern, pattern);
    }

    @Override
    public List<GenreDto> findGenres() {
        return jdbc.query("""
            SELECT g.id_genero, g.nombre, COUNT(cg.cancion_id_cancion) song_count
              FROM genero g LEFT JOIN cancion_genero cg ON cg.genero_id_genero=g.id_genero
             GROUP BY g.id_genero, g.nombre
             ORDER BY g.nombre
            """, (rs, row) -> new GenreDto(Long.toString(rs.getLong("id_genero")), rs.getString("nombre"), rs.getInt("song_count")));
    }

    // ---------------------------------------------------------------------
    // Usuarios y sesiones. Se almacena hash BCrypt de contrasena y hash SHA-256
    // del token de sesion; el token plano solo se devuelve una vez al cliente.
    // ---------------------------------------------------------------------

    @Override
    @Transactional
    public UserDto register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        String username = request.username().trim();
        String countryCode = normalizeCountry(request.countryCode());
        Long countryId = findCountryId(countryCode);
        if (countryId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "País no disponible en KRISIS: " + countryCode);

        try {
            MapSqlParameterSource values = new MapSqlParameterSource()
                .addValue("NOMBRE_USUARIO", username)
                .addValue("EMAIL", email)
                .addValue("PASSWORD", passwordEncoder.encode(request.password()))
                .addValue("FECHA_NACIMIENTO", request.birthDate() == null ? null : java.sql.Date.valueOf(request.birthDate()))
                .addValue("PAIS_ID_PAIS", countryId)
                .addValue("ES_PREMIUM", "0")
                .addValue("COSMETICO_ID", null);
            Number generated = userInsert.executeAndReturnKey(values);
            return getUser(generated.toString());
        } catch (DataIntegrityViolationException ex) {
            // Do not misreport every Oracle integrity error as a duplicate account.
            // Keep the database detail in the backend log, without exposing SQL to the client.
            Throwable root = ex.getMostSpecificCause();
            String oracleDetail = root == null || root.getMessage() == null
                ? ex.getMessage()
                : root.getMessage();
            String normalizedDetail = oracleDetail == null ? "" : oracleDetail.toUpperCase(Locale.ROOT);

            log.error("Oracle rejected account registration due to a data-integrity error. Detail: {}",
                oracleDetail, ex);

            if (normalizedDetail.contains("USUARIO_EMAIL_UN")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado.", ex);
            }
            if (normalizedDetail.contains("USUARIO_NOMBRE_USUARIO_UN")) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya está registrado.", ex);
            }
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                "Oracle no pudo completar el registro. Revisa el log del backend para identificar la restricción.", ex);
        }
    }

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        UserPasswordRow row;
        try {
            row = jdbc.queryForObject("""
                SELECT u.id_usuario, u.password
                  FROM usuario u
                 WHERE LOWER(u.email)=?
                """, (rs, n) -> new UserPasswordRow(rs.getLong("id_usuario"), rs.getString("password")), email);
        } catch (EmptyResultDataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");
        }

        boolean matches;
        try { matches = passwordEncoder.matches(request.password(), row.passwordHash()); }
        catch (IllegalArgumentException ex) { matches = false; }
        if (!matches) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos");

        String token = newSessionToken();
        String tokenHash = sha256(token);
        jdbc.update("""
            INSERT INTO sesion_usuario(token_hash, id_usuario, fecha_expiracion)
            VALUES (?, ?, SYSTIMESTAMP + INTERVAL '12' HOUR)
            """, tokenHash, row.userId());
        return new AuthResponse(token, getUser(Long.toString(row.userId())));
    }

    @Override
    public String userIdForToken(String token) {
        try {
            return jdbc.queryForObject("""
                SELECT TO_CHAR(id_usuario)
                  FROM sesion_usuario
                 WHERE token_hash=? AND fecha_expiracion > SYSTIMESTAMP
                """, String.class, sha256(token));
        } catch (EmptyResultDataAccessException ex) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sesión no válida o expirada");
        }
    }

    @Override
    @Transactional
    public void logout(String token) {
        if (token != null && !token.isBlank()) jdbc.update("DELETE FROM sesion_usuario WHERE token_hash=?", sha256(token));
    }

    @Override
    public UserDto getUser(String userId) {
        long id = parseId(userId, "usuario");
        try {
            return jdbc.queryForObject(userSelect() + " WHERE u.id_usuario=?", userMapper(), id);
        } catch (EmptyResultDataAccessException ex) {
            throw notFound("Usuario no encontrado");
        }
    }

    @Override
    @Transactional
    public UserDto updateUser(String userId, ProfileUpdateRequest request) {
        long id = parseId(userId, "usuario");
        UserDto current = getUser(userId);
        String username = blankToNull(request.username());
        if (username == null) username = current.username();
        String countryCode = request.countryCode() == null ? current.countryCode() : normalizeCountry(request.countryCode());
        Long countryId = findCountryId(countryCode);
        if (countryId == null) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "País no disponible en KRISIS: " + countryCode);
        try {
            jdbc.update("""
                UPDATE usuario
                   SET nombre_usuario=?, fecha_nacimiento=?, pais_id_pais=?
                 WHERE id_usuario=?
                """, username,
                request.birthDate() == null ? (current.birthDate() == null ? null : java.sql.Date.valueOf(current.birthDate())) : java.sql.Date.valueOf(request.birthDate()),
                countryId, id);
        } catch (DataIntegrityViolationException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya está registrado.");
        }
        return getUser(userId);
    }

    @Override
    public UserEligibilityDto getEligibility(String userId) {
        long id = parseId(userId, "usuario");
        String result = jdbc.queryForObject("SELECT pkg_gestion_usuarios.consultar_mayoria_edad(?) FROM dual", String.class, id);
        return new UserEligibilityDto("S".equalsIgnoreCase(result), result);
    }

    private String userSelect() {
        return """
            SELECT u.id_usuario, u.nombre_usuario, u.email, u.fecha_nacimiento, u.fecha_registro,
                   u.es_premium, p.codigo_iso
              FROM usuario u JOIN pais p ON p.id_pais=u.pais_id_pais
            """;
    }

    private RowMapper<UserDto> userMapper() {
        return (rs, row) -> new UserDto(
            Long.toString(rs.getLong("id_usuario")), rs.getString("nombre_usuario"), rs.getString("email"),
            rs.getDate("fecha_nacimiento") == null ? null : rs.getDate("fecha_nacimiento").toLocalDate(),
            rs.getString("codigo_iso"), "1".equals(rs.getString("es_premium")), timestampInstant(rs.getTimestamp("fecha_registro"))
        );
    }

    private Long findCountryId(String code) {
        try {
            return jdbc.queryForObject("SELECT id_pais FROM pais WHERE UPPER(codigo_iso)=UPPER(?)", Long.class, code);
        } catch (EmptyResultDataAccessException ex) { return null; }
    }

    // ---------------------------------------------------------------------
    // Favoritos e historial de canciones catalogadas. Los audios locales no
    // generan stream_log y nunca se transmiten al backend.
    // ---------------------------------------------------------------------

    @Override
    public List<FavoriteDto> getFavorites(String userId) {
        long id = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT TO_CHAR(c.id_cancion) song_id, c.titulo,
                   (SELECT LISTAGG(ar.nombre_artistico, ' / ') WITHIN GROUP (ORDER BY ar.nombre_artistico)
                      FROM cancion_artista ca JOIN artista ar ON ar.id_artista=ca.artista_id_artista
                     WHERE ca.cancion_id_cancion=c.id_cancion) artist,
                   al.titulo album
              FROM favorito_usuario f
              JOIN cancion c ON c.id_cancion=f.id_cancion
              JOIN album al ON al.id_album=c.id_album
             WHERE f.id_usuario=?
             ORDER BY f.fecha_agregado DESC
            """, (rs, row) -> new FavoriteDto(rs.getString("song_id"), rs.getString("titulo"),
            nullSafe(rs.getString("artist"), "Artista sin asignar"), rs.getString("album")), id);
    }

    @Override
    @Transactional
    public boolean addFavorite(String userId, String songId) {
        long user = parseId(userId, "usuario");
        long song = parseId(songId, "canción");
        findSong(songId);
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM favorito_usuario WHERE id_usuario=? AND id_cancion=?", Integer.class, user, song);
        if (exists != null && exists > 0) return false;
        jdbc.update("INSERT INTO favorito_usuario(id_usuario,id_cancion) VALUES (?,?)", user, song);
        return true;
    }

    @Override
    @Transactional
    public void removeFavorite(String userId, String songId) {
        jdbc.update("DELETE FROM favorito_usuario WHERE id_usuario=? AND id_cancion=?", parseId(userId, "usuario"), parseId(songId, "canción"));
    }

    @Override
    public List<HistoryEntryDto> getHistory(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT TO_CHAR(sl.id_log) entry_id, TO_CHAR(c.id_cancion) song_id, c.titulo,
                   (SELECT LISTAGG(ar.nombre_artistico, ' / ') WITHIN GROUP (ORDER BY ar.nombre_artistico)
                      FROM cancion_artista ca JOIN artista ar ON ar.id_artista=ca.artista_id_artista
                     WHERE ca.cancion_id_cancion=c.id_cancion) artist,
                   sl.fecha_hora, sl.segundos_reproducidos
              FROM stream_log sl JOIN cancion c ON c.id_cancion=sl.id_cancion
             WHERE sl.id_usuario=?
             ORDER BY sl.fecha_hora DESC, sl.id_log DESC
             FETCH FIRST 100 ROWS ONLY
            """, (rs, row) -> new HistoryEntryDto(rs.getString("entry_id"), rs.getString("song_id"),
                rs.getString("titulo"), nullSafe(rs.getString("artist"), "Artista sin asignar"),
                timestampInstant(rs.getTimestamp("fecha_hora")), rs.getInt("segundos_reproducidos")), user);
    }

    @Override
    @Transactional
    public HistoryEntryDto addHistory(String userId, PlayEventRequest request) {
        long user = parseId(userId, "usuario");
        long song = parseId(request.songId(), "canción");
        SongDto songDto = findSong(request.songId());
        Long country = jdbc.queryForObject("SELECT pais_id_pais FROM usuario WHERE id_usuario=?", Long.class, user);
        int listened = Math.max(0, Math.min(86400, request.listenedSeconds() == null ? 0 : request.listenedSeconds()));
        Number generated = streamInsert.executeAndReturnKey(new MapSqlParameterSource()
            .addValue("ID_USUARIO", user)
            .addValue("ID_CANCION", song)
            .addValue("SEGUNDOS_REPRODUCIDOS", listened)
            .addValue("ID_PAIS", country));
        long entryId = generated.longValue();
        return jdbc.queryForObject("""
            SELECT TO_CHAR(sl.id_log) entry_id, TO_CHAR(c.id_cancion) song_id, c.titulo,
                   (SELECT LISTAGG(ar.nombre_artistico, ' / ') WITHIN GROUP (ORDER BY ar.nombre_artistico)
                      FROM cancion_artista ca JOIN artista ar ON ar.id_artista=ca.artista_id_artista
                     WHERE ca.cancion_id_cancion=c.id_cancion) artist,
                   sl.fecha_hora, sl.segundos_reproducidos
              FROM stream_log sl JOIN cancion c ON c.id_cancion=sl.id_cancion
             WHERE sl.id_log=?
            """, (rs, row) -> new HistoryEntryDto(rs.getString("entry_id"), rs.getString("song_id"),
                rs.getString("titulo"), nullSafe(rs.getString("artist"), songDto.artist()),
                timestampInstant(rs.getTimestamp("fecha_hora")), rs.getInt("segundos_reproducidos")), entryId);
    }

    @Override
    public DashboardDto dashboard(String userId) {
        long user = parseId(userId, "usuario");
        Integer minutes = jdbc.queryForObject("""
            SELECT NVL(FLOOR((
                (SELECT NVL(SUM(segundos_reproducidos),0) FROM stream_log WHERE id_usuario=?) +
                (SELECT NVL(SUM(segundos_reproducidos),0) FROM historial_archivo_local WHERE id_usuario=?)
            )/60),0) FROM dual
            """, Integer.class, user, user);
        Integer favorites = jdbc.queryForObject("""
            SELECT (SELECT COUNT(*) FROM favorito_usuario WHERE id_usuario=?) +
                   (SELECT COUNT(*) FROM favorito_archivo_local WHERE id_usuario=?)
              FROM dual
            """, Integer.class, user, user);
        Integer playlists = jdbc.queryForObject("SELECT COUNT(*) FROM playlist WHERE creador_id_usuario=?", Integer.class, user);
        return new DashboardDto(orZero(minutes), orZero(favorites), orZero(playlists));
    }

    // ---------------------------------------------------------------------
    // Biblioteca personal: solo metadatos. El audio permanece en IndexedDB.
    // ---------------------------------------------------------------------

    @Override
    public List<LocalTrackDto> getLocalTracks(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT ID_ARCHIVO_LOCAL, HASH_SHA256, NOMBRE_ARCHIVO, TITULO, ARTISTA, ALBUM,
                   GENERO, TIPO_MIME, TAMANO_BYTES, DURACION_SEGUNDOS, FECHA_REGISTRO
              FROM ARCHIVO_LOCAL_USUARIO
             WHERE ID_USUARIO=?
             ORDER BY FECHA_REGISTRO DESC, ID_ARCHIVO_LOCAL DESC
            """, (rs, row) -> localTrackFromRow(rs), user);
    }

    @Override
    @Transactional
    public List<LocalTrackDto> syncLocalTracks(String userId, List<LocalTrackSyncRequest> requests) {
        long user = parseId(userId, "usuario");
        for (LocalTrackSyncRequest request : requests) {
            String hash = request.sha256().toLowerCase(Locale.ROOT);
            Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM ARCHIVO_LOCAL_USUARIO WHERE ID_USUARIO=? AND HASH_SHA256=?", Integer.class, user, hash);
            MapSqlParameterSource values = new MapSqlParameterSource()
                .addValue("ID_USUARIO", user).addValue("HASH_SHA256", hash)
                .addValue("NOMBRE_ARCHIVO", request.fileName()).addValue("TITULO", request.title())
                .addValue("ARTISTA", blankToNull(request.artist())).addValue("ALBUM", blankToNull(request.album()))
                .addValue("GENERO", blankToNull(request.genre())).addValue("TIPO_MIME", blankToNull(request.mimeType()))
                .addValue("TAMANO_BYTES", request.sizeBytes()).addValue("DURACION_SEGUNDOS", request.durationSeconds());
            if (exists != null && exists > 0) {
                jdbc.update("""
                    UPDATE ARCHIVO_LOCAL_USUARIO
                       SET NOMBRE_ARCHIVO=?, TITULO=?, ARTISTA=?, ALBUM=?, GENERO=?, TIPO_MIME=?,
                           TAMANO_BYTES=?, DURACION_SEGUNDOS=?, FECHA_ACTUALIZACION=SYSTIMESTAMP
                     WHERE ID_USUARIO=? AND HASH_SHA256=?
                    """, request.fileName(), request.title(), blankToNull(request.artist()), blankToNull(request.album()),
                    blankToNull(request.genre()), blankToNull(request.mimeType()), request.sizeBytes(), request.durationSeconds(), user, hash);
            } else {
                localTrackInsert.execute(values);
            }
        }
        return getLocalTracks(userId);
    }

    private LocalTrackDto localTrackByHash(long user, String sha256) {
        try {
            return jdbc.queryForObject("""
                SELECT ID_ARCHIVO_LOCAL, HASH_SHA256, NOMBRE_ARCHIVO, TITULO, ARTISTA, ALBUM,
                       GENERO, TIPO_MIME, TAMANO_BYTES, DURACION_SEGUNDOS, FECHA_REGISTRO
                  FROM ARCHIVO_LOCAL_USUARIO WHERE ID_USUARIO=? AND HASH_SHA256=?
                """, (rs, row) -> localTrackFromRow(rs), user, sha256.toLowerCase(Locale.ROOT));
        } catch (EmptyResultDataAccessException ex) { throw notFound("Archivo local no sincronizado con esta cuenta"); }
    }

    private LocalTrackDto localTrackFromRow(ResultSet rs) throws SQLException {
        Timestamp registered = rs.getTimestamp("FECHA_REGISTRO");
        int duration = rs.getInt("DURACION_SEGUNDOS");
        Integer durationValue = rs.wasNull() ? null : duration;
        return new LocalTrackDto(Long.toString(rs.getLong("ID_ARCHIVO_LOCAL")), rs.getString("HASH_SHA256"),
            rs.getString("NOMBRE_ARCHIVO"), rs.getString("TITULO"), rs.getString("ARTISTA"), rs.getString("ALBUM"),
            rs.getString("GENERO"), rs.getString("TIPO_MIME"), rs.getLong("TAMANO_BYTES"), durationValue,
            timestampInstant(registered));
    }

    @Override
    public List<LocalFavoriteDto> getLocalFavorites(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT a.HASH_SHA256, a.TITULO, a.ARTISTA, a.ALBUM, f.FECHA_AGREGADO
              FROM FAVORITO_ARCHIVO_LOCAL f
              JOIN ARCHIVO_LOCAL_USUARIO a ON a.ID_ARCHIVO_LOCAL=f.ARCHIVO_LOCAL_ID
             WHERE f.ID_USUARIO=? ORDER BY f.FECHA_AGREGADO DESC
            """, (rs, row) -> new LocalFavoriteDto(rs.getString("HASH_SHA256"), rs.getString("TITULO"),
                nullSafe(rs.getString("ARTISTA"), "Artista no informado"), nullSafe(rs.getString("ALBUM"), "Álbum no informado"),
                timestampInstant(rs.getTimestamp("FECHA_AGREGADO"))), user);
    }

    @Override
    @Transactional
    public boolean addLocalFavorite(String userId, String sha256) {
        long user = parseId(userId, "usuario");
        LocalTrackDto track = localTrackByHash(user, sha256);
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM FAVORITO_ARCHIVO_LOCAL WHERE ID_USUARIO=? AND ARCHIVO_LOCAL_ID=?", Integer.class, user, Long.parseLong(track.id()));
        if (exists != null && exists > 0) return false;
        jdbc.update("INSERT INTO FAVORITO_ARCHIVO_LOCAL(ID_USUARIO, ARCHIVO_LOCAL_ID) VALUES (?,?)", user, Long.parseLong(track.id()));
        return true;
    }

    @Override
    @Transactional
    public void removeLocalFavorite(String userId, String sha256) {
        long user = parseId(userId, "usuario");
        LocalTrackDto track = localTrackByHash(user, sha256);
        jdbc.update("DELETE FROM FAVORITO_ARCHIVO_LOCAL WHERE ID_USUARIO=? AND ARCHIVO_LOCAL_ID=?", user, Long.parseLong(track.id()));
    }

    @Override
    public List<LocalHistoryEntryDto> getLocalHistory(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT TO_CHAR(h.ID_REPRODUCCION) ID_REPRODUCCION, a.HASH_SHA256, a.TITULO, a.ARTISTA, a.ALBUM,
                   h.FECHA_REPRODUCCION, h.SEGUNDOS_REPRODUCIDOS
              FROM HISTORIAL_ARCHIVO_LOCAL h
              JOIN ARCHIVO_LOCAL_USUARIO a ON a.ID_ARCHIVO_LOCAL=h.ARCHIVO_LOCAL_ID
             WHERE h.ID_USUARIO=?
             ORDER BY h.FECHA_REPRODUCCION DESC, h.ID_REPRODUCCION DESC
             FETCH FIRST 100 ROWS ONLY
            """, (rs, row) -> new LocalHistoryEntryDto(rs.getString("ID_REPRODUCCION"), rs.getString("HASH_SHA256"),
                rs.getString("TITULO"), nullSafe(rs.getString("ARTISTA"), "Artista no informado"),
                nullSafe(rs.getString("ALBUM"), "Álbum no informado"), timestampInstant(rs.getTimestamp("FECHA_REPRODUCCION")),
                rs.getInt("SEGUNDOS_REPRODUCIDOS")), user);
    }

    @Override
    @Transactional
    public LocalHistoryEntryDto addLocalHistory(String userId, LocalPlayEventRequest request) {
        long user = parseId(userId, "usuario");
        LocalTrackDto track = localTrackByHash(user, request.sha256());
        int seconds = Math.max(0, Math.min(86400, request.listenedSeconds() == null ? 0 : request.listenedSeconds()));
        Number generated = localHistoryInsert.executeAndReturnKey(new MapSqlParameterSource()
            .addValue("ID_USUARIO", user).addValue("ARCHIVO_LOCAL_ID", Long.parseLong(track.id()))
            .addValue("SEGUNDOS_REPRODUCIDOS", seconds));
        return jdbc.queryForObject("""
            SELECT TO_CHAR(h.ID_REPRODUCCION) ID_REPRODUCCION, a.HASH_SHA256, a.TITULO, a.ARTISTA, a.ALBUM,
                   h.FECHA_REPRODUCCION, h.SEGUNDOS_REPRODUCIDOS
              FROM HISTORIAL_ARCHIVO_LOCAL h JOIN ARCHIVO_LOCAL_USUARIO a ON a.ID_ARCHIVO_LOCAL=h.ARCHIVO_LOCAL_ID
             WHERE h.ID_REPRODUCCION=?
            """, (rs, row) -> new LocalHistoryEntryDto(rs.getString("ID_REPRODUCCION"), rs.getString("HASH_SHA256"),
                rs.getString("TITULO"), nullSafe(rs.getString("ARTISTA"), "Artista no informado"),
                nullSafe(rs.getString("ALBUM"), "Álbum no informado"), timestampInstant(rs.getTimestamp("FECHA_REPRODUCCION")),
                rs.getInt("SEGUNDOS_REPRODUCIDOS")), generated.longValue());
    }

    // ---------------------------------------------------------------------
    // Playlists relacionales. CREADOR_ID_USUARIO es una extension de soporte
    // para distinguir propietario de los usuarios asociados en usuario_playlist.
    // ---------------------------------------------------------------------

    @Override
    @Transactional
    public PlaylistDto createPlaylist(String userId, PlaylistRequest request) {
        long user = parseId(userId, "usuario");
        MapSqlParameterSource values = new MapSqlParameterSource()
            .addValue("TITULO", request.title().trim())
            .addValue("DESCRIPCION", safe(request.description()))
            .addValue("ES_PUBLICA", Boolean.TRUE.equals(request.publicPlaylist()) ? "1" : "0")
            .addValue("ES_COLABORATIVA", Boolean.TRUE.equals(request.collaborative()) ? "1" : "0")
            .addValue("CREADOR_ID_USUARIO", user);
        long id = playlistInsert.executeAndReturnKey(values).longValue();
        jdbc.update("INSERT INTO usuario_playlist(usuario_id_usuario,playlist_id_playlist) VALUES (?,?)", user, id);
        return playlistById(id, user);
    }

    @Override
    public List<PlaylistDto> getPlaylists(String userId) {
        long user = parseId(userId, "usuario");
        List<Long> ids = jdbc.query("""
            SELECT DISTINCT p.id_playlist
              FROM playlist p LEFT JOIN usuario_playlist up ON up.playlist_id_playlist=p.id_playlist
             WHERE p.es_publica='1' OR up.usuario_id_usuario=? OR p.creador_id_usuario=?
             ORDER BY p.id_playlist DESC
            """, (rs, row) -> rs.getLong(1), user, user);
        List<PlaylistDto> result = new ArrayList<>();
        for (Long id : ids) result.add(playlistById(id, user));
        return result;
    }

    @Override
    public PlaylistDto getPlaylist(String userId, String id) {
        long user = parseId(userId, "usuario");
        long playlist = parseId(id, "playlist");
        Integer allowed = jdbc.queryForObject("""
            SELECT COUNT(*) FROM playlist p
             WHERE p.id_playlist=? AND (p.es_publica='1' OR p.creador_id_usuario=?
                   OR EXISTS (SELECT 1 FROM usuario_playlist up WHERE up.playlist_id_playlist=p.id_playlist AND up.usuario_id_usuario=?))
            """, Integer.class, playlist, user, user);
        if (allowed == null || allowed == 0) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No tienes acceso a esta playlist");
        return playlistById(playlist, user);
    }

    @Override
    @Transactional
    public PlaylistDto updatePlaylist(String userId, String id, PlaylistRequest request) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, id);
        jdbc.update("""
            UPDATE playlist
               SET titulo=?, descripcion=?, es_publica=?, es_colaborativa=?
             WHERE id_playlist=? AND creador_id_usuario=?
            """, request.title().trim(), safe(request.description()),
            Boolean.TRUE.equals(request.publicPlaylist()) ? "1" : "0",
            Boolean.TRUE.equals(request.collaborative()) ? "1" : "0", playlist, user);
        return playlistById(playlist, user);
    }

    @Override
    @Transactional
    public void deletePlaylist(String userId, String id) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, id);
        jdbc.update("DELETE FROM playlist_cancion WHERE playlist_id_playlist=?", playlist);
        jdbc.update("DELETE FROM usuario_playlist WHERE playlist_id_playlist=?", playlist);
        jdbc.update("DELETE FROM playlist WHERE id_playlist=? AND creador_id_usuario=?", playlist, user);
    }

    @Override
    @Transactional
    public PlaylistDto addSongToPlaylist(String userId, String id, String songId) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, id);
        long song = parseId(songId, "canción");
        findSong(songId);
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM playlist_cancion WHERE playlist_id_playlist=? AND cancion_id_cancion=?", Integer.class, playlist, song);
        if (exists == null || exists == 0) jdbc.update("INSERT INTO playlist_cancion(playlist_id_playlist,cancion_id_cancion) VALUES (?,?)", playlist, song);
        return playlistById(playlist, user);
    }

    @Override
    @Transactional
    public PlaylistDto removeSongFromPlaylist(String userId, String id, String songId) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, id);
        jdbc.update("DELETE FROM playlist_cancion WHERE playlist_id_playlist=? AND cancion_id_cancion=?", playlist, parseId(songId, "canción"));
        return playlistById(playlist, user);
    }

    @Override
    @Transactional
    public PlaylistDto addLocalTrackToPlaylist(String userId, String playlistId, String sha256) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, playlistId);
        LocalTrackDto track = localTrackByHash(user, sha256);
        long assetId = Long.parseLong(track.id());
        Integer exists = jdbc.queryForObject("SELECT COUNT(*) FROM PLAYLIST_ARCHIVO_LOCAL WHERE PLAYLIST_ID_PLAYLIST=? AND ARCHIVO_LOCAL_ID=?", Integer.class, playlist, assetId);
        if (exists == null || exists == 0) jdbc.update("INSERT INTO PLAYLIST_ARCHIVO_LOCAL(PLAYLIST_ID_PLAYLIST, ARCHIVO_LOCAL_ID) VALUES (?,?)", playlist, assetId);
        return playlistById(playlist, user);
    }

    @Override
    @Transactional
    public PlaylistDto removeLocalTrackFromPlaylist(String userId, String playlistId, String sha256) {
        long user = parseId(userId, "usuario");
        long playlist = requireOwnedPlaylist(user, playlistId);
        LocalTrackDto track = localTrackByHash(user, sha256);
        jdbc.update("DELETE FROM PLAYLIST_ARCHIVO_LOCAL WHERE PLAYLIST_ID_PLAYLIST=? AND ARCHIVO_LOCAL_ID=?", playlist, Long.parseLong(track.id()));
        return playlistById(playlist, user);
    }

    private long requireOwnedPlaylist(long user, String playlistId) {
        long id = parseId(playlistId, "playlist");
        Integer owns = jdbc.queryForObject("SELECT COUNT(*) FROM playlist WHERE id_playlist=? AND creador_id_usuario=?", Integer.class, id, user);
        if (owns == null || owns == 0) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No eres propietario de esta playlist");
        return id;
    }

    private PlaylistDto playlistById(long id, long requester) {
        try {
            Map<String, Object> row = jdbc.queryForMap("""
                SELECT p.id_playlist, p.titulo, p.descripcion, p.es_publica, p.es_colaborativa,
                       p.fecha_creacion, p.creador_id_usuario,
                       (SELECT COUNT(*) FROM playlist_cancion pc WHERE pc.playlist_id_playlist=p.id_playlist) catalog_song_count,
                       (SELECT COUNT(*) FROM playlist_archivo_local pal WHERE pal.playlist_id_playlist=p.id_playlist) local_song_count
                  FROM playlist p WHERE p.id_playlist=?
                """, id);
            List<String> songIds = jdbc.query("SELECT TO_CHAR(cancion_id_cancion) FROM playlist_cancion WHERE playlist_id_playlist=? ORDER BY cancion_id_cancion",
                (rs, rowNum) -> rs.getString(1), id);
            List<String> localTrackHashes = jdbc.query("""
                SELECT a.HASH_SHA256 FROM PLAYLIST_ARCHIVO_LOCAL pal
                JOIN ARCHIVO_LOCAL_USUARIO a ON a.ID_ARCHIVO_LOCAL=pal.ARCHIVO_LOCAL_ID
                WHERE pal.PLAYLIST_ID_PLAYLIST=? ORDER BY pal.FECHA_AGREGADO, a.TITULO
                """, (rs, rowNum) -> rs.getString(1), id);
            List<LocalPlaylistTrackDto> localTrackMetadata = jdbc.query("""
                SELECT a.HASH_SHA256, a.TITULO, a.ARTISTA, a.ALBUM, a.TIPO_MIME,
                       a.TAMANO_BYTES, a.DURACION_SEGUNDOS
                  FROM PLAYLIST_ARCHIVO_LOCAL pal
                  JOIN ARCHIVO_LOCAL_USUARIO a ON a.ID_ARCHIVO_LOCAL=pal.ARCHIVO_LOCAL_ID
                 WHERE pal.PLAYLIST_ID_PLAYLIST=? ORDER BY pal.FECHA_AGREGADO, a.TITULO
                """, (rs, rowNum) -> {
                    int duration = rs.getInt("DURACION_SEGUNDOS");
                    Integer durationValue = rs.wasNull() ? null : duration;
                    return new LocalPlaylistTrackDto(rs.getString("HASH_SHA256"), rs.getString("TITULO"),
                        nullSafe(rs.getString("ARTISTA"), "Artista no informado"),
                        nullSafe(rs.getString("ALBUM"), "Álbum no informado"), rs.getString("TIPO_MIME"),
                        rs.getLong("TAMANO_BYTES"), durationValue);
                }, id);
            Timestamp created = (Timestamp) row.get("FECHA_CREACION");
            Number creator = (Number) row.get("CREADOR_ID_USUARIO");
            return new PlaylistDto(
                Long.toString(((Number) row.get("ID_PLAYLIST")).longValue()),
                (String) row.get("TITULO"), (String) row.get("DESCRIPCION"),
                "1".equals(row.get("ES_PUBLICA")), "1".equals(row.get("ES_COLABORATIVA")),
                timestampInstant(created), creator == null ? null : Long.toString(creator.longValue()),
                ((Number) row.get("CATALOG_SONG_COUNT")).intValue() + ((Number) row.get("LOCAL_SONG_COUNT")).intValue(),
                songIds, localTrackHashes, localTrackMetadata
            );
        } catch (EmptyResultDataAccessException ex) { throw notFound("Playlist no encontrada"); }
    }

    // ---------------------------------------------------------------------
    // Membresia y llamadas reales a PL/SQL EV2.
    // ---------------------------------------------------------------------

    private static final List<MembershipPlanDto> PLANS = List.of(
        new MembershipPlanDto("FREE", "Free", "Toda la música es gratuita. Puedes obtener cosméticos y beneficios con oportunidades estándar.", 0, "CLP",
            List.of("Acceso gratuito a todo el catálogo musical", "Puede obtener todos los cosméticos y beneficios", "Oportunidades estándar de recompensas por escuchar música")),
        new MembershipPlanDto("PREMIUM", "Premium", "La música sigue siendo 100% gratuita. Premium mejora las oportunidades de conseguir recompensas.", PREMIUM_DEMO_PRICE, "CLP",
            List.of("Todo lo incluido en Free", "Mayores oportunidades de obtener recompensas al escuchar música", "Acceso a los mismos cosméticos y beneficios que Free"))
    );

    @Override
    public List<MembershipPlanDto> getPlans() { return PLANS; }

    @Override
    public MembershipDto getMembership(String userId) {
        long id = parseId(userId, "usuario");
        Map<String, Object> row = jdbc.queryForMap("""
            SELECT es_premium, fecha_inicio_membresia
              FROM usuario WHERE id_usuario=?
            """, id);
        boolean premium = "1".equals(row.get("ES_PREMIUM"));
        String code = premium ? "PREMIUM" : "FREE";
        MembershipPlanDto plan = PLANS.stream().filter(p -> p.code().equals(code)).findFirst().orElse(PLANS.get(0));
        return new MembershipDto(code, plan.name(), "ACTIVE", timestampInstant((Timestamp) row.get("FECHA_INICIO_MEMBRESIA")),
            "Música gratuita para todos. Free puede obtener beneficios; Premium mejora las oportunidades de recompensa. No se ha realizado ningún cobro desde esta consulta.");
    }

    @Override
    @Transactional
    public MembershipDto activateMembership(String userId, String planCode) {
        long id = parseId(userId, "usuario");
        String normalized = planCode == null ? "" : planCode.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("FREE") && !normalized.equals("PREMIUM")) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan desconocido");
        callUpdatePlanPackage(id, normalized.equals("PREMIUM") ? "1" : "0");
        jdbc.update("UPDATE usuario SET fecha_inicio_membresia=SYSTIMESTAMP WHERE id_usuario=?", id);
        return getMembership(userId);
    }

    @Override
    public MembershipReportDto getMembershipReport() {
        // Ejecuta el procedimiento académico encapsulado en el package.
        jdbc.execute("BEGIN PKG_GESTION_USUARIOS.MOSTRAR_REPORTE_PLANES; END;");
        Map<String, Object> row = jdbc.queryForMap("""
            SELECT COUNT(*) total_users,
                   NVL(SUM(CASE WHEN es_premium='1' THEN 1 ELSE 0 END),0) premium_users,
                   NVL(SUM(CASE WHEN es_premium='0' THEN 1 ELSE 0 END),0) free_users
              FROM usuario
            """);
        int total = ((Number) row.get("TOTAL_USERS")).intValue();
        int premium = ((Number) row.get("PREMIUM_USERS")).intValue();
        int free = ((Number) row.get("FREE_USERS")).intValue();
        java.math.BigDecimal p = total == 0 ? java.math.BigDecimal.ZERO : java.math.BigDecimal.valueOf(premium * 100.0 / total).setScale(2, java.math.RoundingMode.HALF_UP);
        java.math.BigDecimal f = total == 0 ? java.math.BigDecimal.ZERO : java.math.BigDecimal.valueOf(free * 100.0 / total).setScale(2, java.math.RoundingMode.HALF_UP);
        return new MembershipReportDto(total, premium, p, free, f, "Todos los planes tienen acceso a la música y pueden obtener beneficios.");
    }

    @Override
    public ActiveUsersMetricDto getActiveUsersMetric() {
        java.math.BigDecimal value = jdbc.queryForObject("SELECT pkg_gestion_usuarios.consultar_actividad() FROM dual", java.math.BigDecimal.class);
        return new ActiveUsersMetricDto(value == null ? java.math.BigDecimal.ZERO : value, "Últimos 30 días");
    }

    private void callUpdatePlanPackage(long userId, String premiumFlag) {
        jdbc.execute((org.springframework.jdbc.core.ConnectionCallback<Void>) connection -> {
            try (CallableStatement statement = connection.prepareCall("{call PKG_GESTION_USUARIOS.ACTUALIZAR_PLAN(?, ?)}")) {
                statement.setLong(1, userId);
                statement.setString(2, premiumFlag);
                statement.execute();
            }
            return null;
        });
    }

    // ---------------------------------------------------------------------
    // Cosméticos e inventario. Ningún cosmético es bloqueado por plan.
    // La columna COSMETICO.ES_PREMIUM se conserva por el modelo académico,
    // pero no se usa como control de acceso.
    // ---------------------------------------------------------------------

    @Override
    public List<CosmeticDto> getCosmetics() {
        return jdbc.query("""
            SELECT c.id, c.nombre, t.nombre tipo, c.valor_hex_url
              FROM cosmetico c JOIN tipo_cosmetico t ON t.id_tipo_cosmetico=c.id_tipo_cosmetico
             ORDER BY c.id
            """, (rs, row) -> new CosmeticDto(Long.toString(rs.getLong("id")), rs.getString("nombre"),
            rs.getString("tipo"), rs.getString("valor_hex_url"), false, 0));
    }

    @Override
    public List<InventoryItemDto> getInventory(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT iu.id, c.id cosmetic_id, c.nombre, t.nombre tipo, c.valor_hex_url,
                   iu.fecha_adquisicion, CASE WHEN u.cosmetico_id=c.id THEN '1' ELSE '0' END equipped
              FROM inventario_usuario iu
              JOIN cosmetico c ON c.id=iu.cosmetico_id
              JOIN tipo_cosmetico t ON t.id_tipo_cosmetico=c.id_tipo_cosmetico
              JOIN usuario u ON u.id_usuario=iu.usuario_id_usuario
             WHERE iu.usuario_id_usuario=?
             ORDER BY iu.fecha_adquisicion DESC
            """, (rs, row) -> new InventoryItemDto(
                Long.toString(rs.getLong("id")), Long.toString(rs.getLong("cosmetic_id")), rs.getString("nombre"),
                rs.getString("tipo"), rs.getString("valor_hex_url"), timestampInstant(rs.getTimestamp("fecha_adquisicion")),
                "1".equals(rs.getString("equipped"))
            ), user);
    }

    @Override
    @Transactional
    public InventoryItemDto purchaseCosmetic(String userId, String cosmeticId) {
        long user = parseId(userId, "usuario");
        long cosmetic = parseId(cosmeticId, "cosmético");
        try { return inventoryItem(user, cosmetic); }
        catch (EmptyResultDataAccessException ex) {
            try {
                inventoryInsert.execute(new MapSqlParameterSource().addValue("USUARIO_ID_USUARIO", user).addValue("COSMETICO_ID", cosmetic).addValue("ID_PAGO", null));
            } catch (DataIntegrityViolationException invalid) {
                throw notFound("Cosmético no encontrado");
            }
            return inventoryItem(user, cosmetic);
        }
    }

    @Override
    @Transactional
    public InventoryItemDto equipCosmetic(String userId, String cosmeticId) {
        long user = parseId(userId, "usuario");
        long cosmetic = parseId(cosmeticId, "cosmético");
        try { inventoryItem(user, cosmetic); }
        catch (EmptyResultDataAccessException ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Primero debes obtener la recompensa"); }
        jdbc.update("UPDATE usuario SET cosmetico_id=? WHERE id_usuario=?", cosmetic, user);
        return inventoryItem(user, cosmetic);
    }

    private InventoryItemDto inventoryItem(long user, long cosmetic) {
        return jdbc.queryForObject("""
            SELECT iu.id, c.id cosmetic_id, c.nombre, t.nombre tipo, c.valor_hex_url,
                   iu.fecha_adquisicion, CASE WHEN u.cosmetico_id=c.id THEN '1' ELSE '0' END equipped
              FROM inventario_usuario iu JOIN cosmetico c ON c.id=iu.cosmetico_id
              JOIN tipo_cosmetico t ON t.id_tipo_cosmetico=c.id_tipo_cosmetico
              JOIN usuario u ON u.id_usuario=iu.usuario_id_usuario
             WHERE iu.usuario_id_usuario=? AND c.id=?
            """, (rs, row) -> new InventoryItemDto(
                Long.toString(rs.getLong("id")), Long.toString(rs.getLong("cosmetic_id")), rs.getString("nombre"),
                rs.getString("tipo"), rs.getString("valor_hex_url"), timestampInstant(rs.getTimestamp("fecha_adquisicion")),
                "1".equals(rs.getString("equipped"))
            ), user, cosmetic);
    }

    @Override
    public List<RankingEntryDto> getRanking(String countryCode, int limit) {
        String country = blankToNull(countryCode);
        int safeLimit = Math.max(1, Math.min(limit, 100));
        String sql = """
            WITH all_plays AS (
                SELECT id_usuario, segundos_reproducidos FROM stream_log
                UNION ALL
                SELECT id_usuario, segundos_reproducidos FROM historial_archivo_local
            )
            SELECT rank_position, username, country_code, listening_minutes
              FROM (
                SELECT ROW_NUMBER() OVER (ORDER BY SUM(sl.segundos_reproducidos) DESC, LOWER(u.nombre_usuario)) rank_position,
                       u.nombre_usuario username, p.codigo_iso country_code,
                       FLOOR(SUM(sl.segundos_reproducidos)/60) listening_minutes
                  FROM all_plays sl
                  JOIN usuario u ON u.id_usuario=sl.id_usuario
                  JOIN pais p ON p.id_pais=u.pais_id_pais
            """;
        if (country != null) sql += " WHERE UPPER(p.codigo_iso)=UPPER(?) ";
        sql += """
                 GROUP BY u.id_usuario, u.nombre_usuario, p.codigo_iso
                HAVING SUM(sl.segundos_reproducidos) > 0
              )
             WHERE rank_position <= ?
             ORDER BY rank_position
            """;
        RowMapper<RankingEntryDto> mapper = (rs, row) -> new RankingEntryDto(rs.getInt("rank_position"), rs.getString("username"),
            rs.getString("country_code"), rs.getInt("listening_minutes"));
        if (country == null) return jdbc.query(sql, mapper, safeLimit);
        return jdbc.query(sql, mapper, country, safeLimit);
    }

    // ---------------------------------------------------------------------
    // Métodos y transacciones: únicamente checkout de demostración sin cobros.
    // No se captura ni almacena número de tarjeta/CVV.
    // ---------------------------------------------------------------------

    @Override
    public List<PaymentMethodDto> getPaymentMethods(String userId) {
        parseId(userId, "usuario");
        return List.of(new PaymentMethodDto("demo-test", "Pago de demostración", "DEMO", "No captura tarjeta ni realiza cobros reales."));
    }

    @Override
    public List<PaymentTransactionDto> getTransactions(String userId) {
        long user = parseId(userId, "usuario");
        return jdbc.query("""
            SELECT t.id_pago, t.monto, t.moneda, t.fecha_pago, t.estado_pago, m.tipo_metodo
              FROM transaccion_pago t JOIN metodo_pago m ON m.id_metodo_pago=t.id_metodo_pago
             WHERE m.usuario_id_usuario=?
             ORDER BY t.fecha_pago DESC, t.id_pago DESC
            """, (rs, row) -> {
                boolean premium = "CLP".equalsIgnoreCase(rs.getString("moneda")) && rs.getBigDecimal("monto").intValue() == PREMIUM_DEMO_PRICE;
                return new PaymentTransactionDto(Long.toString(rs.getLong("id_pago")), premium ? "PREMIUM" : "OTRO",
                    premium ? "Premium (demostración)" : "Transacción de demostración", "demo-test",
                    rs.getBigDecimal("monto").intValue(), rs.getString("moneda"), rs.getString("estado_pago"),
                    timestampInstant(rs.getTimestamp("fecha_pago")), "KRISIS-ORACLE-" + rs.getLong("id_pago"));
            }, user);
    }

    @Override
    @Transactional
    public DemoCheckoutResponse checkoutDemo(String userId, DemoCheckoutRequest request) {
        long user = parseId(userId, "usuario");
        if (!"demo-test".equals(request.paymentMethodId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Método de pago demo no válido");
        if (!"PREMIUM".equalsIgnoreCase(request.planCode())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El checkout de demostración solo admite Premium.");

        Long methodId = jdbc.query("""
            SELECT id_metodo_pago FROM metodo_pago
             WHERE usuario_id_usuario=? AND tipo_metodo='DEMO'
             ORDER BY id_metodo_pago FETCH FIRST 1 ROW ONLY
            """, rs -> rs.next() ? rs.getLong(1) : null, user);
        if (methodId == null) {
            methodId = paymentMethodInsert.executeAndReturnKey(new MapSqlParameterSource()
                .addValue("TIPO_METODO", "DEMO")
                .addValue("PROVEEDOR_TOKEN", "KRISIS_DEMO_ONLY")
                .addValue("USUARIO_ID_USUARIO", user)).longValue();
        }

        Number transactionId = transactionInsert.executeAndReturnKey(new MapSqlParameterSource()
            .addValue("MONTO", PREMIUM_DEMO_PRICE)
            .addValue("MONEDA", "CLP")
            .addValue("ESTADO_PAGO", "DEMO_APPROVED")
            .addValue("ID_METODO_PAGO", methodId));
        MembershipDto activated = activateMembership(userId, "PREMIUM");
        PaymentTransactionDto transaction = new PaymentTransactionDto(transactionId.toString(), "PREMIUM", "Premium (demostración)",
            "demo-test", PREMIUM_DEMO_PRICE, "CLP", "DEMO_APPROVED", Instant.now(),
            "KRISIS-ORACLE-" + transactionId);
        return new DemoCheckoutResponse(transaction, activated, "Transacción registrada en Oracle como demostración. No se realizó ningún cobro real.");
    }

    private static long parseId(String value, String label) {
        try { return Long.parseLong(value); }
        catch (Exception ex) { throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Identificador de " + label + " no válido"); }
    }

    private static String normalizeCountry(String value) {
        return value == null || value.isBlank() ? "CHL" : value.trim().toUpperCase(Locale.ROOT);
    }
    private static String blankToNull(String value) { return value == null || value.isBlank() ? null : value.trim(); }
    private static String safe(String value) { return value == null ? "" : value.trim(); }
    private static String nullSafe(String value, String fallback) { return value == null || value.isBlank() ? fallback : value; }
    private static int orZero(Integer value) { return value == null ? 0 : value; }
    private static String dateString(java.sql.Date value) { return value == null ? null : value.toLocalDate().toString(); }
    private static Instant timestampInstant(Timestamp value) { return value == null ? null : value.toInstant(); }
    private static List<String> csvLongIds(String value) {
        if (value == null || value.isBlank()) return List.of();
        List<String> result = new ArrayList<>();
        for (String token : value.split(",")) if (!token.isBlank()) result.add(token.trim());
        return List.copyOf(result);
    }
    private String newSessionToken() {
        byte[] bytes = new byte[32];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
    private static String sha256(String value) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) { throw new IllegalStateException("No se pudo generar hash de sesión", ex); }
    }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND, message); }

    private record UserPasswordRow(long userId, String passwordHash) {}
}
