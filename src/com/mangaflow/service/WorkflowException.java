package com.mangaflow.service;

/**
 * Runtime exception signalling an invalid workflow action, such as an unmet
 * stage transition or a user lacking the required role.
 */
public class WorkflowException extends RuntimeException {
    public WorkflowException(String message) {
        super(message);
    }
}
