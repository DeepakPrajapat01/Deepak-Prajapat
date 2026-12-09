package com.portfolio.shared.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Centralized RFC 9457 Problem Details exception handler.
 * Never exposes stack traces, SQL queries, or internal infrastructure details.
 */
@Order(Ordered.HIGHEST_PRECEDENCE)
@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
	private static final String ERROR_TYPE_PREFIX = "urn:portfolio:error:";

	@ExceptionHandler(RateLimitExceededException.class)
	public ResponseEntity<ProblemDetail> handleRateLimitExceeded(
			RateLimitExceededException ex, HttpServletRequest request) {
		log.warn("Rate limit exceeded on {} {}", request.getMethod(), request.getRequestURI());
		ProblemDetail problem = buildProblemDetail(
				ex.getStatus(), ex.getErrorCode(), ex.getMessage(), request);
		return ResponseEntity.status(ex.getStatus())
				.header(HttpHeaders.RETRY_AFTER, String.valueOf(ex.getRetryAfterSeconds()))
				.body(problem);
	}

	@ExceptionHandler(DomainException.class)
	public ResponseEntity<ProblemDetail> handleDomainException(
			DomainException ex, HttpServletRequest request) {
		log.warn(
				"Domain exception [code={}] on {} {}: {}",
				ex.getErrorCode(),
				request.getMethod(),
				request.getRequestURI(),
				ex.getMessage());
		ProblemDetail problem = buildProblemDetail(
				ex.getStatus(), ex.getErrorCode(), ex.getMessage(), request);
		return ResponseEntity.status(ex.getStatus()).body(problem);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ProblemDetail> handleValidationException(
			MethodArgumentNotValidException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getBindingResult().getFieldErrors().stream()
				.map(err -> new FieldValidationError(err.getField(), err.getDefaultMessage()))
				.toList();
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST,
				"validation-failed",
				"Request validation failed",
				request);
		problem.setProperty("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ProblemDetail> handleMethodValidationException(
			HandlerMethodValidationException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getParameterValidationResults().stream()
				.flatMap(result -> {
					String paramName = result.getMethodParameter().getParameterName();
					String field = paramName != null ? paramName : "parameter";
					return result.getResolvableErrors().stream()
							.map(err -> new FieldValidationError(field, err.getDefaultMessage()));
				})
				.toList();
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST,
				"validation-failed",
				"Request validation failed",
				request);
		problem.setProperty("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ProblemDetail> handleConstraintViolation(
			ConstraintViolationException ex, HttpServletRequest request) {
		List<FieldValidationError> fieldErrors = ex.getConstraintViolations().stream()
				.map(v -> new FieldValidationError(v.getPropertyPath().toString(), v.getMessage()))
				.toList();
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST,
				"validation-failed",
				"Request validation failed",
				request);
		problem.setProperty("fieldErrors", fieldErrors);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ProblemDetail> handleMalformedBody(
			HttpMessageNotReadableException ex, HttpServletRequest request) {
		log.debug("Malformed request body on {} {}", request.getMethod(), request.getRequestURI());
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST,
				"malformed-request",
				"Malformed or unreadable request body",
				request);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ResponseEntity<ProblemDetail> handleTypeMismatch(
			MethodArgumentTypeMismatchException ex, HttpServletRequest request) {
		String detail = "Invalid value for parameter '" + ex.getName() + "'";
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST, "invalid-parameter", detail, request);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(MissingServletRequestParameterException.class)
	public ResponseEntity<ProblemDetail> handleMissingParameter(
			MissingServletRequestParameterException ex, HttpServletRequest request) {
		String detail = "Missing required parameter '" + ex.getParameterName() + "'";
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.BAD_REQUEST, "missing-parameter", detail, request);
		return ResponseEntity.badRequest().body(problem);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ProblemDetail> handleNoResourceFound(
			NoResourceFoundException ex, HttpServletRequest request) {
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.NOT_FOUND, "resource-not-found", "Resource not found", request);
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(problem);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ProblemDetail> handleMethodNotSupported(
			HttpRequestMethodNotSupportedException ex, HttpServletRequest request) {
		String detail = "HTTP method '" + ex.getMethod() + "' is not supported for this endpoint";
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.METHOD_NOT_ALLOWED, "method-not-allowed", detail, request);
		return ResponseEntity.status(HttpStatus.METHOD_NOT_ALLOWED).body(problem);
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ProblemDetail> handleUnsupportedMediaType(
			HttpMediaTypeNotSupportedException ex, HttpServletRequest request) {
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.UNSUPPORTED_MEDIA_TYPE,
				"unsupported-media-type",
				"Unsupported media type",
				request);
		return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).body(problem);
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ProblemDetail> handleAuthenticationException(
			AuthenticationException ex, HttpServletRequest request) {
		log.warn("Authentication failed on {} {}", request.getMethod(), request.getRequestURI());
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.UNAUTHORIZED,
				"invalid-credentials",
				"Invalid email or password",
				request);
		return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
	}

	@ExceptionHandler(AccessDeniedException.class)
	public ResponseEntity<ProblemDetail> handleAccessDenied(
			AccessDeniedException ex, HttpServletRequest request) {
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.FORBIDDEN,
				"forbidden",
				"You do not have permission to access this resource",
				request);
		return ResponseEntity.status(HttpStatus.FORBIDDEN).body(problem);
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpectedException(
			Exception ex, HttpServletRequest request) {
		log.error(
				"Unhandled exception on {} {}",
				request.getMethod(),
				request.getRequestURI(),
				ex);
		ProblemDetail problem = buildProblemDetail(
				HttpStatus.INTERNAL_SERVER_ERROR,
				"internal-error",
				"An unexpected internal error occurred",
				request);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(problem);
	}

	private ProblemDetail buildProblemDetail(
			HttpStatus status, String errorCode, String detail, HttpServletRequest request) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setType(URI.create(ERROR_TYPE_PREFIX + errorCode));
		problem.setTitle(status.getReasonPhrase());
		problem.setInstance(URI.create(request.getRequestURI()));
		problem.setProperty("timestamp", Instant.now());
		return problem;
	}
}
