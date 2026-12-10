-- KRISIS EV2 - Trigger de fila: normaliza nombre de usuario y email.
CREATE OR REPLACE TRIGGER trg_limpiar_datos_usuario
BEFORE INSERT OR UPDATE OF nombre_usuario, email ON usuario
FOR EACH ROW
BEGIN
    :NEW.nombre_usuario := LOWER(TRIM(:NEW.nombre_usuario));
    :NEW.email := LOWER(REPLACE(TRIM(:NEW.email), ' ', ''));
END trg_limpiar_datos_usuario;
/

-- KRISIS EV2 - Trigger de sentencia: protege historial frente a DELETE.
CREATE OR REPLACE TRIGGER trg_proteger_historial_stream
BEFORE DELETE ON stream_log
BEGIN
    RAISE_APPLICATION_ERROR(
        -20016,
        'Operacion no permitida: no se pueden eliminar registros del historial de reproducciones.'
    );
END trg_proteger_historial_stream;
/
