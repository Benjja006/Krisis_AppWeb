package cl.krisis.persistence;

import cl.krisis.model.KrisisModels.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Repository;
import org.springframework.context.annotation.Profile;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.time.LocalDate;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory adapter for the default demo profile. Oracle mode selects OracleKrisisAdapter.
 * It intentionally contains metadata only; local audio blobs never enter the backend.
 */
@Repository
@Profile("!oracle")
public class DemoKrisisAdapter implements KrisisRepositoryPort {
    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();
    private final Map<String, SongDto> songs = new LinkedHashMap<>();
    private final Map<String, ArtistDto> artists = new LinkedHashMap<>();
    private final Map<String, AlbumDto> albums = new LinkedHashMap<>();
    private final Map<String, GenreDto> genres = new LinkedHashMap<>();
    private final Map<String, UserRecord> users = new ConcurrentHashMap<>();
    private final Map<String, String> emailToUser = new ConcurrentHashMap<>();
    private final Map<String, String> sessions = new ConcurrentHashMap<>();
    private final Map<String, PlaylistRecord> playlists = new ConcurrentHashMap<>();
    private final Map<String, LinkedHashSet<String>> favorites = new ConcurrentHashMap<>();
    private final Map<String, List<HistoryEntryDto>> history = new ConcurrentHashMap<>();
    private final Map<String, String> memberships = new ConcurrentHashMap<>();
    private final Map<String, Instant> membershipStartedAt = new ConcurrentHashMap<>();
    private final Map<String, LinkedHashMap<String, Instant>> inventories = new ConcurrentHashMap<>();
    private final Map<String, String> equippedCosmetics = new ConcurrentHashMap<>();
    private final Map<String, List<PaymentTransactionDto>> transactions = new ConcurrentHashMap<>();
    private final Map<String, Map<String, LocalTrackDto>> localTracks = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> localFavorites = new ConcurrentHashMap<>();
    private final Map<String, List<LocalHistoryEntryDto>> localHistory = new ConcurrentHashMap<>();
    private final List<MembershipPlanDto> plans = List.of(
        new MembershipPlanDto("FREE", "Free", "Toda la música es gratuita. Puedes obtener cosméticos y beneficios con oportunidades estándar.", 0, "CLP",
            List.of("Acceso gratuito a todo el catálogo musical", "Puede obtener todos los cosméticos y beneficios", "Oportunidades estándar de recompensas por escuchar música")),
        new MembershipPlanDto("PREMIUM", "Premium", "La música sigue siendo 100% gratuita. Premium mejora las oportunidades de conseguir recompensas.", 4990, "CLP",
            List.of("Todo lo incluido en Free", "Mayores oportunidades de obtener recompensas al escuchar música", "Acceso a los mismos cosméticos y beneficios que Free"))
    );
    private final Map<String, CosmeticDto> cosmetics = new LinkedHashMap<>();

    public DemoKrisisAdapter() { seedCatalog(); seedCosmetics(); }

    private void seedCatalog() {
        genres.put("g-pop", new GenreDto("g-pop", "Pop", 3));
        genres.put("g-electro", new GenreDto("g-electro", "Electrónica", 2));
        genres.put("g-rock", new GenreDto("g-rock", "Rock", 2));
        genres.put("g-ambient", new GenreDto("g-ambient", "Ambient", 1));
        artists.put("a-nova", new ArtistDto("a-nova", "Nova Sur", "Proyecto independiente de pop alternativo.", true, 2, 1));
        artists.put("a-lumen", new ArtistDto("a-lumen", "Lumen", "Paisajes electrónicos y sonidos nocturnos.", false, 2, 1));
        artists.put("a-prisma", new ArtistDto("a-prisma", "Prisma", "Rock melódico y atmósferas intensas.", false, 2, 1));
        artists.put("a-krisis", new ArtistDto("a-krisis", "KRISIS Studio", "Artista de demostración del proyecto.", true, 2, 1));
        albums.put("al-nova", new AlbumDto("al-nova", "Horizonte", "Nova Sur", "KRISIS Studio", "2025-04-12", 2, null, List.of("a-nova")));
        albums.put("al-lumen", new AlbumDto("al-lumen", "Frecuencias", "Lumen", "KRISIS Studio", "2025-08-21", 2, null, List.of("a-lumen")));
        albums.put("al-prisma", new AlbumDto("al-prisma", "Reflejos", "Prisma", "KRISIS Studio", "2024-11-02", 2, null, List.of("a-prisma")));
        albums.put("al-demo", new AlbumDto("al-demo", "Sesiones demo", "KRISIS Studio", "KRISIS Studio", "2026-01-01", 2, null, List.of("a-krisis")));
        addSong("song-001", "Luz de invierno", "KRISIS Studio", "Sesiones demo", "Ambient", 214, false, "2026-01-01");
        addSong("song-002", "Frecuencia", "Lumen", "Frecuencias", "Electrónica", 198, false, "2025-08-21");
        addSong("song-003", "Último tren", "Nova Sur", "Horizonte", "Pop", 231, false, "2025-04-12");
        addSong("song-004", "Ciudad de cristal", "Prisma", "Reflejos", "Rock", 246, false, "2024-11-02");
        addSong("song-005", "Cielo abierto", "Nova Sur", "Horizonte", "Pop", 203, false, "2025-04-12");
        addSong("song-006", "Pulso digital", "Lumen", "Frecuencias", "Electrónica", 187, false, "2025-08-21");
        addSong("song-007", "Después del sol", "Prisma", "Reflejos", "Rock", 252, false, "2024-11-02");
        addSong("song-008", "Pequeñas señales", "KRISIS Studio", "Sesiones demo", "Pop", 176, false, "2026-01-01");
    }
    private void addSong(String id, String title, String artist, String album, String genre, int duration, boolean explicit, String date) {
        songs.put(id, new SongDto(id, title, artist, album, genre, null, null, duration, explicit, date,
            List.of(resolveArtistId(artist)), List.of(resolveGenreId(genre))));
    }
    private String resolveArtistId(String artistName) {
        return artists.values().stream().filter(a -> a.name().equalsIgnoreCase(artistName)).map(ArtistDto::id).findFirst().orElse("a-krisis");
    }
    private String resolveGenreId(String genreName) {
        return genres.values().stream().filter(g -> g.name().equalsIgnoreCase(genreName)).map(GenreDto::id).findFirst().orElse("g-pop");
    }
    private void seedCosmetics() {
        cosmetics.put("cos-frame-lilac", new CosmeticDto("cos-frame-lilac", "Marco Lavanda", "Marco de perfil", "#9B91E8", false, 100));
        cosmetics.put("cos-frame-mint", new CosmeticDto("cos-frame-mint", "Marco Menta", "Marco de perfil", "#82CBB2", false, 150));
        cosmetics.put("cos-frame-gold", new CosmeticDto("cos-frame-gold", "Marco Dorado", "Marco de perfil", "#D8B56D", true, 300));
        cosmetics.put("cos-theme-night", new CosmeticDto("cos-theme-night", "Tema Noche", "Tema", "#45445D", true, 400));
    }

    public List<SongDto> findSongs(String q, String genre) {
        return songs.values().stream().filter(s -> q == null || q.isBlank() || (s.title()+" "+s.artist()+" "+s.album()+" "+s.genre()).toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT)))
            .filter(s -> genre == null || genre.isBlank() || s.genre().equalsIgnoreCase(genre)).toList();
    }
    public List<ArtistDto> findArtists(String q) { return artists.values().stream().filter(a -> q == null || a.name().toLowerCase(Locale.ROOT).contains(q.toLowerCase(Locale.ROOT))).toList(); }
    public List<AlbumDto> findAlbums(String q) { return albums.values().stream().filter(a -> q == null || (a.title()+" "+a.artist()).toLowerCase().contains(q.toLowerCase())).toList(); }
    public List<GenreDto> findGenres() { return List.copyOf(genres.values()); }
    public SongDto findSong(String id) { SongDto s=songs.get(id); if(s==null) throw notFound("Canción no encontrada"); return s; }

    public UserDto register(RegisterRequest r) {
        String email = r.email().trim().toLowerCase(Locale.ROOT);
        if (emailToUser.containsKey(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "El correo ya está registrado");
        boolean usernameTaken = users.values().stream().anyMatch(u -> u.username.equalsIgnoreCase(r.username().trim()));
        if (usernameTaken) throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya está registrado");
        String id = UUID.randomUUID().toString();
        UserRecord u = new UserRecord(id, r.username().trim(), email, passwordEncoder.encode(r.password()), r.birthDate(), normalizeCountry(r.countryCode()), false, Instant.now());
        users.put(id, u); emailToUser.put(email,id); memberships.put(id,"FREE"); membershipStartedAt.put(id,Instant.now()); favorites.put(id,new LinkedHashSet<>()); history.put(id,new ArrayList<>()); inventories.put(id,new LinkedHashMap<>()); transactions.put(id, Collections.synchronizedList(new ArrayList<>()));
        return publicUser(u);
    }
    public AuthResponse login(LoginRequest r) {
        String id=emailToUser.get(r.email().trim().toLowerCase(Locale.ROOT)); UserRecord u=id==null?null:users.get(id);
        if (u==null || !passwordEncoder.matches(r.password(),u.passwordHash)) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Correo o contraseña incorrectos");
        String token=UUID.randomUUID().toString(); sessions.put(token,u.id); return new AuthResponse(token,publicUser(u));
    }
    public String userIdForToken(String token) { String id=sessions.get(token); if(id==null) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Sesión no válida o expirada"); return id; }
    public void logout(String token) { if (token != null) sessions.remove(token); }
    public UserDto getUser(String userId) { return publicUser(requireUser(userId)); }
    public UserDto updateUser(String userId, ProfileUpdateRequest r) {
        UserRecord u = requireUser(userId);
        String newUsername = r.username() == null || r.username().isBlank() ? u.username : r.username().trim();
        boolean usernameTaken = users.values().stream().anyMatch(other -> !other.id.equals(userId) && other.username.equalsIgnoreCase(newUsername));
        if (usernameTaken) throw new ResponseStatusException(HttpStatus.CONFLICT, "El nombre de usuario ya está registrado");
        UserRecord updated = new UserRecord(u.id, newUsername, u.email, u.passwordHash,
            r.birthDate() == null ? u.birthDate : r.birthDate(),
            r.countryCode() == null ? u.countryCode : normalizeCountry(r.countryCode()), u.premium, u.registeredAt);
        users.put(userId, updated);
        return publicUser(updated);
    }
    public PlaylistDto createPlaylist(String userId, PlaylistRequest r) {
        requireUser(userId); String id=UUID.randomUUID().toString(); PlaylistRecord p=new PlaylistRecord(id,r.title().trim(),safe(r.description()),Boolean.TRUE.equals(r.publicPlaylist()),Boolean.TRUE.equals(r.collaborative()),Instant.now(),userId,new LinkedHashSet<>(),new LinkedHashSet<>());
        playlists.put(id,p); return publicPlaylist(p);
    }
    public List<PlaylistDto> getPlaylists(String userId) { requireUser(userId); return playlists.values().stream().filter(p->p.ownerId.equals(userId)||p.publicPlaylist).map(this::publicPlaylist).toList(); }
    public PlaylistDto getPlaylist(String userId,String id) { PlaylistRecord p=requirePlaylist(id); if(!p.ownerId.equals(userId)&&!p.publicPlaylist) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No tienes acceso a esta playlist"); return publicPlaylist(p); }
    public PlaylistDto updatePlaylist(String userId,String id,PlaylistRequest r) { PlaylistRecord p=requireOwnedPlaylist(userId,id); PlaylistRecord n=new PlaylistRecord(p.id,r.title()==null?p.title:r.title().trim(),r.description()==null?p.description:safe(r.description()),r.publicPlaylist()==null?p.publicPlaylist:r.publicPlaylist(),r.collaborative()==null?p.collaborative:r.collaborative(),p.createdAt,p.ownerId,p.songIds,p.localTrackHashes); playlists.put(id,n); return publicPlaylist(n); }
    public void deletePlaylist(String userId,String id) { requireOwnedPlaylist(userId,id); playlists.remove(id); }
    public PlaylistDto addSongToPlaylist(String userId,String id,String songId) { PlaylistRecord p=requireOwnedPlaylist(userId,id); findSong(songId); p.songIds.add(songId); return publicPlaylist(p); }
    public PlaylistDto removeSongFromPlaylist(String userId,String id,String songId) { PlaylistRecord p=requireOwnedPlaylist(userId,id); p.songIds.remove(songId); return publicPlaylist(p); }
    public PlaylistDto addLocalTrackToPlaylist(String userId,String id,String sha256) { PlaylistRecord p=requireOwnedPlaylist(userId,id); if(!localTracks.getOrDefault(userId,Map.of()).containsKey(sha256.toLowerCase(Locale.ROOT))) throw notFound("Primero sincroniza el archivo local con tu cuenta"); p.localTrackHashes.add(sha256.toLowerCase(Locale.ROOT)); return publicPlaylist(p); }
    public PlaylistDto removeLocalTrackFromPlaylist(String userId,String id,String sha256) { PlaylistRecord p=requireOwnedPlaylist(userId,id); p.localTrackHashes.remove(sha256.toLowerCase(Locale.ROOT)); return publicPlaylist(p); }
    public List<FavoriteDto> getFavorites(String userId) { requireUser(userId); return favorites.get(userId).stream().map(this::favorite).filter(Objects::nonNull).toList(); }
    public boolean addFavorite(String userId,String songId) { requireUser(userId); SongDto s=findSong(songId); return favorites.get(userId).add(songId); }
    public void removeFavorite(String userId,String songId) { requireUser(userId); favorites.get(userId).remove(songId); }
    public List<HistoryEntryDto> getHistory(String userId) { requireUser(userId); return List.copyOf(history.get(userId)); }
    public HistoryEntryDto addHistory(String userId,PlayEventRequest r) { requireUser(userId); SongDto s=findSong(r.songId()); HistoryEntryDto e=new HistoryEntryDto(UUID.randomUUID().toString(),s.id(),s.title(),s.artist(),Instant.now(),Math.max(0,Math.min(86400,r.listenedSeconds()==null?0:r.listenedSeconds()))); history.get(userId).add(0,e); if(history.get(userId).size()>100) history.get(userId).remove(history.get(userId).size()-1); return e; }
    public List<MembershipPlanDto> getPlans() { return plans; }
    public MembershipDto getMembership(String userId) { requireUser(userId); String code=memberships.getOrDefault(userId,"FREE"); MembershipPlanDto p=plans.stream().filter(x->x.code().equals(code)).findFirst().orElse(plans.get(0)); return new MembershipDto(code,p.name(),"ACTIVE",membershipStartedAt.get(userId),"Estado de demostración: no se ha realizado ningún cobro real."); }
    public MembershipDto activateMembership(String userId,String code) { UserRecord u=requireUser(userId); if(plans.stream().noneMatch(p->p.code().equalsIgnoreCase(code))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Plan desconocido"); String normalized=code.toUpperCase(); memberships.put(userId,normalized); membershipStartedAt.put(userId,Instant.now()); users.put(userId,new UserRecord(u.id,u.username,u.email,u.passwordHash,u.birthDate,u.countryCode,normalized.equals("PREMIUM"),u.registeredAt)); return getMembership(userId); }
    public List<CosmeticDto> getCosmetics() {
        return cosmetics.values().stream()
            .map(c -> new CosmeticDto(c.id(), c.name(), c.type(), c.colorHex(), false, 0))
            .toList();
    }
    public List<InventoryItemDto> getInventory(String userId) { requireUser(userId); return inventories.get(userId).entrySet().stream().map(entry->{String id=entry.getKey(); CosmeticDto c=cosmetics.get(id); return new InventoryItemDto("inv-"+id,id,c.name(),c.type(),c.colorHex(),entry.getValue(),id.equals(equippedCosmetics.get(userId)));}).toList(); }
    public InventoryItemDto purchaseCosmetic(String userId,String cosmeticId) { requireUser(userId); CosmeticDto c=cosmetics.get(cosmeticId); if(c==null) throw notFound("Cosmético no encontrado"); Instant acquired = Instant.now(); inventories.get(userId).putIfAbsent(cosmeticId, acquired); return new InventoryItemDto("inv-"+c.id(),c.id(),c.name(),c.type(),c.colorHex(),inventories.get(userId).get(cosmeticId),cosmeticId.equals(equippedCosmetics.get(userId))); }
    public InventoryItemDto equipCosmetic(String userId,String cosmeticId) { requireUser(userId); if(!inventories.get(userId).containsKey(cosmeticId)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Primero debes adquirir el cosmético"); equippedCosmetics.put(userId,cosmeticId); CosmeticDto c=cosmetics.get(cosmeticId); return new InventoryItemDto("inv-"+c.id(),c.id(),c.name(),c.type(),c.colorHex(),inventories.get(userId).get(cosmeticId),true); }
    public List<RankingEntryDto> getRanking(String countryCode, int limit) {
        Map<String,Integer> totals = new HashMap<>();
        users.keySet().forEach(uid -> totals.put(uid,
            (history.getOrDefault(uid,List.of()).stream().mapToInt(HistoryEntryDto::listenedSeconds).sum()
                + localHistory.getOrDefault(uid,List.of()).stream().mapToInt(LocalHistoryEntryDto::listenedSeconds).sum()) / 60));
        java.util.concurrent.atomic.AtomicInteger position = new java.util.concurrent.atomic.AtomicInteger(1);
        return users.values().stream()
            .filter(u -> totals.getOrDefault(u.id, 0) > 0)
            .filter(u -> countryCode == null || countryCode.isBlank() || u.countryCode.equalsIgnoreCase(countryCode.trim()))
            .sorted(Comparator.comparingInt((UserRecord u) -> totals.getOrDefault(u.id, 0)).reversed().thenComparing(u -> u.username, String.CASE_INSENSITIVE_ORDER))
            .limit(Math.max(1, Math.min(limit, 100)))
            .map(u -> new RankingEntryDto(position.getAndIncrement(), u.username, u.countryCode, totals.getOrDefault(u.id, 0)))
            .toList();
    }
    public List<PaymentMethodDto> getPaymentMethods(String userId) {
        requireUser(userId);
        return List.of(new PaymentMethodDto("demo-test", "Pago de demostración", "DEMO", "No captura tarjeta ni realiza cobros."));
    }
    public List<PaymentTransactionDto> getTransactions(String userId) {
        requireUser(userId);
        List<PaymentTransactionDto> userTransactions = transactions.get(userId);
        synchronized (userTransactions) { return List.copyOf(userTransactions); }
    }
    public DemoCheckoutResponse checkoutDemo(String userId, DemoCheckoutRequest request) {
        requireUser(userId);
        if (!"demo-test".equals(request.paymentMethodId())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Método de pago demo no válido");
        MembershipPlanDto plan = plans.stream().filter(p -> p.code().equalsIgnoreCase(request.planCode())).findFirst()
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Plan desconocido"));
        if (plan.monthlyPrice() <= 0 || !"PREMIUM".equals(plan.code())) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El checkout demo solo admite planes de pago");
        MembershipDto activated = activateMembership(userId, plan.code());
        PaymentTransactionDto transaction = new PaymentTransactionDto(
            UUID.randomUUID().toString(), plan.code(), plan.name(), "demo-test", plan.monthlyPrice(), plan.currency(),
            "DEMO_APPROVED", Instant.now(), "KRISIS-DEMO-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase(Locale.ROOT));
        List<PaymentTransactionDto> userTransactions = transactions.get(userId);
        synchronized (userTransactions) { userTransactions.add(0, transaction); }
        return new DemoCheckoutResponse(transaction, activated, "Transacción de demostración aprobada. No se realizó ningún cobro real.");
    }
    public DashboardDto dashboard(String userId) { requireUser(userId); return new DashboardDto((history.get(userId).stream().mapToInt(HistoryEntryDto::listenedSeconds).sum()+localHistory.getOrDefault(userId,List.of()).stream().mapToInt(LocalHistoryEntryDto::listenedSeconds).sum())/60,favorites.get(userId).size()+localFavorites.getOrDefault(userId,Set.of()).size(),(int)playlists.values().stream().filter(p->p.ownerId.equals(userId)).count()); }

    public List<LocalTrackDto> getLocalTracks(String userId) {
        requireUser(userId);
        return localTracks.getOrDefault(userId, Map.of()).values().stream()
            .sorted(Comparator.comparing(LocalTrackDto::registeredAt).reversed()).toList();
    }
    public List<LocalTrackDto> syncLocalTracks(String userId, List<LocalTrackSyncRequest> requests) {
        requireUser(userId);
        Map<String, LocalTrackDto> owned = localTracks.computeIfAbsent(userId, ignored -> new ConcurrentHashMap<>());
        for (LocalTrackSyncRequest request : requests) {
            String hash = request.sha256().toLowerCase(Locale.ROOT);
            LocalTrackDto old = owned.get(hash);
            owned.put(hash, new LocalTrackDto(old == null ? UUID.randomUUID().toString() : old.id(), hash,
                request.fileName(), request.title(), safe(request.artist()), safe(request.album()), safe(request.genre()),
                safe(request.mimeType()), request.sizeBytes(), request.durationSeconds(), old == null ? Instant.now() : old.registeredAt()));
        }
        return getLocalTracks(userId);
    }
    public List<LocalFavoriteDto> getLocalFavorites(String userId) {
        requireUser(userId);
        Map<String, LocalTrackDto> owned = localTracks.getOrDefault(userId, Map.of());
        return localFavorites.getOrDefault(userId, Set.of()).stream().map(owned::get).filter(Objects::nonNull)
            .map(t -> new LocalFavoriteDto(t.sha256(), t.title(), nullSafe(t.artist(), "Artista no informado"), nullSafe(t.album(), "Álbum no informado"), Instant.now())).toList();
    }
    public boolean addLocalFavorite(String userId, String sha256) {
        requireUser(userId);
        if (!localTracks.getOrDefault(userId, Map.of()).containsKey(sha256.toLowerCase(Locale.ROOT))) throw notFound("Archivo local no sincronizado");
        return localFavorites.computeIfAbsent(userId, ignored -> ConcurrentHashMap.newKeySet()).add(sha256.toLowerCase(Locale.ROOT));
    }
    public void removeLocalFavorite(String userId, String sha256) { requireUser(userId); localFavorites.getOrDefault(userId, Set.of()).remove(sha256.toLowerCase(Locale.ROOT)); }
    public List<LocalHistoryEntryDto> getLocalHistory(String userId) { requireUser(userId); return List.copyOf(localHistory.getOrDefault(userId, List.of())); }
    public LocalHistoryEntryDto addLocalHistory(String userId, LocalPlayEventRequest request) {
        requireUser(userId); String hash=request.sha256().toLowerCase(Locale.ROOT);
        LocalTrackDto track=localTracks.getOrDefault(userId, Map.of()).get(hash);
        if(track==null) throw notFound("Archivo local no sincronizado");
        LocalHistoryEntryDto entry=new LocalHistoryEntryDto(UUID.randomUUID().toString(),hash,track.title(),nullSafe(track.artist(),"Artista no informado"),nullSafe(track.album(),"Álbum no informado"),Instant.now(),Math.max(0,Math.min(86400,request.listenedSeconds()==null?0:request.listenedSeconds())));
        List<LocalHistoryEntryDto> entries=localHistory.computeIfAbsent(userId, ignored -> Collections.synchronizedList(new ArrayList<>()));
        entries.add(0,entry); while(entries.size()>100) entries.remove(entries.size()-1); return entry;
    }

    public UserEligibilityDto getEligibility(String userId) {
        UserRecord user = requireUser(userId);
        boolean adult = user.birthDate != null && !user.birthDate.plusYears(18).isAfter(LocalDate.now());
        return new UserEligibilityDto(adult, adult ? "S" : "N");
    }
    public MembershipReportDto getMembershipReport() {
        int total = users.size();
        int premium = (int) memberships.values().stream().filter("PREMIUM"::equals).count();
        int free = total - premium;
        java.math.BigDecimal p = total == 0 ? java.math.BigDecimal.ZERO : java.math.BigDecimal.valueOf(premium * 100.0 / total).setScale(2, java.math.RoundingMode.HALF_UP);
        java.math.BigDecimal f = total == 0 ? java.math.BigDecimal.ZERO : java.math.BigDecimal.valueOf(free * 100.0 / total).setScale(2, java.math.RoundingMode.HALF_UP);
        return new MembershipReportDto(total, premium, p, free, f, "Todos los planes tienen acceso a la música y pueden obtener beneficios.");
    }
    public ActiveUsersMetricDto getActiveUsersMetric() {
        Instant cutoff = Instant.now().minusSeconds(30L * 24 * 60 * 60);
        long active = users.keySet().stream().filter(id -> history.getOrDefault(id,List.of()).stream().anyMatch(play -> !play.playedAt().isBefore(cutoff)) || localHistory.getOrDefault(id,List.of()).stream().anyMatch(play -> !play.playedAt().isBefore(cutoff))).count();
        java.math.BigDecimal percentage = users.isEmpty() ? java.math.BigDecimal.ZERO : java.math.BigDecimal.valueOf(active * 100.0 / users.size()).setScale(2, java.math.RoundingMode.HALF_UP);
        return new ActiveUsersMetricDto(percentage, "Últimos 30 días");
    }

    private UserRecord requireUser(String id) { UserRecord u=users.get(id); if(u==null) throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Usuario no encontrado"); return u; }
    private PlaylistRecord requirePlaylist(String id) { PlaylistRecord p=playlists.get(id); if(p==null) throw notFound("Playlist no encontrada"); return p; }
    private PlaylistRecord requireOwnedPlaylist(String userId,String id) { PlaylistRecord p=requirePlaylist(id); if(!p.ownerId.equals(userId)) throw new ResponseStatusException(HttpStatus.FORBIDDEN,"No puedes modificar esta playlist"); return p; }
    private UserDto publicUser(UserRecord u) { return new UserDto(u.id,u.username,u.email,u.birthDate,u.countryCode,u.premium,u.registeredAt); }
    private PlaylistDto publicPlaylist(PlaylistRecord p) {
        Map<String, LocalTrackDto> ownerTracks = p.ownerId == null ? Map.of() : localTracks.getOrDefault(p.ownerId, Map.of());
        List<LocalPlaylistTrackDto> localMetadata = p.localTrackHashes.stream()
            .map(ownerTracks::get).filter(Objects::nonNull)
            .map(track -> new LocalPlaylistTrackDto(track.sha256(), track.title(),
                nullSafe(track.artist(), "Artista no informado"), nullSafe(track.album(), "Álbum no informado"),
                track.mimeType(), track.sizeBytes(), track.durationSeconds()))
            .toList();
        return new PlaylistDto(p.id, p.title, p.description, p.publicPlaylist, p.collaborative,
            p.createdAt, p.ownerId, p.songIds.size() + p.localTrackHashes.size(),
            List.copyOf(p.songIds), List.copyOf(p.localTrackHashes), localMetadata);
    }
    private FavoriteDto favorite(String id) { SongDto s=songs.get(id); return s==null?null:new FavoriteDto(s.id(),s.title(),s.artist(),s.album()); }
    private static String normalizeCountry(String c) { return c==null||c.isBlank()?"CHL":c.trim().toUpperCase(Locale.ROOT); }
    private static String safe(String s) { return s==null?"":s.trim(); }
    private static String nullSafe(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
    private static ResponseStatusException notFound(String message) { return new ResponseStatusException(HttpStatus.NOT_FOUND,message); }

    private record UserRecord(String id,String username,String email,String passwordHash,LocalDate birthDate,String countryCode,boolean premium,Instant registeredAt) {}
    private static final class PlaylistRecord {
        final String id,title,description,ownerId; final boolean publicPlaylist,collaborative; final Instant createdAt; final LinkedHashSet<String> songIds, localTrackHashes;
        PlaylistRecord(String id,String title,String description,boolean pub,boolean collab,Instant createdAt,String owner,LinkedHashSet<String> songIds,LinkedHashSet<String> localTrackHashes){this.id=id;this.title=title;this.description=description;this.publicPlaylist=pub;this.collaborative=collab;this.createdAt=createdAt;this.ownerId=owner;this.songIds=songIds;this.localTrackHashes=localTrackHashes;}
    }
}
