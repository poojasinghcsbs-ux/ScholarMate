package com.scholarmate.exception;

import java.util.LinkedHashMap;
import java.util.Map;

/** A form with several fields at fault; answered with 400 and every message in validationErrors. */
public class FormErrorsException extends RuntimeException {

    private final Map<String, String> errors;

    public FormErrorsException(Map<String, String> errors) {
        super("Check the highlighted fields.");
        this.errors = new LinkedHashMap<>(errors);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
