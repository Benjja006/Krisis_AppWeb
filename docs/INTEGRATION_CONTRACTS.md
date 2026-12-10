# Contratos de integración de KRISIS

## Estado actual

- **El adaptador Oracle y el perfil `oracle` están implementados** mediante `OracleKrisisAdapter` y Spring JDBC. El usuario ya ejecutó y verificó la migración 04; falta ejecutar la migración 06 para la biblioteca local.
- El perfil `demo` conserva `DemoKrisisAdapter` para desarrollo sin base de datos.
- El catálogo se lee temporalmente desde las tablas Oracle (`CANCION`, `ARTISTA`, `ALBUM`, `GENERO` y tablas puente). Cuando conectemos MongoDB, sustituiremos únicamente la implementación de `CatalogRepositoryPort` por el adaptador Mongo, después de definir qué campos/documentos son fuente maestra.
- Los archivos de audio siguen exclusivamente en IndexedDB del navegador. No existe upload de audio.

## Conexión Oracle

- URL por defecto: `jdbc:oracle:thin:@//localhost:1521/FREEPDB1`.
- Usuario por defecto: `KRISIS_ADMIN`.
- Contraseña: variable de entorno `KRISIS_DB_PASSWORD`; nunca se guarda en el repositorio.
- Driver: `com.oracle.database.jdbc:ojdbc11:23.26.4.0.0`, compatible con JDK 21 y Oracle Database 26ai según la ficha de Maven Central y la matriz/documentación JDBC de Oracle.
- Activación: `SPRING_PROFILES_ACTIVE=oracle`.

La migración `database/oracle/04_KRISIS_API_SUPPORT.sql` ya fue ejecutada como `KRISIS_ADMIN` en el PC del usuario. Esta extensión agrega:

- `FAVORITO_USUARIO`: favoritos persistentes con FK a usuario y canción.
- `SESION_USUARIO`: hash SHA-256 de tokens, expiración e integridad referencial; no guarda el token plano.
- `USUARIO.FECHA_INICIO_MEMBRESIA`: fecha de inicio del plan.
- `PLAYLIST.CREADOR_ID_USUARIO`: permite distinguir al propietario de los usuarios asociados a una playlist.

Las 20 tablas académicas originales permanecen sin cambios. Tras aplicar `04_KRISIS_API_SUPPORT.sql` habrá 22 tablas (20 académicas + 2 de soporte API). Tras ejecutar `06_KRISIS_LOCAL_LIBRARY.sql` habrá 26 tablas (20 académicas + 6 de soporte). La migración 06 también reemplaza el cuerpo de `FN_PORCENTAJE_USUARIOS_ACTIVOS`, sin cambiar su firma, para incluir actividad de audio local además de `STREAM_LOG`. Las columnas adicionales son soporte de integración.

## Reglas de negocio de membresía

- Toda la música y el catálogo son 100% gratuitos en Free y Premium.
- Ambos planes pueden acceder a todos los cosméticos y beneficios.
- Premium mejora las oportunidades de obtener recompensas al escuchar música; no bloquea canciones, cosméticos ni beneficios a Free.
- La columna heredada `COSMETICO.ES_PREMIUM` no se utiliza para restringir el acceso a un cosmético.
- El mecanismo/probabilidad exacta de recompensa automática todavía requiere que el equipo defina sus reglas; la API actual persiste la adquisición de un artículo en inventario, pero no inventa probabilidades.
- El precio de 4.990 CLP se conserva solo como valor de demostración heredado del prototipo anterior. Debe confirmarse antes de implementar cobros reales.
- El checkout de la aplicación es demostrativo: registra una transacción `DEMO_APPROVED`, no captura tarjetas ni procesa un cobro.

## Correspondencia relacional

| API / módulo | Oracle | Notas |
|---|---|---|
| Usuarios | `USUARIO`, `PAIS` | BCrypt en `USUARIO.PASSWORD`; IDs numéricos expuestos como texto en DTO. |
| Sesiones | `SESION_USUARIO` (extensión API) | Guarda SHA-256 del token y expiración de 12 horas. |
| Catálogo temporal | `CANCION`, `ALBUM`, `ARTISTA`, `GENERO`, relaciones | Se moverá detrás de `CatalogRepositoryPort` hacia MongoDB más adelante. |
| Playlists | `PLAYLIST`, `USUARIO_PLAYLIST`, `PLAYLIST_CANCION` | `CREADOR_ID_USUARIO` es columna de integración para determinar propietario. |
| Favoritos | `FAVORITO_USUARIO` (extensión API) | La tabla no existía en el modelo original; no se confunde con beneficios. |
| Historial de catálogo académico | `STREAM_LOG` | Conserva las pruebas y reproducciones del catálogo relacional académico. |
| Archivos locales del usuario | `ARCHIVO_LOCAL_USUARIO` | Metadatos + SHA-256; el Blob permanece en IndexedDB. |
| Playlists de archivos locales | `PLAYLIST_ARCHIVO_LOCAL` | Vincula playlist de cuenta con el archivo local registrado por su propietario. |
| Favoritos de archivos locales | `FAVORITO_ARCHIVO_LOCAL` | Favoritos de audio importado por el usuario. |
| Historial de archivos locales | `HISTORIAL_ARCHIVO_LOCAL` | Guarda segundos escuchados y metadatos, nunca audio. |
| Membresía | `USUARIO.ES_PREMIUM`, `FECHA_INICIO_MEMBRESIA` | Cambio de plan invoca `PKG_GESTION_USUARIOS.ACTUALIZAR_PLAN`. |
| Cosméticos | `COSMETICO`, `TIPO_COSMETICO` | Accesibles a ambos planes. `ES_PREMIUM` se ignora como restricción. |
| Inventario | `INVENTARIO_USUARIO`, `USUARIO.COSMETICO_ID` | `ID_PAGO` nulo representa adquisición por recompensa/demo. |
| Beneficios | `BENEFICIO_USUARIO` | Se conserva la relación usuario-artista del modelo original. |
| Métodos/transacciones | `METODO_PAGO`, `TRANSACCION_PAGO` | Solo método demo; no se guardan PAN/CVV. |
| Rankings | `STREAM_LOG`, `HISTORIAL_ARCHIVO_LOCAL`, `USUARIO`, `PAIS` | Agrega segundos del catálogo académico y de archivos locales; permite filtro por país. |

## Integración PL/SQL desde Spring Boot

- Cambiar plan: `PKG_GESTION_USUARIOS.ACTUALIZAR_PLAN`, que delega en `PR_ACTUALIZAR_PLAN_USUARIO`.
- Verificar mayoría de edad: `PKG_GESTION_USUARIOS.CONSULTAR_MAYORIA_EDAD`.
- Porcentaje de usuarios activos: `PKG_GESTION_USUARIOS.CONSULTAR_ACTIVIDAD`.
- Reporte Free/Premium: `PKG_GESTION_USUARIOS.MOSTRAR_REPORTE_PLANES`, que delega en `SP_REPORTE_USUARIOS_PREMIUM`.
- Trigger `TRG_LIMPIAR_DATOS_USUARIO`: se activa al registrar o actualizar el nombre/email.
- Trigger `TRG_PROTEGER_HISTORIAL_STREAM`: protege las eliminaciones sobre `STREAM_LOG`.

API adicional para mostrar llamadas PL/SQL:

- `GET /api/v1/users/me/eligibility` (requiere Bearer).
- `GET /api/v1/membership/report` (requiere Bearer; invoca el package procedure).
- `GET /api/v1/membership/metrics/active-users` (usa la función del package).

## Cuentas semilla

Las cuatro cuentas incluidas en el script de datos (`jdoe`, `mrossi`, `agarcia`, `llopez`) tienen cadenas ficticias en `PASSWORD`, expresamente no utilizables para iniciar sesión. Registrar una cuenta nueva desde la web para probar autenticación; la API guarda un hash BCrypt válido.

## Audio local

- `Blob` de audio, playlists privadas de dispositivo e historial local de navegación permanecen en IndexedDB.
- La app puede sincronizar metadatos de biblioteca, referencias de playlist, favoritos y eventos de escucha (SHA-256 + segundos) con Oracle. No se envía audio a Spring Boot, Oracle o MongoDB.
- `STREAM_LOG` continúa para el catálogo académico; `HISTORIAL_ARCHIVO_LOCAL` registra escucha de archivos personales. La función de usuarios activos y los rankings consideran ambas fuentes.


## Biblioteca de archivos locales (Oracle)

- `POST /api/v1/users/me/local-tracks/sync` recibe un array de metadatos y SHA-256. No recibe audio, Blob, Base64 ni `multipart/form-data`.
- `GET /api/v1/users/me/local-tracks` devuelve metadatos sincronizados para la cuenta. El frontend decide si cada hash tiene un archivo físico disponible en la IndexedDB de este navegador.
- `POST/DELETE /api/v1/users/me/local-favorites/{sha256}` administra favoritos de audio local.
- `GET/POST /api/v1/users/me/local-history` consulta/guarda sesiones de escucha de audio local. El evento se registra al pausar/cambiar de pista con segundos realmente transcurridos; una pestaña cerrada abruptamente podría no alcanzar a enviar el último tramo.
- `POST/DELETE /api/v1/playlists/{playlistId}/local-tracks/{sha256}` agrega o quita una referencia local de una playlist de cuenta. El backend exige que el hash esté previamente sincronizado por el propietario y comprueba propiedad de la playlist.
- `GET /api/v1/playlists` y `GET /api/v1/playlists/{id}` incluyen `localTrackHashes` para vinculación y `localTracks` con título/artista/álbum/tamaño/duración para mostrar metadatos de listas públicas; no incluyen audio ni rutas de descarga.
- Tablas nuevas por migración 06: `ARCHIVO_LOCAL_USUARIO`, `PLAYLIST_ARCHIVO_LOCAL`, `FAVORITO_ARCHIVO_LOCAL`, `HISTORIAL_ARCHIVO_LOCAL`. No hay BLOB ni URL de audio en Oracle. Después de ejecutar 06, el esquema tendrá 26 tablas.
- El fingerprint SHA-256 permite reconocer el mismo archivo al reimportarlo en otro dispositivo. Si el archivo no está en la IndexedDB local, la playlist se muestra como no disponible hasta importarlo.
- Las tablas `CANCION`, `PLAYLIST_CANCION` y `STREAM_LOG` se conservan para el catálogo/ejercicios académicos anteriores; la reproducción personal del usuario usa `ARCHIVO_LOCAL_USUARIO` y `HISTORIAL_ARCHIVO_LOCAL`.
