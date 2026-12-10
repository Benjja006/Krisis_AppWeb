-- KRISIS EV2 - Funcion con parametros: determina mayoria de edad.
CREATE OR REPLACE FUNCTION fn_es_usuario_adulto (
    p_id_usuario IN NUMBER
) RETURN VARCHAR2 IS
    v_fecha_nac DATE;
    v_edad NUMBER;
BEGIN
    SELECT fecha_nacimiento
      INTO v_fecha_nac
      FROM usuario
     WHERE id_usuario = p_id_usuario;

    IF v_fecha_nac IS NULL THEN
        RETURN 'N';
    END IF;

    v_edad := TRUNC(MONTHS_BETWEEN(TRUNC(SYSDATE), TRUNC(v_fecha_nac)) / 12);
    RETURN CASE WHEN v_edad >= 18 THEN 'S' ELSE 'N' END;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        RETURN 'N';
END fn_es_usuario_adulto;
/

-- KRISIS EV2 - Funcion sin parametros: porcentaje de usuarios activos en 30 dias.
CREATE OR REPLACE FUNCTION fn_porcentaje_usuarios_activos
RETURN NUMBER IS
    v_total_usuarios NUMBER := 0;
    v_activos_30d NUMBER := 0;
BEGIN
    SELECT COUNT(*) INTO v_total_usuarios FROM usuario;
    IF v_total_usuarios = 0 THEN
        RAISE_APPLICATION_ERROR(-20011, 'No existen usuarios registrados.');
    END IF;

    SELECT COUNT(DISTINCT id_usuario)
      INTO v_activos_30d
      FROM stream_log
     WHERE fecha_hora >= SYSTIMESTAMP - INTERVAL '30' DAY;

    RETURN ROUND((v_activos_30d / v_total_usuarios) * 100, 2);
EXCEPTION
    WHEN OTHERS THEN
        IF SQLCODE = -20011 THEN
            RAISE;
        END IF;
        RAISE_APPLICATION_ERROR(-20012, 'Error en fn_porcentaje_usuarios_activos: ' || SQLERRM);
END fn_porcentaje_usuarios_activos;
/

-- Consulta correcta de la funcion sin parametros:
SELECT fn_porcentaje_usuarios_activos() AS porcentaje_usuarios_activos
FROM dual;
