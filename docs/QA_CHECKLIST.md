# KRISIS — checklist de validación en Windows

Esta lista permite validar el paquete en el computador de desarrollo después de extraerlo.

## Preparación

- [ ] Usar JDK 21 (`java -version`).
- [ ] Usar Node.js 20+ y npm (`node -v`, `npm -v`).
- [ ] Abrir la carpeta raíz `KRISIS-app` en VS Code.
- [ ] No copiar una carpeta `node_modules` antigua desde otro sistema operativo.

## Backend

Desde PowerShell, primero elimina un perfil Oracle que pudiera haber quedado en esa terminal y prueba el adaptador demo:

```powershell
cd backend
Remove-Item Env:SPRING_PROFILES_ACTIVE -ErrorAction SilentlyContinue
.\mvnw.cmd test
.\mvnw.cmd spring-boot:run
```

- [ ] Las pruebas MockMvc finalizan correctamente.
- [ ] `http://localhost:8080/api/v1/health` devuelve `status: UP` y modo `DEMO_IN_MEMORY`.
- [ ] En perfil demo, `/api/v1/info` informa `demoMode=true` y `persistence=IN_MEMORY`. En perfil Oracle informa `persistence=ORACLE`. En ambos, `audioStorage=BROWSER_INDEXEDDB_ONLY`; MongoDB sigue pendiente.
- [ ] Probar registro, login, creación de playlist, favoritos y perfil.
- [ ] Probar checkout `demo-test`; debe informar `DEMO_APPROVED` sin solicitar tarjeta ni cobrar.

## Frontend

En una segunda terminal:

```powershell
cd frontend
npm ci
npm run build
npm run dev
```

- [ ] Vite inicia en `http://localhost:5173`.
- [ ] El indicador muestra API conectada cuando Spring Boot está activo.
- [ ] Importar archivos de audio; comprobar reproducción, pausa, anterior/siguiente, seek, volumen, aleatorio y repetición.
- [ ] Recargar y comprobar que las canciones, playlists locales e historial local siguen en IndexedDB.
- [ ] Comprobar que eliminar un archivo también lo retira de las playlists locales.
- [ ] Probar registro/login, edición de perfil, playlists sincronizadas con Oracle, favoritos locales y logout.
- [ ] Probar planes demo, inventario/cosméticos y filtro de ranking.

## Offline de la interfaz

El service worker se registra solo en build de producción. Para probarlo:

```powershell
npm run build
npm run preview
```

Abrir una vez la aplicación estando conectado, recargar para que el service worker controle la página y luego simular desconexión en DevTools. El shell y los recursos estáticos ya visitados pueden abrirse desde caché. Las API no se cachean; catálogo, cuentas y datos de demo necesitan backend. La reproducción de audios importados usa IndexedDB.

## Perfil Oracle

- [ ] Ejecutar `database/oracle/04_KRISIS_API_SUPPORT.sql` y comprobar 22 tablas.
- [ ] Ejecutar `database/oracle/06_KRISIS_LOCAL_LIBRARY.sql` y comprobar 26 tablas con `07_KRISIS_LOCAL_LIBRARY_VERIFY.sql`.
- [ ] Confirmar `/api/v1/health` con `mode=ORACLE` y `database=oracle_connected`.
- [ ] Probar registro/login, playlist sincronizada, referencia a archivo local, favoritos e historial local.
- [ ] Confirmar en Network que ninguna solicitud contiene Blob, Base64 ni `multipart/form-data`.
- [ ] Conservar el perfil `demo` para pruebas automatizadas y no ejecutar tests sobre el esquema Oracle académico.
- [ ] Antes de un despliegue público, endurecer autenticación, HTTPS, control de abuso, recuperación de cuenta y reemplazar checkout demo.


## Biblioteca local sincronizada con Oracle

- [ ] Importar un archivo de audio y confirmar que permanece en IndexedDB.
- [ ] Con sesión iniciada, confirmar en Network que `/local-tracks/sync` envía JSON con hash/metadatos, nunca el Blob ni multipart.
- [ ] Verificar que Oracle crea/actualiza un registro en `ARCHIVO_LOCAL_USUARIO` para el usuario.
- [ ] Cerrar/abrir sesión y comprobar que la huella se vuelve a sincronizar sin duplicar registros.
- [ ] Crear una playlist sincronizada y agregar un archivo importado.
- [ ] Verificar la relación en `PLAYLIST_ARCHIVO_LOCAL`.
- [ ] Comprobar que la playlist puede listar metadatos aunque el audio falte localmente.
- [ ] Reimportar el mismo archivo y confirmar que el SHA-256 lo vincula a la referencia existente.
- [ ] Agregar/quitar un favorito local y verificar `FAVORITO_ARCHIVO_LOCAL`.
- [ ] Reproducir y pausar/cambiar de pista; verificar `HISTORIAL_ARCHIVO_LOCAL` y los segundos reportados.
- [ ] Abrir la misma cuenta en otro perfil del navegador sin importar el archivo y confirmar aviso de archivo no disponible; después importarlo y confirmar reproducción local.
