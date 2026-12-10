# KRISIS — aplicación Full Stack

Plataforma musical con catálogo, cuentas, playlists, membresías, gamificación y reproducción de archivos de audio locales.

## Tecnologías

- Backend: Java 21, Spring Boot 3.5.7, Maven Wrapper, Spring JDBC.
- Oracle: Oracle AI Database 26ai Free, PDB `FREEPDB1`, driver `ojdbc11` 23.26.4.0.0.
- Frontend: React 18.3.1, Vite 6.0.5, JavaScript y CSS.
- Audio local: HTMLAudioElement + IndexedDB.
- Pruebas backend: JUnit 5, Spring Boot Test y MockMvc.

## Regla de negocio fundamental

Toda la música es 100% gratuita en Free y Premium. Ambos planes pueden obtener los mismos cosméticos y beneficios. Premium mejora las oportunidades de conseguir recompensas escuchando música; no restringe canciones, catálogo, cosméticos ni beneficios para Free. La probabilidad exacta de recompensa automática queda pendiente de definir. El valor Premium de 4.990 CLP es heredado del prototipo y solo se usa en checkout demostrativo; debe confirmarse antes de cualquier cobro real.

Los audios de usuario permanecen en IndexedDB del navegador. No existe carga de audio al backend ni almacenamiento de audio en Oracle/MongoDB.

## Requisitos

- JDK 21.
- Node.js 20 o superior y npm.
- Docker Desktop iniciado con el contenedor `oracle23c` en ejecución para el perfil Oracle.
- Conexión a Internet en la primera ejecución para Maven y npm.

## Preparar Oracle para la aplicación

El esquema académico de KRISIS conserva sus 20 tablas originales. Las migraciones aditivas (no destructivas) agregan soporte para la API (`FAVORITO_USUARIO`, `SESION_USUARIO`, `USUARIO.FECHA_INICIO_MEMBRESIA`, `PLAYLIST.CREADOR_ID_USUARIO`) y para la biblioteca local (`ARCHIVO_LOCAL_USUARIO`, `PLAYLIST_ARCHIVO_LOCAL`, `FAVORITO_ARCHIVO_LOCAL`, `HISTORIAL_ARCHIVO_LOCAL`). Ninguna tabla almacena los bytes de audio.

1. Conecta SQL*Plus como `KRISIS_ADMIN` a `FREEPDB1`.
2. Ejecuta una sola vez:

```sql
@/ruta/04_KRISIS_API_SUPPORT.sql
```

El archivo está en `database/oracle/04_KRISIS_API_SUPPORT.sql`. Después ejecuta `database/oracle/06_KRISIS_LOCAL_LIBRARY.sql` para registrar metadatos/fingerprints SHA-256 de archivos locales, las referencias de playlist, favoritos e historial local. Verifica con `05_KRISIS_API_VERIFY.sql` y `07_KRISIS_LOCAL_LIBRARY_VERIFY.sql`. Estas migraciones no eliminan datos ni reemplazan las 20 tablas académicas. Después de `06_KRISIS_LOCAL_LIBRARY.sql`, el esquema tendrá 26 tablas: 20 académicas y 6 de soporte (2 de API + 4 de biblioteca local). La migración 06 también reemplaza el cuerpo de `FN_PORCENTAJE_USUARIOS_ACTIVOS` conservando su firma, para sumar actividad de `STREAM_LOG` y `HISTORIAL_ARCHIVO_LOCAL`.

El proyecto incluye en `database/oracle/` el esquema, seed, verificación, migraciones de API/biblioteca y los scripts EV1/EV2 corregidos que ya se probaron en Oracle. `legacy-reference/` conserva los materiales originales previos.

## Validar y ejecutar el backend conectado a Oracle (Windows PowerShell)

Antes de activar Oracle en la aplicación, ejecuta una vez la migración aditiva `database/oracle/04_KRISIS_API_SUPPORT.sql` como `KRISIS_ADMIN` y comprueba el resultado con `05_KRISIS_API_VERIFY.sql`. La migración agrega 2 tablas de soporte y 2 columnas; no reemplaza ni elimina las 20 tablas académicas.

Asegúrate de que Docker Desktop y el contenedor `oracle23c` estén activos, y que `FREEPDB1` esté abierta. Abre PowerShell en `backend`.

Primero ejecuta las pruebas automatizadas con el perfil `demo` (sin conectar a Oracle):

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
.\mvnw.cmd test
```

Después, en la misma terminal, activa el perfil Oracle y levanta el backend:

```powershell
$env:SPRING_PROFILES_ACTIVE = "oracle"
$env:KRISIS_DB_URL = "jdbc:oracle:thin:@//localhost:1521/FREEPDB1"
$env:KRISIS_DB_USERNAME = "KRISIS_ADMIN"
$secure = Read-Host "Contraseña de KRISIS_ADMIN" -AsSecureString
$ptr = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($secure)
try { $env:KRISIS_DB_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($ptr) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($ptr) }
.\mvnw.cmd spring-boot:run
```

No ejecutes la suite de pruebas actual con el perfil `oracle`: los tests de catálogo existentes usan identificadores de datos demo. Primero se ejecutan en `demo`; luego se realizan las pruebas manuales de humo indicadas en `docs/ORACLE_API_CONNECT.md` contra Oracle.

La contraseña no debe escribirse en código, `application.properties`, `.env` versionado ni enviarse por chat. Al cerrar la terminal, la variable temporal desaparece.

El endpoint `http://localhost:8080/api/v1/health` verifica también `SELECT 1 FROM DUAL` en modo Oracle. Si Oracle no está disponible, devuelve HTTP 503.

## Ejecutar el backend en modo demo (sin Oracle)

El perfil por defecto es `demo` y usa `DemoKrisisAdapter` en memoria:

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
Remove-Item Env:KRISIS_DB_PASSWORD -ErrorAction SilentlyContinue
.\mvnw.cmd spring-boot:run
```

Los datos de modo demo se pierden al reiniciar Spring Boot.

## Ejecutar el frontend (segunda terminal)

```powershell
cd frontend
npm ci
npm run dev
```

Frontend: `http://localhost:5173`

Para cambiar la URL de API, copia `frontend/.env.example` a `frontend/.env` y define `VITE_API_URL`.

## Funcionalidades conectadas a Oracle

- Registro e inicio de sesión; BCrypt para contraseñas nuevas y sesiones con token SHA-256 almacenado en Oracle.
- Perfil y país.
- Catálogo relacional académico/temporal: canciones, artistas, álbumes y géneros (se trasladará a MongoDB más adelante). La reproducción real se realiza exclusivamente desde archivos locales importados por cada usuario.
- Playlists sincronizadas y referencias a archivos locales mediante `PLAYLIST_ARCHIVO_LOCAL`; las playlists privadas de dispositivo también pueden permanecer en IndexedDB.
- Metadatos de archivos locales (nombre, título, artista opcional, tamaño, MIME, duración opcional y SHA-256) mediante `ARCHIVO_LOCAL_USUARIO`. Solo se sincroniza metadata; nunca se envía el Blob.
- Favoritos de catálogo heredado en `FAVORITO_USUARIO` y favoritos de audio local en `FAVORITO_ARCHIVO_LOCAL`.
- Historial académico de catálogo en `STREAM_LOG` y reproducciones de audio local en `HISTORIAL_ARCHIVO_LOCAL`. El historial de dispositivo continúa en IndexedDB.
- Membresía Free/Premium en `USUARIO.ES_PREMIUM`; cambio mediante el package PL/SQL.
- Inventario y cosméticos para ambos planes, sin restricción por la bandera heredada `COSMETICO.ES_PREMIUM`.
- Checkout demostrativo y transacciones: no procesa pagos reales.
- Rankings a partir de `STREAM_LOG` y `HISTORIAL_ARCHIVO_LOCAL`.
- Llamadas desde la API al package PL/SQL para mayoría de edad, usuarios activos y reporte de membresías.

## Endpoints de integración PL/SQL

- `GET /api/v1/users/me/eligibility` — ejecuta `PKG_GESTION_USUARIOS.CONSULTAR_MAYORIA_EDAD`.
- `GET /api/v1/membership/report` — ejecuta `PKG_GESTION_USUARIOS.MOSTRAR_REPORTE_PLANES`.
- `GET /api/v1/membership/metrics/active-users` — ejecuta `PKG_GESTION_USUARIOS.CONSULTAR_ACTIVIDAD`.
- `POST /api/v1/membership/activate` y checkout demo — actualiza mediante `PKG_GESTION_USUARIOS.ACTUALIZAR_PLAN`.

Endpoints protegidos usan `Authorization: Bearer <token>`.

## Importante sobre cuentas semilla

Los usuarios `jdoe`, `mrossi`, `agarcia` y `llopez` se insertaron con cadenas ficticias de contraseña, no hashes BCrypt utilizables. Para iniciar sesión en la web, crea una cuenta nueva desde el formulario de registro. Su contraseña se guardará hasheada en Oracle.

## Límites conocidos antes de MongoDB

- `CANCION`, `ARTISTA`, `ALBUM` y `GENERO` conservan el catálogo académico de metadatos. La reproducción real de KRISIS utiliza exclusivamente archivos importados por el usuario en IndexedDB. MongoDB todavía no está conectado.
- La sincronización identifica el mismo archivo por SHA-256 y usuario. Al usar otro dispositivo, se debe importar el mismo archivo local para que la playlist sincronizada pueda reproducirlo. Si falta, la playlist conserva el metadato y muestra que el archivo no está disponible en ese dispositivo.
- La probabilidad exacta de recompensa Premium vs Free no está implementada: requiere definir el algoritmo/porcentajes. Actualmente ambos planes pueden obtener recompensas y cosméticos.
- El precio Premium de 4.990 CLP es un valor de demostración heredado; no se debe considerar precio comercial confirmado.
- El checkout es simulado, no procesa cargos.
- El esquema académico original no tenía favoritos ni sesión API ni propietario explícito; las extensiones están en `04_KRISIS_API_SUPPORT.sql`.
- El monto/plan no se almacena como FK de producto en `TRANSACCION_PAGO`; transacciones seed antiguas se muestran como transacción demo genérica.

## Próxima etapa

Con Oracle conectado y probado, implementaremos MongoDB para `CatalogRepositoryPort` usando `krisis_db.albumes`. Los DTO y endpoints REST se conservarán cuando el mapeo documental esté definido.
