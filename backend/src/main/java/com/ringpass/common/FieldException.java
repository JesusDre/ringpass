package com.ringpass.common;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** Error de negocio ligado a un campo del formulario (se muestra junto a ese campo). */
@Getter
public class FieldException extends ApiException {
    private final String field;

    public FieldException(String field, String message) {
        super(HttpStatus.BAD_REQUEST, message);
        this.field = field;
    }
}
