
package com.diagnosticlab.common.exception;

public class DuplicatePatientCodeException extends RuntimeException {

    public DuplicatePatientCodeException(String message) {
        super(message);
    }
}
