package com.ringpass.common;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * Cuerpo de error común de la API.
 *
 * @param fields errores por campo (solo en validaciones); vacío en los demás casos
 */
public record ErrorResponse(int status, String error, String message, Map<String, String> fields,
                            LocalDateTime timestamp) {

    public static ErrorResponse of(int status, String error, String message) {
        return new ErrorResponse(status, error, message, Map.of(), LocalDateTime.now());
    }

    public static ErrorResponse of(int status, String error, String message, Map<String, String> fields) {
        return new ErrorResponse(status, error, message, fields, LocalDateTime.now());
    }
}
