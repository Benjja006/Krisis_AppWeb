# Arquitectura KRISIS

## Límites y responsabilidades

- `frontend`: interfaz React, navegación y reproducción local.
- `frontend/src/services/musicLibrary.js`: blobs, playlists locales e historial privado de archivos seleccionados/reproducidos en IndexedDB. No realiza solicitudes HTTP para transferir audio.
- `frontend/src/hooks/useAudioPlayer.js`: estados y ciclo de vida de HTMLAudioElement, Blob URLs, cola, aleatorio, repetición, seek y volumen.
- `frontend/src/services/api.js`: comunicación HTTP JSON y token de demo.
- `backend/api`: controladores REST y contratos HTTP.
- `backend/service`: orquestación y reglas de aplicación.
- `backend/model`: DTOs/contratos de request y response.
- `backend/persistence/KrisisRepositoryPort`: puerto de aplicación que agrupa contratos especializados.
- `CatalogRepositoryPort`: límite del catálogo. En la fase actual, sus metadatos se leen temporalmente desde Oracle; la implementación futura pasará a MongoDB.
- `AccountRepositoryPort`, `PlaylistRepositoryPort`, `MembershipRepositoryPort`, `GamificationRepositoryPort` y `PaymentRepositoryPort`: contratos de datos relacionales.
- `DemoKrisisAdapter`: adaptador en memoria, activado con perfil `demo` (por defecto) para ejecutar la aplicación sin Oracle.
- `OracleKrisisAdapter`: adaptador Oracle activado con perfil `oracle`; usa Spring JDBC, BCrypt para nuevas contraseñas, tokens de sesión almacenados como SHA-256 y llamadas al package PL/SQL.

## Flujo de audio local y sincronización de metadatos

Seleccionar archivos desde el dispositivo -> `saveLocalTracks` -> IndexedDB `krisis-local-library.tracks` -> `getLocalTracks` -> Blob URL temporal -> HTMLAudioElement. Las playlists privadas del dispositivo y su historial local permanecen en stores separados de IndexedDB.

Cuando el usuario inicia sesión, `ensureLocalTrackHash` calcula SHA-256 dentro del navegador y persiste la huella en IndexedDB. React envía únicamente metadatos descriptivos (nombre, título derivado del archivo, artista si el nombre sigue el patrón `Artista - Título`, MIME, tamaño y duración si está disponible) a `/api/v1/users/me/local-tracks/sync`. El Blob no se serializa ni se adjunta a ninguna solicitud. La huella se calcula con Web Crypto SHA-256 en el navegador; identifica el archivo exacto y no pretende identificar una obra musical si el audio fue re-encodeado o editado.

Oracle conserva esos metadatos en `ARCHIVO_LOCAL_USUARIO`, identificados por usuario y SHA-256. Las playlists sincronizadas se almacenan en `PLAYLIST` y relacionan hashes con la tabla mediante `PLAYLIST_ARCHIVO_LOCAL`. La API incluye metadatos descriptivos de las referencias de una playlist pública para que se puedan identificar aunque el visitante aún no tenga el audio importado. Favoritos e historial local usan `FAVORITO_ARCHIVO_LOCAL` e `HISTORIAL_ARCHIVO_LOCAL`. Al abrir una playlist en otro equipo, KRISIS busca cada SHA-256 en la IndexedDB de ese navegador; si no encuentra el Blob, conserva el registro y solicita importar el mismo archivo. La sincronización no hace que el audio sea descargable desde el servidor.

Los bytes de audio nunca llegan a Spring Boot. Al cambiar de pista/desmontar se revoca la Blob URL. Los audios se conservan en el almacenamiento del perfil y origen del navegador, sujeto a sus límites y a la política de almacenamiento del navegador. En producción, un service worker cachea el shell y recursos de la aplicación para que la interfaz ya visitada pueda abrirse offline; las llamadas API no se cachean y requieren backend/red.

## Flujo API

React -> `api.js` -> HTTP/JSON -> Controller -> `KrisisService` -> `KrisisRepositoryPort` -> adaptador activo por perfil (`DemoKrisisAdapter` o `OracleKrisisAdapter`).

En perfil Oracle, `OracleKrisisAdapter` escribe usuarios, sesiones, playlists, metadatos de biblioteca local, favoritos e historial local, además de membresía, inventario y transacciones demostrativas en Oracle. Las playlists de cuenta aceptan referencias a hashes de archivos locales; las playlists personales del navegador permanecen solo en IndexedDB. Invoca procedimientos/funciones del package `PKG_GESTION_USUARIOS`; los triggers se ejecutan automáticamente por Oracle al modificar las tablas. En perfil demo, los datos permanecen en memoria.

## Siguiente sustitución: MongoDB

El catálogo todavía se obtiene de Oracle como paso intermedio. En la siguiente etapa se implementará otro adaptador para `CatalogRepositoryPort` que lea `krisis_db.albumes` en MongoDB, conservando los DTO y endpoints REST. No se trasladarán bytes de audio.
