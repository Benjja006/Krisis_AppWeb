# KRISIS — estado de desarrollo

## Arquitectura actual

- Backend: Java 21, Spring Boot 3.5.7 y Maven Wrapper.
- Frontend: React 18 + Vite 6.
- Perfil `demo`: adaptador en memoria para pruebas y desarrollo.
- Perfil `oracle`: `OracleKrisisAdapter` con Spring JDBC hacia `KRISIS_ADMIN@FREEPDB1`.
- Audio: exclusivamente IndexedDB en el navegador. Ningún Blob, Base64, archivo ni URL de audio se envía a Spring Boot, Oracle o MongoDB.
- Catálogo relacional académico: `CANCION`, `ARTISTA`, `ALBUM` y `GENERO` conservan metadatos de referencia. La reproducción personal se realiza únicamente con archivos que cada usuario importa localmente.

## Oracle y trabajo académico verificado por el usuario

- Contenedor Docker `oracle23c` y PDB `FREEPDB1` recuperados y operativos.
- Usuario `KRISIS_ADMIN` creado de forma independiente; las 14 tablas del otro proyecto (`USUARIO_DESARROLLADOR`) no se modificaron.
- Esquema KRISIS creado con 20 tablas y datos de prueba.
- EV1 ejecutada en Oracle: cursor de historial, cursor parametrizado + RECORD + loops anidados, RECORD de perfil y VARRAY.
- EV2 ejecutada en Oracle: dos procedimientos, dos funciones, dos triggers, package y body; integración final terminó con ROLLBACK. Verificador mostró 8 objetos VALID y 0 errores de compilación.
- Migración `04_KRISIS_API_SUPPORT.sql` ejecutada y verificada: `FAVORITO_USUARIO`, `SESION_USUARIO`, `USUARIO.FECHA_INICIO_MEMBRESIA` y `PLAYLIST.CREADOR_ID_USUARIO`. En esa etapa había 22 tablas.
- Desde KRISIS Web se validaron `/api/v1/health` (`oracle_connected`), lectura de canciones/artistas/álbumes/géneros, registro (usuario 1042), inicio de sesión, sesión persistida en `SESION_USUARIO` y favoritos de catálogo.

## Biblioteca local sincronizada con Oracle — código incluido en este ZIP

- IndexedDB conserva el Blob, ID local, playlists privadas del dispositivo e historial local del navegador.
- `ensureLocalTrackHash` calcula SHA-256 dentro del navegador y guarda la huella en IndexedDB.
- `/api/v1/users/me/local-tracks/sync` envía solo JSON de metadatos y huella SHA-256; el audio no sale del navegador.
- Oracle registra los metadatos en `ARCHIVO_LOCAL_USUARIO`, identificados por usuario + SHA-256.
- Playlists de cuenta se guardan en `PLAYLIST` y relacionan metadatos locales mediante `PLAYLIST_ARCHIVO_LOCAL`. Las playlists privadas del dispositivo siguen en IndexedDB.
- Favoritos de archivos personales se guardan en `FAVORITO_ARCHIVO_LOCAL`; actividad de reproducción se registra en `HISTORIAL_ARCHIVO_LOCAL`.
- Las respuestas de playlists incluyen metadatos de referencias locales, para que las listas públicas identifiquen las canciones aunque el visitante no tenga sus archivos importados.
- Las playlists antiguas del dispositivo no se migran automáticamente a Oracle; continúan intactas en IndexedDB.
- La migración `06_KRISIS_LOCAL_LIBRARY.sql` crea cuatro tablas de soporte y reemplaza el cuerpo de `FN_PORCENTAJE_USUARIOS_ACTIVOS` manteniendo su firma, para considerar `STREAM_LOG` y `HISTORIAL_ARCHIVO_LOCAL`.

## Pendiente inmediato en el PC del usuario

1. Ejecutar como `KRISIS_ADMIN` `database/oracle/06_KRISIS_LOCAL_LIBRARY.sql`.
2. Ejecutar `database/oracle/07_KRISIS_LOCAL_LIBRARY_VERIFY.sql`; después de la migración deben existir 26 tablas (20 académicas + 6 de soporte).
3. Reemplazar el proyecto local por el contenido de este ZIP, conservar `.env` local si existe (no versionarlo) y ejecutar `npm ci` en `frontend`.
4. Ejecutar los comandos de prueba en PowerShell desde `backend` (no dentro de SQL*Plus); la secuencia exacta está en `README.md` y `docs/QA_CHECKLIST.md`.
5. Ejecutar `mvnw.cmd test` con perfil `demo`; luego iniciar el backend con perfil `oracle` y probar sincronización de un archivo, playlist, favorito e historial.
6. Confirmar en Network que solo se envían SHA-256/metadatos/segundos escuchados y nunca el Blob.

## Pendiente para pasar a MongoDB

- Ejecutar y validar la migración 06 y el flujo local end-to-end.
- Definir si se extraerán metadatos musicales (ID3) o si el usuario los completará manualmente; actualmente el título se deriva del nombre y el artista se infiere si usa `Artista - Título`.
- Diseñar la estructura de `krisis_db.albumes` y resolver la fuente maestra del catálogo académico antes de mover `CatalogRepositoryPort` a MongoDB.
- Definir el algoritmo/probabilidades exactas de recompensas Free/Premium. Ambos planes deben seguir accediendo a toda la música y a los mismos cosméticos/beneficios; Premium solo aumenta oportunidades.
- Reemplazar checkout de demostración y endurecer sesiones/autenticación antes de cualquier despliegue público.

## Verificación del paquete

- El parseo de JSX/JavaScript se verificó con Babel en los archivos fuente.
- La compilación Maven y `npm run build` no se declaran aprobadas en este entorno de empaquetado: deben ejecutarse en Windows con `mvnw.cmd test`, `npm ci` y `npm run build`. El ZIP no incluye `node_modules` ni `target`.
