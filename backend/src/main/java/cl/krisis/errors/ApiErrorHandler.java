package cl.krisis.errors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
public class ApiErrorHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String,Object>> handleStatus(ResponseStatusException ex) {
        HttpStatus status=HttpStatus.valueOf(ex.getStatusCode().value());
        return ResponseEntity.status(status).body(body(status.value(), ex.getReason()==null?status.getReasonPhrase():ex.getReason()));
    }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String,Object>> handleValidation(MethodArgumentNotValidException ex) {
        String message=ex.getBindingResult().getFieldErrors().stream().map(this::formatField).collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(body(400,message.isBlank()?"Solicitud inválida":message));
    }
    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class})
    public ResponseEntity<Map<String,Object>> handleMalformedRequest(Exception ex) {
        return ResponseEntity.badRequest().body(body(400, "El formato o los parámetros de la solicitud no son válidos."));
    }
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String,Object>> handleUnexpected(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(body(500,"Ocurrió un error interno. Revisa los registros del backend."));
    }
    private String formatField(FieldError error) { return error.getField()+": "+error.getDefaultMessage(); }
    private Map<String,Object> body(int status,String message) {
        Map<String,Object> map=new LinkedHashMap<>(); map.put("timestamp",Instant.now()); map.put("status",status); map.put("message",message); return map;
    }
}
