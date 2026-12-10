-- ============================================================================
-- KRISIS - DATOS DE PRUEBA
-- Ejecutar conectado como KRISIS_ADMIN despues de 01_KRISIS_SCHEMA.sql.
-- Datos ficticios para desarrollo. No son credenciales reales.
-- ============================================================================

SET DEFINE OFF
SET SERVEROUTPUT ON
WHENEVER SQLERROR EXIT SQL.SQLCODE ROLLBACK

DECLARE
    v_tablas NUMBER;
    v_paises NUMBER;
BEGIN
    SELECT COUNT(*) INTO v_tablas FROM USER_TABLES;
    SELECT COUNT(*) INTO v_paises FROM USER_TABLES WHERE TABLE_NAME = 'PAIS';
    IF v_tablas <> 20 OR v_paises <> 1 THEN
        RAISE_APPLICATION_ERROR(-20010, 'El esquema KRISIS no esta completo. Ejecuta primero 01_KRISIS_SCHEMA.sql.');
    END IF;
END;
/

-- Paises
INSERT INTO pais (id_pais, codigo_iso, nombre) VALUES (1, 'CHL', 'Chile');
INSERT INTO pais (id_pais, codigo_iso, nombre) VALUES (2, 'ARG', 'Argentina');
INSERT INTO pais (id_pais, codigo_iso, nombre) VALUES (3, 'MEX', 'Mexico');
INSERT INTO pais (id_pais, codigo_iso, nombre) VALUES (4, 'COL', 'Colombia');
INSERT INTO pais (id_pais, codigo_iso, nombre) VALUES (5, 'ESP', 'Espana');

-- Tipos de cosmetico
INSERT INTO tipo_cosmetico (id_tipo_cosmetico, nombre) VALUES (1, 'Marco Perfil');
INSERT INTO tipo_cosmetico (id_tipo_cosmetico, nombre) VALUES (2, 'Insignia');
INSERT INTO tipo_cosmetico (id_tipo_cosmetico, nombre) VALUES (3, 'Fondo Perfil');

-- Todos estos cosmeticos pueden obtenerse con Free o Premium.
-- es_premium se conserva por compatibilidad con el modelo academico original,
-- pero NO se utiliza como restriccion de acceso.
INSERT INTO cosmetico (id, nombre, valor_hex_url, es_premium, id_tipo_cosmetico)
VALUES (100, 'Marco Dorado', '#FFD700', '0', 1);
INSERT INTO cosmetico (id, nombre, valor_hex_url, es_premium, id_tipo_cosmetico)
VALUES (101, 'Insignia VIP', '#0000FF', '0', 2);
INSERT INTO cosmetico (id, nombre, valor_hex_url, es_premium, id_tipo_cosmetico)
VALUES (102, 'Fondo Neon', '#39FF14', '0', 3);
INSERT INTO cosmetico (id, nombre, valor_hex_url, es_premium, id_tipo_cosmetico)
VALUES (103, 'Insignia Fundador', '#C0C0C0', '0', 2);

-- Usuarios: password son hashes ficticios de demostracion, no utilizables para login.
-- El usuario mrossi es Free y ya tiene un cosmetico y un beneficio para demostrar
-- que el plan Free tambien accede a recompensas.
INSERT INTO usuario (id_usuario, nombre_usuario, email, password, fecha_nacimiento, fecha_registro, pais_id_pais, es_premium, cosmetico_id)
VALUES (1, 'jdoe', 'jdoe@example.com', 'demo_hash_not_for_auth_123', TO_DATE('1995-05-15', 'YYYY-MM-DD'), SYSTIMESTAMP, 1, '1', 100);
INSERT INTO usuario (id_usuario, nombre_usuario, email, password, fecha_nacimiento, fecha_registro, pais_id_pais, es_premium, cosmetico_id)
VALUES (2, 'mrossi', 'mrossi@example.com', 'demo_hash_not_for_auth_456', TO_DATE('1998-10-20', 'YYYY-MM-DD'), SYSTIMESTAMP, 2, '0', 101);
INSERT INTO usuario (id_usuario, nombre_usuario, email, password, fecha_nacimiento, fecha_registro, pais_id_pais, es_premium, cosmetico_id)
VALUES (3, 'agarcia', 'agarcia@example.com', 'demo_hash_not_for_auth_789', TO_DATE('2001-02-10', 'YYYY-MM-DD'), SYSTIMESTAMP, 3, '1', 102);
INSERT INTO usuario (id_usuario, nombre_usuario, email, password, fecha_nacimiento, fecha_registro, pais_id_pais, es_premium, cosmetico_id)
VALUES (4, 'llopez', 'llopez@example.com', 'demo_hash_not_for_auth_321', TO_DATE('1990-12-05', 'YYYY-MM-DD'), SYSTIMESTAMP, 5, '1', 103);

-- Discograficas
INSERT INTO discografica (id_discografica, nombre, pais_id_pais) VALUES (1, 'Sony Music', 3);
INSERT INTO discografica (id_discografica, nombre, pais_id_pais) VALUES (2, 'Universal Music', 1);
INSERT INTO discografica (id_discografica, nombre, pais_id_pais) VALUES (3, 'Warner Music', 5);
INSERT INTO discografica (id_discografica, nombre, pais_id_pais) VALUES (4, 'EMI Records', 2);

-- Artistas
INSERT INTO artista (id_artista, nombre_artistico, biografia, verificado) VALUES (1, 'Los Prisioneros', 'Banda chilena de rock y pop rock.', '1');
INSERT INTO artista (id_artista, nombre_artistico, biografia, verificado) VALUES (2, 'Soda Stereo', 'Banda argentina de rock alternativo.', '1');
INSERT INTO artista (id_artista, nombre_artistico, biografia, verificado) VALUES (3, 'Rosalia', 'Cantante y compositora espanola.', '1');
INSERT INTO artista (id_artista, nombre_artistico, biografia, verificado) VALUES (4, 'Charly Garcia', 'Musico, cantautor y productor argentino.', '1');

-- Albumes
INSERT INTO album (id_album, titulo, fecha_lanzamiento, id_discografica) VALUES (1, 'Corazones', TO_DATE('1990-05-20', 'YYYY-MM-DD'), 2);
INSERT INTO album (id_album, titulo, fecha_lanzamiento, id_discografica) VALUES (2, 'Cancion Animal', TO_DATE('1990-08-07', 'YYYY-MM-DD'), 1);
INSERT INTO album (id_album, titulo, fecha_lanzamiento, id_discografica) VALUES (3, 'El Mal Querer', TO_DATE('2018-11-02', 'YYYY-MM-DD'), 1);
INSERT INTO album (id_album, titulo, fecha_lanzamiento, id_discografica) VALUES (4, 'Clics Modernos', TO_DATE('1983-11-05', 'YYYY-MM-DD'), 4);

-- Relaciones album-artista
INSERT INTO album_artista (artista_id_artista, album_id_album) VALUES (1, 1);
INSERT INTO album_artista (artista_id_artista, album_id_album) VALUES (2, 2);
INSERT INTO album_artista (artista_id_artista, album_id_album) VALUES (3, 3);
INSERT INTO album_artista (artista_id_artista, album_id_album) VALUES (4, 4);

-- Canciones de catalogo (metadatos; los archivos de audio permanecen en el dispositivo)
INSERT INTO cancion (id_cancion, titulo, duracion_segundos, es_explicita, id_album, fecha_lanzamiento_oficial, en_acceso_anticipado)
VALUES (10, 'Tren al Sur', 336, '0', 1, TO_DATE('1990-05-20', 'YYYY-MM-DD'), '0');
INSERT INTO cancion (id_cancion, titulo, duracion_segundos, es_explicita, id_album, fecha_lanzamiento_oficial, en_acceso_anticipado)
VALUES (20, 'De Musica Ligera', 212, '0', 2, TO_DATE('1990-08-07', 'YYYY-MM-DD'), '0');
INSERT INTO cancion (id_cancion, titulo, duracion_segundos, es_explicita, id_album, fecha_lanzamiento_oficial, en_acceso_anticipado)
VALUES (30, 'Malamente', 150, '1', 3, TO_DATE('2018-05-30', 'YYYY-MM-DD'), '0');
INSERT INTO cancion (id_cancion, titulo, duracion_segundos, es_explicita, id_album, fecha_lanzamiento_oficial, en_acceso_anticipado)
VALUES (40, 'Nos Siguen Pegando Abajo', 208, '0', 4, TO_DATE('1983-11-05', 'YYYY-MM-DD'), '0');

INSERT INTO cancion_artista (cancion_id_cancion, artista_id_artista) VALUES (10, 1);
INSERT INTO cancion_artista (cancion_id_cancion, artista_id_artista) VALUES (20, 2);
INSERT INTO cancion_artista (cancion_id_cancion, artista_id_artista) VALUES (30, 3);
INSERT INTO cancion_artista (cancion_id_cancion, artista_id_artista) VALUES (40, 4);

-- Generos
INSERT INTO genero (id_genero, nombre) VALUES (1, 'Rock en Espanol');
INSERT INTO genero (id_genero, nombre) VALUES (2, 'Synthpop');
INSERT INTO genero (id_genero, nombre) VALUES (3, 'Nuevo Flamenco');
INSERT INTO genero (id_genero, nombre) VALUES (4, 'New Wave');

INSERT INTO cancion_genero (cancion_id_cancion, genero_id_genero) VALUES (10, 2);
INSERT INTO cancion_genero (cancion_id_cancion, genero_id_genero) VALUES (20, 1);
INSERT INTO cancion_genero (cancion_id_cancion, genero_id_genero) VALUES (30, 3);
INSERT INTO cancion_genero (cancion_id_cancion, genero_id_genero) VALUES (40, 4);

-- Playlists
INSERT INTO playlist (id_playlist, titulo, descripcion, es_publica, es_colaborativa, fecha_creacion)
VALUES (500, 'Lo mejor del Rock 90s', 'Canciones destacadas de la decada.', '1', '0', SYSTIMESTAMP);
INSERT INTO playlist (id_playlist, titulo, descripcion, es_publica, es_colaborativa, fecha_creacion)
VALUES (501, 'Clasicos Iberoamericanos', 'Joyas musicales en espanol.', '1', '1', SYSTIMESTAMP);
INSERT INTO playlist (id_playlist, titulo, descripcion, es_publica, es_colaborativa, fecha_creacion)
VALUES (502, 'Vibes Privadas', 'Solo para mi.', '0', '0', SYSTIMESTAMP);

INSERT INTO usuario_playlist (usuario_id_usuario, playlist_id_playlist) VALUES (1, 500);
INSERT INTO usuario_playlist (usuario_id_usuario, playlist_id_playlist) VALUES (3, 501);
INSERT INTO usuario_playlist (usuario_id_usuario, playlist_id_playlist) VALUES (4, 502);

INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (500, 10);
INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (500, 20);
INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (501, 10);
INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (501, 30);
INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (501, 40);
INSERT INTO playlist_cancion (playlist_id_playlist, cancion_id_cancion) VALUES (502, 30);

-- Beneficios: el usuario Free mrossi tambien recibe uno.
INSERT INTO beneficio_usuario (id_beneficio, usuario_id_usuario, artista_id_artista, tipo_beneficio, fecha_otorgado, fecha_expiracion)
VALUES (1, 1, 1, 'Pase de Fan Destacado', SYSTIMESTAMP, TO_DATE('2027-12-31', 'YYYY-MM-DD'));
INSERT INTO beneficio_usuario (id_beneficio, usuario_id_usuario, artista_id_artista, tipo_beneficio, fecha_otorgado, fecha_expiracion)
VALUES (2, 3, 3, 'Preventa Exclusiva', SYSTIMESTAMP, TO_DATE('2027-10-01', 'YYYY-MM-DD'));
INSERT INTO beneficio_usuario (id_beneficio, usuario_id_usuario, artista_id_artista, tipo_beneficio, fecha_otorgado, fecha_expiracion)
VALUES (3, 2, 2, 'Insignia de Comunidad', SYSTIMESTAMP, TO_DATE('2027-12-31', 'YYYY-MM-DD'));

-- Metodos y transacciones de demostracion. No representan cobros por musica.
INSERT INTO metodo_pago (id_metodo_pago, tipo_metodo, proveedor_token, usuario_id_usuario)
VALUES (1, 'Tarjeta de Credito', 'demo_token_visa_001', 1);
INSERT INTO metodo_pago (id_metodo_pago, tipo_metodo, proveedor_token, usuario_id_usuario)
VALUES (2, 'PayPal', 'demo_token_paypal_002', 3);
INSERT INTO metodo_pago (id_metodo_pago, tipo_metodo, proveedor_token, usuario_id_usuario)
VALUES (3, 'Tarjeta de Debito', 'demo_token_debito_003', 4);

INSERT INTO transaccion_pago (id_pago, monto, moneda, fecha_pago, estado_pago, id_metodo_pago)
VALUES (1, 9.99, 'USD', SYSTIMESTAMP, 'COMPLETED', 1);
INSERT INTO transaccion_pago (id_pago, monto, moneda, fecha_pago, estado_pago, id_metodo_pago)
VALUES (2, 14.99, 'EUR', SYSTIMESTAMP, 'COMPLETED', 2);
INSERT INTO transaccion_pago (id_pago, monto, moneda, fecha_pago, estado_pago, id_metodo_pago)
VALUES (3, 9.99, 'USD', SYSTIMESTAMP, 'PENDING', 3);

-- Inventario: el usuario Free tambien posee cosmeticos y puede obtenerlos
-- como recompensa; id_pago NULL indica que no se compro mediante una transaccion.
INSERT INTO inventario_usuario (id, fecha_adquisicion, usuario_id_usuario, cosmetico_id, id_pago)
VALUES (1, CURRENT_TIMESTAMP, 1, 100, NULL);
INSERT INTO inventario_usuario (id, fecha_adquisicion, usuario_id_usuario, cosmetico_id, id_pago)
VALUES (2, CURRENT_TIMESTAMP, 3, 102, NULL);
INSERT INTO inventario_usuario (id, fecha_adquisicion, usuario_id_usuario, cosmetico_id, id_pago)
VALUES (3, CURRENT_TIMESTAMP, 4, 103, NULL);
INSERT INTO inventario_usuario (id, fecha_adquisicion, usuario_id_usuario, cosmetico_id, id_pago)
VALUES (4, CURRENT_TIMESTAMP, 2, 101, NULL);

-- Historial de reproducciones: registra metadatos de escucha, no audio.
INSERT INTO stream_log (id_log, id_usuario, id_cancion, fecha_hora, segundos_reproducidos, id_pais)
VALUES (1, 1, 10, SYSTIMESTAMP, 336, 1);
INSERT INTO stream_log (id_log, id_usuario, id_cancion, fecha_hora, segundos_reproducidos, id_pais)
VALUES (2, 2, 20, SYSTIMESTAMP, 100, 2);
INSERT INTO stream_log (id_log, id_usuario, id_cancion, fecha_hora, segundos_reproducidos, id_pais)
VALUES (3, 3, 30, SYSTIMESTAMP, 150, 5);
INSERT INTO stream_log (id_log, id_usuario, id_cancion, fecha_hora, segundos_reproducidos, id_pais)
VALUES (4, 4, 40, SYSTIMESTAMP, 200, 3);
INSERT INTO stream_log (id_log, id_usuario, id_cancion, fecha_hora, segundos_reproducidos, id_pais)
VALUES (5, 1, 20, SYSTIMESTAMP, 212, 1);

COMMIT;
PROMPT Datos de prueba insertados correctamente.
