# KRISIS - Scripts PL/SQL corregidos EV1 / EV2

## Antes de ejecutar
- Conectarse como `KRISIS_ADMIN` a `FREEPDB1`.
- Ejecutar solo sobre el esquema KRISIS, no sobre `USUARIO_DESARROLLADOR`.
- Los scripts aquí son copias corregidas. Los archivos originales de `legacy-reference` deben conservarse intactos.
- El esquema Oracle y los datos base deben estar instalados previamente (20 tablas y seed).

## Orden de ejecución
1. EV1 `01_CURSOR_HISTORIAL.sql` (bloque demostrativo).
2. EV1 `02_CURSOR_RECORD_TOP_FAN_LOOPS.sql` (cursor parametrizado + loops anidados + RECORD).
3. EV1 `03_RECORD_PERFIL_USUARIO.sql`.
4. EV1 `04_VARRAY_GENEROS.sql`.
5. EV2 `01_PROCEDIMIENTOS.sql` (crea dos procedimientos).
6. EV2 `02_FUNCIONES.sql` (crea dos funciones y consulta la función sin parámetros).
7. EV2 `03_TRIGGERS.sql` (crea trigger de fila y trigger de sentencia).
8. EV2 `04_PACKAGE.sql` (crea package; depende de procedimientos y funciones anteriores).
9. EV2 `06_VERIFICAR_OBJETOS.sql`.
10. EV2 `05_PRUEBA_INTEGRACION.sql`.

## Cambios/correcciones principales
- VARRAY: recorre de 1 a COUNT; ya no intenta acceder a los índices 7 y 6.
- Cursor con RECORD: mantiene el cursor parametrizado y agrega dos loops anidados explícitos para satisfacer IE1.2.1.
- Cursor top fan: relaciona la reproducción con el artista mediante `CANCION_ARTISTA`, no por el artista del álbum.
- Función sin parámetros: elimina el SELECT incompleto del archivo original y usa `SELECT ... FROM DUAL`.
- Procedimiento sin parámetros: elimina una consulta suelta y el slash que podía repetirla al ejecutar en SQL*Plus.
- Prueba de integración: agrega SAVEPOINT y ROLLBACK para no dejar registros de prueba adicionales.
- Se conservan los nombres de los objetos principales para facilitar la reutilización desde Package, otros bloques PL/SQL y la aplicación.

## Reglas KRISIS reflejadas
- Toda la música y el catálogo son gratis.
- Free y Premium pueden obtener cosméticos y beneficios.
- Premium mejora las oportunidades de recompensa; no se fija un multiplicador hasta que se defina uno explícitamente.
- El audio local no se almacena en Oracle; solo metadatos e historial.

## Validación
La validación real debe ejecutarse en Oracle 26ai Free. Después de crear los objetos, `06_VERIFICAR_OBJETOS.sql` muestra objetos y errores de compilación. No declarar la etapa aprobada hasta revisar esa salida y ejecutar los bloques EV1 y la prueba de integración.
