package banking.loan.customer.handler;

import banking.loan.customer.dto.error.ErrorResponse;
import banking.loan.customer.exception.CustomerEmailAlreadyExistsException;
import banking.loan.customer.exception.CustomerNotFoundException;
import banking.loan.customer.exception.PageOffsetTooLargeException;
import banking.loan.customer.util.ApplicationConstants;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.TypeMismatchException;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(
            MethodArgumentNotValidException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        Map<String, String> errors = new LinkedHashMap<>();
        for (FieldError fieldError : exception.getFieldErrors()) {
            String message = Objects.requireNonNullElse(fieldError.getDefaultMessage(), "Invalid value.");
            errors.putIfAbsent(fieldError.getField(), message);
        }

        return validationFailure(exception, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleHandlerMethodValidationException(
            HandlerMethodValidationException exception, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        if (exception.isForReturnValue()) {
            return super.handleHandlerMethodValidationException(exception, headers, status, request);
        }

        Map<String, String> errors = new LinkedHashMap<>();
        for (ParameterValidationResult result : exception.getParameterValidationResults()) {
            String name = result.getMethodParameter().getParameterName();
            for (MessageSourceResolvable error : result.getResolvableErrors()) {
                errors.putIfAbsent(name, Objects.requireNonNullElse(error.getDefaultMessage(), "Invalid value."));
            }
        }
        return validationFailure(exception, errors, headers, status, request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(
            TypeMismatchException exception, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
        if (!(exception instanceof MethodArgumentTypeMismatchException argument)) {
            return super.handleTypeMismatch(exception, headers, status, request);
        }

        String message;
        if (argument.getRequiredType() == UUID.class) {
            message = "Must be a valid UUID.";
        } else if (argument.getRequiredType() == int.class) {
            message = ApplicationConstants.INVALID_INTEGER;
        } else {
            return super.handleTypeMismatch(exception, headers, status, request);
        }
        return validationFailure(exception, Map.of(argument.getName(), message), headers, status, request);
    }

    @ExceptionHandler(PageOffsetTooLargeException.class)
    public ResponseEntity<Object> handlePageOffsetTooLarge(PageOffsetTooLargeException exception, WebRequest request) {
        return validationFailure(exception, Map.of("page", exception.getMessage()),
                HttpHeaders.EMPTY, HttpStatus.BAD_REQUEST, request);
    }

    private ResponseEntity<Object> validationFailure(
            Exception exception, Map<String, String> errors, HttpHeaders headers,
            HttpStatusCode status, WebRequest request) {
        ErrorResponse response = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message("Request validation failed.")
                .path(((ServletWebRequest) request).getRequest().getRequestURI())
                .errors(errors)
                .build();
        return handleExceptionInternal(exception, response, headers, status, request);
    }

    @ExceptionHandler(CustomerNotFoundException.class)
    public ResponseEntity<ErrorResponse> handleCustomerNotFound(
            CustomerNotFoundException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.NOT_FOUND;
        ErrorResponse response = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(exception.getMessage())
                .path(request.getRequestURI())
                .build();
        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(CustomerEmailAlreadyExistsException.class)
    public ResponseEntity<ErrorResponse> handleCustomerEmailAlreadyExists(
            CustomerEmailAlreadyExistsException exception, HttpServletRequest request) {
        HttpStatus status = HttpStatus.CONFLICT;
        String message = exception.getMessage();
        ErrorResponse response = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message(message)
                .path(request.getRequestURI())
                .errors(Map.of("email", message))
                .build();

        return ResponseEntity.status(status).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedException(
            Exception exception, HttpServletRequest request) {
        String path = request.getRequestURI();
        log.error("Unexpected error while handling {} {}", request.getMethod(), path, exception);

        HttpStatus status = HttpStatus.INTERNAL_SERVER_ERROR;
        ErrorResponse response = ErrorResponse.builder()
                .timestamp(Instant.now())
                .status(status.value())
                .error(status.getReasonPhrase())
                .message("An unexpected error occurred.")
                .path(path)
                .build();

        return ResponseEntity.status(status).body(response);
    }
}
