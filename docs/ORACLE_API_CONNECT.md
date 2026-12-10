# Conectar KRISIS Web con Oracle 26ai

Esta guía aplica al proyecto actualizado que contiene `backend/`, `frontend/` y `database/oracle/`.

## Estado

El código del adaptador Oracle y el perfil `oracle` están implementados. En la instancia del equipo ya están creadas las 20 tablas académicas y los objetos PL/SQL EV1/EV2 están `VALID`. Falta aplicar la migración de soporte API y ejecutar la aplicación en el PC con el perfil Oracle para confirmar la conexión de extremo a extremo.

## 1. Aplicar extensión de soporte API (una vez)

La aplicación requiere dos tablas y dos columnas adicionales que no existían en el esquema académico original:

- `FAVORITO_USUARIO`
- `SESION_USUARIO`
- `USUARIO.FECHA_INICIO_MEMBRESIA`
- `PLAYLIST.CREADOR_ID_USUARIO`

Desde PowerShell, en la raíz del proyecto extraído:

```powershell
$project = (Get-Location).Path

docker cp "$project\database\oracle\04_KRISIS_API_SUPPORT.sql" oracle23c:/tmp/04_KRISIS_API_SUPPORT.sql
docker cp "$project\database\oracle\05_KRISIS_API_VERIFY.sql" oracle23c:/tmp/05_KRISIS_API_VERIFY.sql
```

Conecta como `KRISIS_ADMIN`:

```powershell
docker exec -it oracle23c sqlplus KRISIS_ADMIN@//localhost:1521/FREEPDB1
```

Dentro de SQL*Plus (`SQL>`), ejecuta:

```sql
@/tmp/04_KRISIS_API_SUPPORT.sql
@/tmp/05_KRISIS_API_VERIFY.sql
```

La verificación debe mostrar 22 tablas en total: 20 tablas del modelo académico + 2 tablas de soporte. Deben aparecer las dos columnas de soporte y la FK `PLAYLIST_CREADOR_FK`. La migración es aditiva, comprueba objetos existentes y no contiene `DROP TABLE`.

Sal de SQL*Plus con `EXIT;`.

## 2. Ejecutar pruebas backend en modo demo

Desde PowerShell, entra en `backend` y ejecuta pruebas con perfil demo (en memoria). Los tests actuales utilizan IDs demo como `song-001`; por eso no se deben ejecutar con perfil Oracle.

```powershell
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
.\mvnw.cmd test
```

## 3. Arrancar backend en modo Oracle

En la misma terminal de `backend`:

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

No pegues la contraseña en un comando ni la guardes en Git. El perfil Oracle requiere `KRISIS_DB_PASSWORD`; si no está definida, la aplicación debe fallar al arrancar en vez de usar credenciales por defecto.

En otra terminal, comprueba el estado:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health
Invoke-RestMethod http://localhost:8080/api/v1/info
```

Esperado en `/health`: `status = UP`, `mode = ORACLE`, `database = oracle_connected`.

## 4. Arrancar frontend

En una segunda terminal:

```powershell
cd frontend
npm ci
npm run dev
```

Abre `http://localhost:5173`.

## 5. Prueba manual desde la aplicación

Los cuatro usuarios insertados por el script seed tienen contraseñas ficticias, no son credenciales de inicio de sesión. Desde la web, registra una cuenta nueva con una contraseña de prueba y país incluido en el catálogo (Chile, Argentina, México, Colombia o España).

Valida los siguientes flujos:

1. El indicador lateral muestra `API conectada`.
2. El catálogo lista canciones, artistas, álbumes y géneros cargados en Oracle.
3. Cierra sesión y vuelve a iniciar sesión con la cuenta recién creada.
4. Edita el perfil; nombre/email se normalizan mediante `TRG_LIMPIAR_DATOS_USUARIO` cuando corresponda.
5. Consulta el perfil: mayoría de edad ejecuta `PKG_GESTION_USUARIOS.CONSULTAR_MAYORIA_EDAD`; métrica de usuarios activos ejecuta `CONSULTAR_ACTIVIDAD`.
6. Crea una playlist de catálogo y agrega/quita canciones; comprueba que queda guardada en Oracle.
7. Marca una canción favorita; comprueba la tabla `FAVORITO_USUARIO`.
8. Revisa Membresía: el reporte utiliza `MOSTRAR_REPORTE_PLANES`; ambos planes conservan acceso a música, cosméticos y beneficios.
9. En Cosméticos, un usuario Free también puede obtener y equipar artículos.
10. El checkout Premium es estrictamente demostrativo; registra `DEMO_APPROVED`, no cobra ni solicita tarjeta.

## 6. Separación entre audio local y catálogo

- Los archivos importados por el usuario, sus Blob, playlists locales e historial local permanecen en IndexedDB.
- No se envían archivos de audio al backend.
- No se insertan reproducciones de archivos personales en `STREAM_LOG`.
- Los endpoints de historial y rankings registran/consultan solamente canciones del catálogo relacional en esta fase.
- El catálogo está en Oracle temporalmente; más adelante `CatalogRepositoryPort` se implementará con MongoDB, sin cambiar los endpoints REST.

## 7. Diagnóstico rápido

- `ORA-00942` en la app: confirma que la migración 04 ya se aplicó y que la conexión usa `KRISIS_ADMIN` en `FREEPDB1`.
- `ORA-06550` o `PLS-00302`: verifica que los 8 objetos PL/SQL EV2 estén `VALID` con `06_VERIFICAR_OBJETOS.sql`.
- `ORA-00001` al registrar: correo/nombre de usuario ya está en uso; el trigger normaliza a minúsculas.
- `/health` devuelve 503: comprueba `docker ps`, `docker logs oracle23c` y la URL `jdbc:oracle:thin:@//localhost:1521/FREEPDB1`.
- No uses las cuentas semilla para autenticación: sus contraseñas son cadenas ficticias de demostración.
