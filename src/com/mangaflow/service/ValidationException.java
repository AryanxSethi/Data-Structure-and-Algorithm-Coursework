package com.mangaflow.service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Runtime exception carrying per-field validation messages so forms can
 * highlight and describe each invalid input.
 */
public class ValidationException extends RuntimeException {
    private final Map<String, String> fieldErrors;

    public ValidationException(Map<String, String> fieldErrors) {
        super("Please correct the highlighted fields.");
        this.fieldErrors = Collections.unmodifiableMap(new LinkedHashMap<>(fieldErrors));
    }

    public ValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }

    public String getFirstError() {
        return fieldErrors.values().stream().findFirst().orElse(getMessage());
    }

    public String getMessageFor(String field) {
        return fieldErrors.get(field);
    }
}
