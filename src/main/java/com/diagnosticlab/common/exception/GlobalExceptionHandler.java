
package com.diagnosticlab.common.exception;

import java.util.Map;

import com.diagnosticlab.common.exception.InvalidRefreshTokenException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import com.diagnosticlab.common.exception.OrganizationNotFoundException;
import com.diagnosticlab.common.exception.OrganizationAccessDeniedException;
import com.diagnosticlab.common.exception.DuplicateBranchCodeException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<Map<String, String>> handleValidationErrors(
	        MethodArgumentNotValidException exception) {

		String message = exception.getBindingResult()
		        .getFieldErrors()
		        .stream()
		        .findFirst()
		        .map(error -> error.getDefaultMessage())
		        .orElseGet(() -> exception.getBindingResult()
		                .getGlobalErrors()
		                .stream()
		                .findFirst()
		                .map(error -> error.getDefaultMessage())
		                .orElse("Request validation failed."));
	    Map<String, String> response = Map.of(
	            "message", message
	    );

	    return ResponseEntity
	            .status(HttpStatus.BAD_REQUEST)
	            .body(response);
	}

    @ExceptionHandler(DuplicateEmailException.class)
    public ResponseEntity<Map<String, String>> handleDuplicateEmail(
            DuplicateEmailException exception) {

        Map<String, String> response = Map.of(
                "message", exception.getMessage()
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(response);
    }

@ExceptionHandler(DataIntegrityViolationException.class)
public ResponseEntity<Map<String, String>> handleDataIntegrityViolation(
        DataIntegrityViolationException exception) {

    Map<String, String> response = Map.of(
            "message", "The request conflicts with existing database data."
    );

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response);
     }

@ExceptionHandler(InvalidCredentialsException.class)
public ResponseEntity<Map<String, String>> handleInvalidCredentials(
        InvalidCredentialsException exception) {

    Map<String, String> response = Map.of(
            "message", exception.getMessage()
    );

    return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(response);
}
@ExceptionHandler(InvalidRefreshTokenException.class)
public ResponseEntity<Map<String, String>> handleInvalidRefreshToken(
        InvalidRefreshTokenException exception) {

    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
            .body(Map.of("message", exception.getMessage()));
}


@ExceptionHandler(DuplicateOrganizationCodeException.class)
public ResponseEntity<Map<String, String>> handleDuplicateOrganizationCode(
        DuplicateOrganizationCodeException exception) {

    Map<String, String> response = Map.of(
            "message", exception.getMessage()
    );

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response);
}


@ExceptionHandler(DuplicateBranchCodeException.class)
public ResponseEntity<Map<String, String>> handleDuplicateBranchCode(
        DuplicateBranchCodeException exception) {

    return ResponseEntity.status(HttpStatus.CONFLICT)
            .body(Map.of("message", exception.getMessage()));
}
@ExceptionHandler(IllegalStateException.class)
public ResponseEntity<Map<String, String>> handleIllegalState(
        IllegalStateException exception) {

    Map<String, String> response = Map.of(
            "message", exception.getMessage()
    );

    return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(response);
}

@ExceptionHandler(OrganizationNotFoundException.class)
public ResponseEntity<Map<String, String>> handleOrganizationNotFound(
        OrganizationNotFoundException exception) {

    return ResponseEntity.status(HttpStatus.NOT_FOUND)
            .body(Map.of("message", exception.getMessage()));
}
@ExceptionHandler(OrganizationAccessDeniedException.class)
public ResponseEntity<Map<String, String>> handleOrganizationAccessDenied(
        OrganizationAccessDeniedException exception) {

    return ResponseEntity.status(HttpStatus.FORBIDDEN)
            .body(Map.of("message", exception.getMessage()));
}

@ExceptionHandler(InvalidPasswordResetTokenException.class)
public ResponseEntity<Map<String, String>> handleInvalidPasswordResetToken(
        InvalidPasswordResetTokenException exception) {

    return ResponseEntity.status(HttpStatus.BAD_REQUEST)
            .body(Map.of("message", exception.getMessage()));
}
}