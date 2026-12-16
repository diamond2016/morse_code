package it.diamondnet.morse_code.web.exception;

import it.diamondnet.morse_code.core.exception.MorseException;
import it.diamondnet.morse_code.core.service.MorseService;
import it.diamondnet.morse_code.web.dto.ApiError;

import java.time.LocalDateTime;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Converts exceptions thrown by the controllers into a consistent {@link ApiError} JSON payload.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    /**
     * Handles domain errors raised by {@link MorseService}.
     *
     * @param ex the domain error
     * @return the error mapped to its status
     */
    @ExceptionHandler(MorseException.class)
    public ResponseEntity<ApiError> handleMorseException(MorseException ex) {
        HttpStatus status = ex.getStatus();
        return ResponseEntity.status(status).body(error(status, ex.getMessage()));
    }

    /**
     * Handles bean-validation failures (for example a missing {@code text} or {@code morse} field).
     *
     * @param ex the validation error
     * @return a 400 response summarising the field errors
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiError> handleValidationExceptions(MethodArgumentNotValidException ex) {
        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(GlobalExceptionHandler::fieldErrorMessage)
                .collect(Collectors.joining("; "));
        return ResponseEntity.badRequest().body(error(HttpStatus.BAD_REQUEST, message));
    }

    /**
     * Fallback handler for any unhandled exception.
     *
     * @param ex the unexpected error
     * @return a 500 response
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiError> handleGenericException(Exception ex) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred"));
    }

    /**
     * Builds an {@link ApiError} with the current timestamp.
     *
     * @param status  the HTTP status
     * @param message the human-readable message
     * @return a populated ApiError
     */
    private static ApiError error(HttpStatus status, String message) {
        return new ApiError(LocalDateTime.now(), status.value(), status.name(), message);
    }

    /**
     * Formats a field error as {@code field: message}.
     *
     * @param fieldError the offending field
     * @return a formatted message
     */
    private static String fieldErrorMessage(FieldError fieldError) {
        return fieldError.getField() + ": " + fieldError.getDefaultMessage();
    }
}
