package com.diagnosticlab.common.exception;

public class OrganizationAccessDeniedException extends RuntimeException {

    public OrganizationAccessDeniedException(String message) {
        super(message);
    }
}