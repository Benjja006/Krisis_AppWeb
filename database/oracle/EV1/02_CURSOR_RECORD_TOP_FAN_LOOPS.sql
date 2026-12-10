-- KRISIS EV1 - Cursor explicito parametrizado + RECORD + loops anidados.
-- Recorre artistas (loop externo) y, para cada uno, ejecuta un cursor parametrizado
-- que obtiene el top fan para un pais (loop interno).
SET SERVEROUTPUT ON
SET FEEDBACK ON

DECLARE
    TYPE r_top_fan IS RECORD (
        username       usuario.nombre_usuario%TYPE,
        correo         usuario.email%TYPE,
        nombre_pais    pais.nombre%TYPE,
        total_segundos NUMBER
    );
    v_fan r_top_fan;
    v_id_pais CONSTANT NUMBER := 2; -- Argentina, presente en los datos de prueba.
    v_encontrado BOOLEAN;

    CURSOR c_artistas IS
        SELECT id_artista, nombre_artistico
          FROM artista
         ORDER BY id_artista;

    CURSOR c_top_fan(p_id_artista NUMBER, p_id_pais NUMBER) IS
        SELECT u.nombre_usuario,
               u.email,
               p.nombre AS pais,
               SUM(s.segundos_reproducidos) AS total_segundos
          FROM stream_log s
          JOIN usuario u ON u.id_usuario = s.id_usuario
          JOIN pais p ON p.id_pais = s.id_pais
          JOIN cancion_artista ca
            ON ca.cancion_id_cancion = s.id_cancion
           AND ca.artista_id_artista = p_id_artista
         WHERE s.id_pais = p_id_pais
         GROUP BY u.nombre_usuario, u.email, p.nombre
         ORDER BY SUM(s.segundos_reproducidos) DESC, u.nombre_usuario;

    e_sin_reproducciones EXCEPTION;
BEGIN
    DBMS_OUTPUT.PUT_LINE('TOP FAN POR ARTISTA - PAIS: ' || v_id_pais);

    -- LOOP EXTERNO: recorre cada artista.
    FOR artista_reg IN c_artistas LOOP
        v_encontrado := FALSE;
        DBMS_OUTPUT.PUT_LINE('ARTISTA: ' || artista_reg.nombre_artistico);

        -- LOOP INTERNO: cursor explicito con parametros del artista y pais.
        FOR fan_reg IN c_top_fan(artista_reg.id_artista, v_id_pais) LOOP
            v_fan.username := fan_reg.nombre_usuario;
            v_fan.correo := fan_reg.email;
            v_fan.nombre_pais := fan_reg.pais;
            v_fan.total_segundos := fan_reg.total_segundos;

            DBMS_OUTPUT.PUT_LINE('  TOP FAN: ' || v_fan.username);
            DBMS_OUTPUT.PUT_LINE('  EMAIL: ' || v_fan.correo);
            DBMS_OUTPUT.PUT_LINE('  PAIS: ' || v_fan.nombre_pais);
            DBMS_OUTPUT.PUT_LINE('  SEGUNDOS: ' || v_fan.total_segundos);
            DBMS_OUTPUT.PUT_LINE('  BENEFICIO POSIBLE: recompensa de fan destacado');
            v_encontrado := TRUE;
            EXIT; -- Solo se muestra el primer registro: el mayor total.
        END LOOP;

        IF NOT v_encontrado THEN
            DBMS_OUTPUT.PUT_LINE('  Sin reproducciones para este artista en el pais consultado.');
        END IF;
        DBMS_OUTPUT.PUT_LINE('-----------------------------------------------');
    END LOOP;
EXCEPTION
    WHEN e_sin_reproducciones THEN
        DBMS_OUTPUT.PUT_LINE('No existen reproducciones para la consulta.');
    WHEN OTHERS THEN
        DBMS_OUTPUT.PUT_LINE('Error al consultar top fan: ' || SQLERRM);
        RAISE;
END;
/
