package io.recruitcrm.candidates.api;

import io.recruitcrm.candidates.auth.AuthException;
import io.recruitcrm.candidates.auth.DuplicateAccountException;
import io.recruitcrm.candidates.auth.InvalidAuthRequestException;
import io.recruitcrm.candidates.auth.RefreshTokenReuseException;
import io.recruitcrm.candidates.candidate.CandidateNotFoundException;
import io.recruitcrm.candidates.candidate.DuplicateEmailException;
import io.recruitcrm.candidates.candidate.InvalidSearchException;
import io.recruitcrm.candidates.candidate.StaleCandidateException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.util.List;
import org.slf4j.MDC;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@RestControllerAdvice
public class ApiExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(ApiExceptionHandler.class);
    @ExceptionHandler(CandidateNotFoundException.class)
    ResponseEntity<ProblemDetail> notFound(RuntimeException ex, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, ex.getMessage(), request);
    }

    @ExceptionHandler({DuplicateEmailException.class, DuplicateAccountException.class,
            StaleCandidateException.class, OptimisticLockingFailureException.class, DataIntegrityViolationException.class})
    ResponseEntity<ProblemDetail> conflict(Exception ex, HttpServletRequest request) {
        String detail = ex instanceof DataIntegrityViolationException
                ? "The request conflicts with an existing record" : ex.getMessage();
        return problem(HttpStatus.CONFLICT, detail, request);
    }

    @ExceptionHandler({AuthException.class, RefreshTokenReuseException.class})
    ResponseEntity<ProblemDetail> unauthorized(RuntimeException ex, HttpServletRequest request) {
        return problem(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    ResponseEntity<ProblemDetail> forbidden(AccessDeniedException ex, HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "You do not have permission to perform this action", request);
    }

    @ExceptionHandler({InvalidSearchException.class, InvalidAuthRequestException.class, ConstraintViolationException.class})
    ResponseEntity<ProblemDetail> badQuery(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ProblemDetail> invalidBody(MethodArgumentNotValidException ex, HttpServletRequest request) {
        ProblemDetail detail = create(HttpStatus.BAD_REQUEST, "Request validation failed", request);
        List<String> violations = ex.getBindingResult().getFieldErrors().stream()
                .map(field -> field.getField() + ": " + field.getDefaultMessage()).toList();
        detail.setProperty("errors", violations);
        return ResponseEntity.badRequest().body(detail);
    }

    @ExceptionHandler({HttpMessageNotReadableException.class, MethodArgumentTypeMismatchException.class,
            IllegalArgumentException.class})
    ResponseEntity<ProblemDetail> malformed(Exception ex, HttpServletRequest request) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid request", request);
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ProblemDetail> unexpected(Exception ex, HttpServletRequest request) {
        LOGGER.error("Unhandled request failure requestId={}", MDC.get("requestId"), ex);
        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "An unexpected error occurred", request);
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String message, HttpServletRequest request) {
        return ResponseEntity.status(status).body(create(status, message, request));
    }

    private ProblemDetail create(HttpStatus status, String message, HttpServletRequest request) {
        ProblemDetail detail = ProblemDetail.forStatusAndDetail(status, message);
        detail.setInstance(URI.create(request.getRequestURI()));
        String requestId = MDC.get("requestId");
        if (requestId != null) detail.setProperty("requestId", requestId);
        return detail;
    }
}
