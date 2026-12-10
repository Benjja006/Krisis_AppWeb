-- KRISIS EV2 - Prueba de integracion transaccional.
-- Ejecutar como KRISIS_ADMIN despues de crear procedures, functions, triggers y package.
-- Al final hace ROLLBACK para no dejar usuarios/datos de prueba adicionales.
SET SERVEROUTPUT ON
SET FEEDBACK ON

SAVEPOINT krisis_antes_pruebas;

DECLARE
    v_id_usuario NUMBER;
    v_nombre usuario.nombre_usuario%TYPE;
    v_email usuario.email%TYPE;
    v_plan usuario.es_premium%TYPE;
    v_mayoria VARCHAR2(1);
    v_actividad NUMBER;
    v_error NUMBER;
BEGIN
    DBMS_OUTPUT.PUT_LINE('=== PRUEBAS DE INTEGRACION KRISIS ===');

    SELECT NVL(MAX(id_usuario), 0) + 1 INTO v_id_usuario FROM usuario;
    INSERT INTO usuario (
        id_usuario, nombre_usuario, email, password, fecha_nacimiento,
        fecha_registro, pais_id_pais, es_premium, cosmetico_id
    ) VALUES (
        v_id_usuario, '  Prueba KRISIS  ',
        '  PRUEBA.KRISIS.' || v_id_usuario || '@EXAMPLE.COM ',
        'demo_hash_not_for_auth', DATE '2000-05-15', SYSTIMESTAMP,
        1, '0', NULL
    );

    SELECT nombre_usuario, email INTO v_nombre, v_email
      FROM usuario WHERE id_usuario = v_id_usuario;
    IF v_nombre = 'prueba krisis'
       AND v_email = 'prueba.krisis.' || v_id_usuario || '@example.com' THEN
        DBMS_OUTPUT.PUT_LINE('[OK] Trigger de fila normaliza nombre y email.');
    ELSE
        RAISE_APPLICATION_ERROR(-20101, 'Fallo en trigger de normalizacion.');
    END IF;

    pr_actualizar_plan_usuario(v_id_usuario, '1');
    SELECT es_premium INTO v_plan FROM usuario WHERE id_usuario = v_id_usuario;
    IF v_plan <> '1' THEN
        RAISE_APPLICATION_ERROR(-20102, 'Fallo en procedimiento con parametros.');
    END IF;
    DBMS_OUTPUT.PUT_LINE('[OK] Procedimiento con parametros.');

    BEGIN
        pr_actualizar_plan_usuario(v_id_usuario, 'X');
        RAISE_APPLICATION_ERROR(-20103, 'Se acepto un plan invalido.');
    EXCEPTION
        WHEN OTHERS THEN
            v_error := SQLCODE;
            IF v_error = -20003 THEN
                DBMS_OUTPUT.PUT_LINE('[OK] Excepcion de usuario para plan invalido.');
            ELSE
                RAISE;
            END IF;
    END;

    v_mayoria := fn_es_usuario_adulto(v_id_usuario);
    IF v_mayoria <> 'S' THEN
        RAISE_APPLICATION_ERROR(-20104, 'Fallo en funcion con parametros.');
    END IF;
    DBMS_OUTPUT.PUT_LINE('[OK] Funcion con parametros.');

    v_actividad := fn_porcentaje_usuarios_activos;
    DBMS_OUTPUT.PUT_LINE('[OK] Funcion sin parametros: ' || v_actividad || '%.');

    pkg_gestion_usuarios.actualizar_plan(v_id_usuario, '0');
    SELECT es_premium INTO v_plan FROM usuario WHERE id_usuario = v_id_usuario;
    IF v_plan <> '0' THEN
        RAISE_APPLICATION_ERROR(-20105, 'Fallo en package.');
    END IF;
    DBMS_OUTPUT.PUT_LINE('[OK] Package: procedimiento publico y funcion privada auxiliar.');

    pkg_gestion_usuarios.mostrar_reporte_planes;
    DBMS_OUTPUT.PUT_LINE('[OK] Package: reporte y funciones publicas.');

    sp_reporte_usuarios_premium;
    DBMS_OUTPUT.PUT_LINE('[OK] Procedimiento sin parametros.');

    BEGIN
        DELETE FROM stream_log WHERE id_log = -999999;
        RAISE_APPLICATION_ERROR(-20106, 'El trigger permitio DELETE de sentencia.');
    EXCEPTION
        WHEN OTHERS THEN
            v_error := SQLCODE;
            IF v_error = -20016 THEN
                DBMS_OUTPUT.PUT_LINE('[OK] Trigger de sentencia bloquea DELETE.');
            ELSE
                RAISE;
            END IF;
    END;

    DBMS_OUTPUT.PUT_LINE('=== TODAS LAS PRUEBAS FINALIZARON ===');
EXCEPTION
    WHEN OTHERS THEN
        DBMS_OUTPUT.PUT_LINE('FALLO DE INTEGRACION: ' || SQLERRM);
        RAISE;
END;
/

ROLLBACK TO krisis_antes_pruebas;
PROMPT Prueba finalizada. Los datos temporales de prueba fueron revertidos.
