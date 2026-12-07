SELECT
    object_name AS nombre,
    object_type AS tipo,
    status AS estado
FROM user_objects
WHERE object_name IN (
    'PR_ACTUALIZAR_PLAN_USUARIO',
    'SP_REPORTE_USUARIOS_PREMIUM',
    'FN_ES_USUARIO_ADULTO',
    'FN_PORCENTAJE_USUARIOS_ACTIVOS',
    'PKG_GESTION_USUARIOS',
    'TRG_LIMPIAR_DATOS_USUARIO',
    'TRG_PROTEGER_HISTORIAL_STREAM'
)
ORDER BY object_type, object_name;


--BUSCAR USUARIO SEGUN SU PLAN 
SELECT id_usuario, es_premium
FROM usuario
ORDER BY id_usuario
FETCH FIRST 10 ROWS ONLY;

-- PROC_ACTUALIZAR_PLAN_USUARIO valido
SET SERVEROUTPUT ON;

BEGIN
    pr_actualizar_plan_usuario(7, '1');
END;
/

-- pr_actualizar_plan_usuario invalido
BEGIN
    pr_actualizar_plan_usuario(1, 'X');
END;
/
SELECT id_usuario, es_premium
FROM usuario
WHERE id_usuario = 1;

--PROC_USUARIOS_PREMIUM_NORMAL
BEGIN
    sp_reporte_usuarios_premium;
END;
/

--FN_USUARIO_ADULTO
SELECT
    id_usuario,
    fecha_nacimiento,
    fn_es_usuario_adulto(id_usuario) AS es_adulto
FROM usuario
ORDER BY id_usuario;

SELECT id_usuario, fecha_nacimiento
FROM usuario
ORDER BY fecha_nacimiento;

SELECT fn_es_usuario_adulto(-999999) AS resultado
FROM dual;

--FN_CALCULAR_USUARIOS_ACTIVOS
SELECT fn_porcentaje_usuarios_activos() AS porcentaje_activos
FROM dual;


SELECT
    (SELECT COUNT(*) FROM usuario) AS total_usuarios,
    (
        SELECT COUNT(DISTINCT id_usuario)
        FROM stream_log
        WHERE fecha_hora >= SYSDATE - 30
    ) AS usuarios_activos
FROM dual;

--TRG_LIMPIAR_DATOS_USUARIO
SELECT id_usuario, nombre_usuario, email
FROM usuario
;

UPDATE usuario SET nombre_usuario = '  PRUEBA KRISIS  ', email = ' PRUEBA_TEMP_KRISIS@EXAMPLE.COM '
WHERE id_usuario = 2;

SELECT id_usuario, nombre_usuario, email
FROM usuario
WHERE id_usuario = 2;

--TRG_PROTEGER_LOG_REPRODUCCIONES
SELECT * 
FROM stream_log;

BEGIN
    DELETE FROM stream_log
    WHERE ROWNUM = 1;
    COMMIT;
END;
/

--PACKAGE

BEGIN
    PKG_GESTION_USUARIOS.mostrar_reporte_planes;
END;
/

--ACTUALIZAR UN PLAN
BEGIN
    PKG_GESTION_USUARIOS.actualizar_plan(1, '0');
END;
/
