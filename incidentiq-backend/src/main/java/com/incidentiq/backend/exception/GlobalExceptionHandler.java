package com.incidentiq.backend.exception;

import java.util.HashMap;
import java.util.Map;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;


@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, Object>> handleValidationErrors(
            MethodArgumentNotValidException ex) {

        Map<String, String> errors = new HashMap<>();

        ex.getBindingResult().getFieldErrors().forEach(error ->
                errors.put(error.getField(), error.getDefaultMessage())
        );

        Map<String, Object> response = new HashMap<>();
        response.put("status", 400);
        response.put("message", "Validation failed");
        response.put("errors", errors);

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(IncidentNotFoundException.class)
public ResponseEntity<Map<String, Object>> handleIncidentNotFound(
        IncidentNotFoundException ex) {

    Map<String, Object> response = new HashMap<>();
    response.put("status", 404);
    response.put("message", ex.getMessage());

    return ResponseEntity.status(404).body(response);
}

@ExceptionHandler(Exception.class)
public ResponseEntity<Map<String, Object>> handleGeneralException(Exception ex) {

    Map<String, Object> response = new HashMap<>();

    response.put("status", 500);
    response.put("message", "Internal Server Error");

    return ResponseEntity.status(500).body(response);
}

}