# Arquitectura inicial

## Límites
- `frontend`: UI React, navegación y reproductor HTMLAudioElement.
- `frontend/src/services/musicLibrary.js`: persistencia local IndexedDB; no realiza peticiones HTTP para transferir audio.
- `backend`: API REST Spring Boot.
- `CatalogPort`: puerto de lectura de catálogo. `TemporaryCatalogAdapter` es un adaptador provisional en memoria.
- Futuro `Oracle...Adapter`: acceso JDBC/CallableStatement para objetos PL/SQL que acordemos implementar. No existe todavía.
- Futuro `Mongo...Adapter`: acceso documental y CRUD que acordemos implementar. No existe todavía.

## Flujo de música
Seleccionar archivos -> IndexedDB -> Blob URL temporal -> elemento HTMLAudioElement. No se envían bytes al backend.

## Flujo de catálogo
React -> HTTP JSON -> CatalogController -> CatalogService -> CatalogPort -> TemporaryCatalogAdapter. Sustituiremos el adaptador provisional por integraciones reales cuando implementemos las bases de datos juntos.
