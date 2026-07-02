package com.elsoldorado.app.exception;

import com.fasterxml.jackson.databind.exc.InvalidFormatException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, Object>> handleIllegalArgument(IllegalArgumentException ex) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), "Revisa el valor enviado y vuelve a intentar.");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(ResponseStatusException ex) {
        return build(HttpStatus.valueOf(ex.getStatusCode().value()), ex.getReason(), sugerenciaPorEstado(HttpStatus.valueOf(ex.getStatusCode().value())));
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<Map<String, Object>> handleRuntime(RuntimeException ex) {
        HttpStatus status = ex.getMessage() != null && ex.getMessage().toLowerCase().contains("no encontrado")
                ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST;
        return build(status, ex.getMessage(), sugerenciaPorEstado(status));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, Object>> handleNotReadable(HttpMessageNotReadableException ex) {
        String message = "El cuerpo JSON está mal formado o tiene un tipo de dato inválido.";
        String solution = "Verifica comas, llaves, comillas y formatos. Fechas: yyyy-MM-dd. Horas: HH:mm:ss o HH:mm. Estados: usa los valores definidos en el enum.";
        if (ex.getCause() instanceof InvalidFormatException invalidFormatException) {
            message = "Valor inválido para el campo JSON: " + invalidFormatException.getPathReference();
        }
        return build(HttpStatus.BAD_REQUEST, message, solution);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, Object>> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST,
                "Parámetro inválido: " + ex.getName(),
                "Verifica que el valor tenga el formato correcto. Ejemplo para fecha: 2026-07-05; para fechaHora: 2026-07-05T20:00:00.");
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<Map<String, Object>> handleMissingParam(MissingServletRequestParameterException ex) {
        return build(HttpStatus.BAD_REQUEST,
                "Falta el parámetro obligatorio: " + ex.getParameterName(),
                "Agrega el parámetro requerido en la URL antes de enviar la solicitud.");
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<Map<String, Object>> handleMethodNotSupported(HttpRequestMethodNotSupportedException ex) {
        return build(HttpStatus.METHOD_NOT_ALLOWED,
                "Método HTTP no permitido para este endpoint: " + ex.getMethod(),
                "Revisa si debes usar GET, POST, PUT, PATCH o DELETE según la operación.");
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handleGeneric(Exception ex) {
        return build(HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor: " + ex.getMessage(),
                "Revisa la consola de Spring Boot. Si el problema persiste, valida base de datos, migraciones y logs.");
    }

    private ResponseEntity<Map<String, Object>> build(HttpStatus status, String message, String solution) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now());
        body.put("status", status.value());
        body.put("error", status.getReasonPhrase());
        body.put("message", message == null || message.isBlank() ? status.getReasonPhrase() : message);
        body.put("solution", solution);
        return ResponseEntity.status(status).body(body);
    }

    private String sugerenciaPorEstado(HttpStatus status) {
        return switch (status) {
            case NOT_FOUND -> "Verifica que el id exista en la base de datos antes de consultar, actualizar o eliminar.";
            case FORBIDDEN -> "Usa un usuario con el rol autorizado o intenta acceder únicamente a tus propios recursos.";
            case UNAUTHORIZED -> "Inicia sesión en /auth/login y envía Authorization: Bearer <token>.";
            case BAD_REQUEST -> "Revisa el JSON enviado y los campos obligatorios.";
            default -> "Revisa la solicitud y vuelve a intentar.";
        };
    }
}
