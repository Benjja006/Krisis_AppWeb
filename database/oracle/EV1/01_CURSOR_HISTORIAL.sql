-- KRISIS EV1 - Cursor explicito sin parametros: historial de reproducciones.
SET SERVEROUTPUT ON
SET FEEDBACK ON

DECLARE
    CURSOR c_historial IS
        SELECT c.titulo AS cancion,
               a.nombre_artistico AS artista,
               p.nombre AS pais,
               s.segundos_reproducidos,
               s.fecha_hora
          FROM stream_log s
          JOIN cancion c ON c.id_cancion = s.id_cancion
          JOIN cancion_artista ca ON ca.cancion_id_cancion = c.id_cancion
          JOIN artista a ON a.id_artista = ca.artista_id_artista
          JOIN pais p ON p.id_pais = s.id_pais
         WHERE s.id_usuario = 1
         ORDER BY s.fecha_hora DESC;
    v_cantidad PLS_INTEGER := 0;
BEGIN
    FOR registro IN c_historial LOOP
        v_cantidad := v_cantidad + 1;
        DBMS_OUTPUT.PUT_LINE('CANCION: ' || registro.cancion);
        DBMS_OUTPUT.PUT_LINE('ARTISTA: ' || registro.artista);
        DBMS_OUTPUT.PUT_LINE('PAIS: ' || registro.pais);
        DBMS_OUTPUT.PUT_LINE('SEGUNDOS REPRODUCIDOS: ' || registro.segundos_reproducidos);
        DBMS_OUTPUT.PUT_LINE('FECHA: ' || TO_CHAR(registro.fecha_hora, 'YYYY-MM-DD HH24:MI:SS'));
        DBMS_OUTPUT.PUT_LINE('-----------------------------------------------');
    END LOOP;

    IF v_cantidad = 0 THEN
        DBMS_OUTPUT.PUT_LINE('El usuario no tiene reproducciones registradas.');
    ELSE
        DBMS_OUTPUT.PUT_LINE('Total de reproducciones: ' || v_cantidad);
    END IF;
EXCEPTION
    WHEN OTHERS THEN
        DBMS_OUTPUT.PUT_LINE('Error en cursor de historial: ' || SQLERRM);
        RAISE;
END;
/
