-- KRISIS EV1 - RECORD y excepciones predefinidas / definidas por usuario.
SET SERVEROUTPUT ON
SET FEEDBACK ON

DECLARE
    TYPE r_datos_usuario IS RECORD (
        nombre_usuario usuario.nombre_usuario%TYPE,
        email          usuario.email%TYPE,
        nombre_pais    pais.nombre%TYPE,
        es_premium     usuario.es_premium%TYPE
    );
    v_usuario r_datos_usuario;
    e_usuario_no_premium EXCEPTION;
    c_id_usuario CONSTANT NUMBER := 2; -- mrossi: usuario Free de demostracion.
BEGIN
    SELECT u.nombre_usuario, u.email, p.nombre, u.es_premium
      INTO v_usuario
      FROM usuario u
      JOIN pais p ON p.id_pais = u.pais_id_pais
     WHERE u.id_usuario = c_id_usuario;

    DBMS_OUTPUT.PUT_LINE('PERFIL: ' || v_usuario.nombre_usuario);
    DBMS_OUTPUT.PUT_LINE('EMAIL: ' || v_usuario.email);
    DBMS_OUTPUT.PUT_LINE('PAIS: ' || v_usuario.nombre_pais);

    IF v_usuario.es_premium = '1' THEN
        DBMS_OUTPUT.PUT_LINE('PLAN: PREMIUM');
    ELSE
        RAISE e_usuario_no_premium;
    END IF;
EXCEPTION
    WHEN NO_DATA_FOUND THEN
        DBMS_OUTPUT.PUT_LINE('No existe el usuario solicitado.');
    WHEN TOO_MANY_ROWS THEN
        DBMS_OUTPUT.PUT_LINE('Error: la consulta devolvio mas de un usuario.');
    WHEN e_usuario_no_premium THEN
        DBMS_OUTPUT.PUT_LINE('PLAN: FREE. Puede escuchar toda la musica y obtener beneficios/recompensas.');
    WHEN OTHERS THEN
        DBMS_OUTPUT.PUT_LINE('Error inesperado: ' || SQLERRM);
        RAISE;
END;
/
