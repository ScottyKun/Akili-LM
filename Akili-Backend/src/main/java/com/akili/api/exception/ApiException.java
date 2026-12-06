package com.akili.api.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/**
 * Erreur métier volontaire, renvoyée au client sous forme de ProblemDetail (RFC 9457) :
 * <pre>{@code
 * { "status": 404, "title": "Not Found", "detail": "Séance introuvable", "code": "not_found" }
 * }</pre>
 * {@code code} est stable et destiné au frontend (switch / traduction) ;
 * {@code detail} est un message lisible, en français.
 */
@Getter
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public static ApiException notFound(String message) {
        return new ApiException(HttpStatus.NOT_FOUND, "not_found", message);
    }

    public static ApiException badRequest(String code, String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, code, message);
    }

    public static ApiException conflict(String code, String message) {
        return new ApiException(HttpStatus.CONFLICT, code, message);
    }

    public static ApiException forbidden(String message) {
        return new ApiException(HttpStatus.FORBIDDEN, "forbidden", message);
    }

    public static ApiException unauthorized(String message) {
        return new ApiException(HttpStatus.UNAUTHORIZED, "unauthorized", message);
    }
}
