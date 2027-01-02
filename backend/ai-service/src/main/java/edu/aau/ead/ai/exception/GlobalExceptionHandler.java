package edu.aau.ead.ai.exception;

import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

import java.net.SocketTimeoutException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ProblemDetail handleValidation(MethodArgumentNotValidException ex) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request validation failed");
        problem.setTitle("Validation Error");
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        for (FieldError error : ex.getBindingResult().getFieldErrors()) {
            fieldErrors.put(error.getField(), error.getDefaultMessage());
        }
        problem.setProperty("errors", fieldErrors);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleAccessDenied(AccessDeniedException ex) {
        return build(HttpStatus.FORBIDDEN, "Access Denied", "Only dispatchers and admins can use the operations assistant");
    }

    @ExceptionHandler(ResourceAccessException.class)
    public ProblemDetail handleModelUnavailable(ResourceAccessException ex) {
        if (ex.getCause() instanceof SocketTimeoutException) {
            log.warn("Ollama timed out: {}", ex.getMessage());
            return build(HttpStatus.GATEWAY_TIMEOUT, "AI Model Timeout",
                    "The AI model took too long to respond. Please try a shorter question or try again.");
        }
        log.warn("Ollama unreachable: {}", ex.getMessage());
        return build(HttpStatus.SERVICE_UNAVAILABLE, "AI Service Unavailable",
                "The AI model (Ollama) is currently unavailable. Please ensure Ollama is running.");
    }

    @ExceptionHandler(Exception.class)
    public ProblemDetail handleUnexpected(Exception ex) {
        log.error("Unhandled AI service error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "AI Processing Error",
                "Failed to generate a response from the AI assistant.");
    }

    private ProblemDetail build(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        problem.setProperty("timestamp", Instant.now());
        return problem;
    }
}