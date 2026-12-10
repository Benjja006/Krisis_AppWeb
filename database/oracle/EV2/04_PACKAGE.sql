-- KRISIS EV2 - Package con interfaz publica y funcion auxiliar privada.
CREATE OR REPLACE PACKAGE pkg_gestion_usuarios AS
    PROCEDURE actualizar_plan(p_id_usuario IN NUMBER, p_es_premium IN CHAR);
    PROCEDURE mostrar_reporte_planes;
    FUNCTION consultar_mayoria_edad(p_id_usuario IN NUMBER) RETURN VARCHAR2;
    FUNCTION consultar_actividad RETURN NUMBER;
END pkg_gestion_usuarios;
/

CREATE OR REPLACE PACKAGE BODY pkg_gestion_usuarios AS
    -- Funcion privada: no esta expuesta en la especificacion del package.
    FUNCTION obtener_etiqueta_plan(p_es_premium IN CHAR) RETURN VARCHAR2 IS
    BEGIN
        IF TRIM(p_es_premium) = '1' THEN
            RETURN 'Premium';
        ELSIF TRIM(p_es_premium) = '0' THEN
            RETURN 'Free';
        ELSE
            RETURN 'Desconocido';
        END IF;
    END obtener_etiqueta_plan;

    PROCEDURE actualizar_plan(p_id_usuario IN NUMBER, p_es_premium IN CHAR) IS
    BEGIN
        pr_actualizar_plan_usuario(p_id_usuario, p_es_premium);
        DBMS_OUTPUT.PUT_LINE('El usuario ' || p_id_usuario || ' tiene plan ' || obtener_etiqueta_plan(p_es_premium) || '.');
    END actualizar_plan;

    PROCEDURE mostrar_reporte_planes IS
    BEGIN
        sp_reporte_usuarios_premium;
    END mostrar_reporte_planes;

    FUNCTION consultar_mayoria_edad(p_id_usuario IN NUMBER) RETURN VARCHAR2 IS
    BEGIN
        RETURN fn_es_usuario_adulto(p_id_usuario);
    END consultar_mayoria_edad;

    FUNCTION consultar_actividad RETURN NUMBER IS
    BEGIN
        RETURN fn_porcentaje_usuarios_activos;
    END consultar_actividad;
END pkg_gestion_usuarios;
/
