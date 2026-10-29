package com.platform.common.api;

public class DomainException extends RuntimeException {

    private final String code;
    private final int status;

    public DomainException(String code, String message, int status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public int getStatus() {
        return status;
    }

    public static DomainException notFound(String message) {
        return new DomainException("NOT_FOUND", message, 404);
    }

    public static DomainException conflict(String message) {
        return new DomainException("CONFLICT", message, 409);
    }

    public static DomainException forbidden(String message) {
        return new DomainException("FORBIDDEN", message, 403);
    }

    public static DomainException badRequest(String message) {
        return new DomainException("BAD_REQUEST", message, 400);
    }

    public static DomainException unauthorized(String message) {
        return new DomainException("UNAUTHORIZED", message, 401);
    }

    public static DomainException unprocessable(String code, String message) {
        return new DomainException(code, message, 422);
    }

    public static DomainException serviceUnavailable(String code, String message) {
        return new DomainException(code, message, 503);
    }
}
