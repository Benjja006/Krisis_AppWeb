-- KRISIS EV2 - Procedimiento con parametros.
CREATE OR REPLACE PROCEDURE pr_actualizar_plan_usuario (
    p_id_usuario IN NUMBER,
    p_es_premium IN CHAR
) IS
    e_usuario_no_encontrado EXCEPTION;
    e_valor_invalido EXCEPTION;
    v_estado CHAR(1);
BEGIN
    v_estado := TRIM(p_es_premium);

    IF v_estado IS NULL OR v_estado NOT IN ('1', '0') THEN
        RAISE e_valor_invalido;
    END IF;

    UPDATE usuario
       SET es_premium = v_estado
     WHERE id_usuario = p_id_usuario;

    IF SQL%ROWCOUNT = 0 THEN
        RAISE e_usuario_no_encontrado;
    END IF;

    DBMS_OUTPUT.PUT_LINE('Plan de usuario ' || p_id_usuario || ' actualizado.');
EXCEPTION
    WHEN e_valor_invalido THEN
        RAISE_APPLICATION_ERROR(-20003, 'p_es_premium debe ser 1 (Premium) o 0 (Free).');
    WHEN e_usuario_no_encontrado THEN
        RAISE_APPLICATION_ERROR(-20004, 'No existe el usuario ' || p_id_usuario || '.');
    WHEN OTHERS THEN
        RAISE_APPLICATION_ERROR(-20005, 'Error en pr_actualizar_plan_usuario: ' || SQLERRM);
END pr_actualizar_plan_usuario;
/

-- KRISIS EV2 - Procedimiento sin parametros.
CREATE OR REPLACE PROCEDURE sp_reporte_usuarios_premium
IS
    v_total_usuarios NUMBER := 0;
    v_usuarios_premium NUMBER := 0;
    v_usuarios_gratis NUMBER := 0;
    v_porcentaje_premium NUMBER := 0;
    v_porcentaje_gratis NUMBER := 0;
BEGIN
    SELECT COUNT(*),
           NVL(SUM(CASE WHEN es_premium = '1' THEN 1 ELSE 0 END), 0),
           NVL(SUM(CASE WHEN es_premium = '0' THEN 1 ELSE 0 END), 0)
      INTO v_total_usuarios, v_usuarios_premium, v_usuarios_gratis
      FROM usuario;

    IF v_total_usuarios > 0 THEN
        v_porcentaje_premium := ROUND(v_usuarios_premium * 100 / v_total_usuarios, 2);
        v_porcentaje_gratis := ROUND(v_usuarios_gratis * 100 / v_total_usuarios, 2);
    END IF;

    DBMS_OUTPUT.PUT_LINE('=== REPORTE DE MEMBRESIAS KRISIS ===');
    DBMS_OUTPUT.PUT_LINE('Total: ' || v_total_usuarios);
    DBMS_OUTPUT.PUT_LINE('Premium: ' || v_usuarios_premium || ' (' || v_porcentaje_premium || '%)');
    DBMS_OUTPUT.PUT_LINE('Free: ' || v_usuarios_gratis || ' (' || v_porcentaje_gratis || '%)');
    DBMS_OUTPUT.PUT_LINE('Ambos planes acceden a toda la musica y pueden obtener recompensas.');
EXCEPTION
    WHEN OTHERS THEN
        RAISE_APPLICATION_ERROR(-20001, 'Error al generar reporte de membresias: ' || SQLERRM);
END sp_reporte_usuarios_premium;
/
