# KRISIS — aplicación Full Stack

Base inicial de desarrollo para la Evaluación Final Transversal BDY1103.

## Stack aprobado
- Backend: Java 21, Spring Boot 3.5.7 y Maven.
- Frontend: React 18, Vite 6.
- Biblioteca musical privada: IndexedDB del navegador. Los archivos seleccionados no se envían a la API.
- Oracle PL/SQL y MongoDB: pendientes de implementación conjunta; los scripts previos se conservan en `legacy-reference/` sin modificaciones.

## Requisitos locales
- JDK 21.
- Maven 3.9+ (o Maven Wrapper si se incorpora en el entorno de desarrollo).
- Node.js 20+ y npm.

## Ejecutar
### Backend
```bash
cd backend
mvn spring-boot:run
```
API: `http://localhost:8080`
- `GET /api/v1/health`
- `GET /api/v1/catalog/songs`

### Frontend
```bash
cd frontend
npm install
npm run dev
```
Frontend: `http://localhost:5173`

## Estado de esta primera entrega
- [x] Estructura inicial backend Spring Boot + Maven.
- [x] Endpoint de salud.
- [x] Contrato de catálogo desacoplado (`CatalogPort`).
- [x] Adaptador temporal en memoria, identificado como temporal.
- [x] Estructura React + Vite.
- [x] Primera interfaz de biblioteca local.
- [x] Persistencia de archivos seleccionados mediante IndexedDB.
- [ ] Pruebas automatizadas backend/frontend.
- [ ] Integración real Oracle y MongoDB (se realizará con el usuario).
- [ ] Autenticación, playlists, perfiles, membresías y resto de módulos.

## Importante sobre música local
El usuario selecciona archivos desde el dispositivo. El navegador conserva sus blobs en IndexedDB para sesiones posteriores del mismo perfil/origen del navegador. Borrar los datos del sitio puede eliminar la biblioteca. El navegador puede pedir permiso/espacio y no permite leer arbitrariamente carpetas sin selección del usuario.

## Datos temporales
El endpoint de catálogo devuelve tres registros demostrativos sin archivo de audio asociado. No representan datos persistidos en Oracle o MongoDB. La biblioteca de audio local es independiente y ya admite selección y persistencia local de archivos.
