-- KRISIS EV1 - VARRAY con limite de cinco elementos.
SET SERVEROUTPUT ON
SET FEEDBACK ON

DECLARE
    TYPE t_vr_generos IS VARRAY(5) OF VARCHAR2(30);
    v_generos t_vr_generos := t_vr_generos(
        'Rock', 'Pop', 'Reggaeton', 'Trap', 'Electronica'
    );
BEGIN
    DBMS_OUTPUT.PUT_LINE('GENEROS MUSICALES DISPONIBLES');
    FOR i IN 1 .. v_generos.COUNT LOOP
        DBMS_OUTPUT.PUT_LINE(i || '. ' || v_generos(i));
    END LOOP;
    DBMS_OUTPUT.PUT_LINE('Total de generos mostrados: ' || v_generos.COUNT);
EXCEPTION
    WHEN SUBSCRIPT_OUTSIDE_LIMIT THEN
        DBMS_OUTPUT.PUT_LINE('Se intento acceder a una posicion fuera del limite del VARRAY.');
        RAISE;
    WHEN OTHERS THEN
        DBMS_OUTPUT.PUT_LINE('Error en VARRAY: ' || SQLERRM);
        RAISE;
END;
/
