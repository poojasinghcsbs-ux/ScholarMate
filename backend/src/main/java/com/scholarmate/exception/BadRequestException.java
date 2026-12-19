package com.scholarmate.exception;

/** A request the server can't act on. {@code field}, when set, is the form field at fault. */
public class BadRequestException extends RuntimeException {

    private final String field;

    public BadRequestException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
