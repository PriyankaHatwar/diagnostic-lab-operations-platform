package com.diagnosticlab.common.exception;

public class DiagnosticTestNotFoundException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public DiagnosticTestNotFoundException(String message) {
        super(message);
    }
}