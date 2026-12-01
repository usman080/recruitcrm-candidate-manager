package io.recruitcrm.candidates.api;

import io.recruitcrm.candidates.candidate.CandidateNotFoundException;
import io.recruitcrm.candidates.candidate.DuplicateEmailException;
import io.recruitcrm.candidates.candidate.InvalidSearchException;
import jakarta.validation.ConstraintViolationException;
import java.time.Instant;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler(CandidateNotFoundException.class)
    ResponseEntity<ApiError> notFound(RuntimeException ex) { return error(HttpStatus.NOT_FOUND, ex.getMessage(), List.of()); }

    @ExceptionHandler(DuplicateEmailException.class)
    ResponseEntity<ApiError> conflict(RuntimeException ex) { return error(HttpStatus.CONFLICT, ex.getMessage(), List.of()); }

    @ExceptionHandler({InvalidSearchException.class, ConstraintViolationException.class})
    ResponseEntity<ApiError> badQuery(Exception ex) { return error(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of()); }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> invalidBody(MethodArgumentNotValidException ex) {
        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage()).toList();
        return error(HttpStatus.BAD_REQUEST, "Request validation failed", details);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class})
    ResponseEntity<ApiError> malformed(Exception ex) { return error(HttpStatus.BAD_REQUEST, "Invalid request", List.of()); }

    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> dataConflict() {
        return error(HttpStatus.CONFLICT, "Candidate conflicts with an existing record", List.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception ex) {
        return error(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", List.of());
    }

    private ResponseEntity<ApiError> error(HttpStatus status, String message, List<String> details) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(), status.value(),
                status.getReasonPhrase(), message, details));
    }
}
