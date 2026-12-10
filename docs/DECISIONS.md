# Decisiones técnicas KRISIS

1. Java 21 + Spring Boot 3.5.7 + Maven Wrapper para backend.
2. React 18 + Vite 6 para frontend.
3. IndexedDB conserva los archivos de audio seleccionados por el usuario; el servidor no recibe audio.
4. La API se organiza con controladores, servicio de aplicación y puertos de persistencia.
5. El perfil `demo` usa `DemoKrisisAdapter` en memoria; los datos demo se pierden al reiniciar Spring Boot.
6. El perfil `oracle` usa `OracleKrisisAdapter`; nuevas contraseñas se almacenan con BCrypt y se guardan hashes SHA-256 de tokens de sesión en `SESION_USUARIO`.
7. El catálogo se lee temporalmente desde Oracle durante esta etapa; se moverá detrás del mismo `CatalogRepositoryPort` a MongoDB más adelante.
8. Los planes y cosméticos no realizan cobros reales. El checkout Premium registra transacciones `DEMO_APPROVED` sin capturar datos bancarios ni procesar cargos.
9. Toda la música es gratuita. Free y Premium acceden a cosméticos y beneficios; Premium solo debe mejorar oportunidades de recompensa. La probabilidad exacta está pendiente de decisión funcional.
10. Los archivos de audio y su historial privado permanecen en IndexedDB; nunca se envían al backend ni se guardan en Oracle/MongoDB.
11. Las 20 tablas académicas y los objetos PL/SQL existentes se conservan. La app requiere una extensión aditiva de soporte (`FAVORITO_USUARIO`, `SESION_USUARIO` y dos columnas) documentada en `database/oracle/04_KRISIS_API_SUPPORT.sql`.
12. Los materiales académicos anteriores permanecen en `legacy-reference/` y no se modifican.
