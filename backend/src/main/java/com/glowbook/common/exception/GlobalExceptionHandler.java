package com.glowbook.common.exception;

import java.time.Instant;
import java.util.Map;
import java.util.TreeMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import com.glowbook.common.response.ApiErrorResponse;
import com.glowbook.common.web.RequestIdFilter;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ApiException.class)
	public ResponseEntity<ApiErrorResponse> handleApiException(
			ApiException exception,
			HttpServletRequest request) {
		return error(exception.getStatus(), exception.getCode(), exception.getMessage(), request, Map.of());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(
			MethodArgumentNotValidException exception,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new TreeMap<>();
		for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
		}
		return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.",
				request, fieldErrors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleConstraintViolation(
			ConstraintViolationException exception,
			HttpServletRequest request) {
		Map<String, String> fieldErrors = new TreeMap<>();
		exception.getConstraintViolations().forEach(violation ->
				fieldErrors.putIfAbsent(violation.getPropertyPath().toString(), violation.getMessage()));
		return error(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "Request validation failed.",
				request, fieldErrors);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiErrorResponse> handleUnreadableBody(
			HttpMessageNotReadableException exception,
			HttpServletRequest request) {
		return error(HttpStatus.BAD_REQUEST, "INVALID_REQUEST", "The request body is invalid.",
				request, Map.of());
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(
			NoResourceFoundException exception,
			HttpServletRequest request) {
		return error(HttpStatus.NOT_FOUND, "NOT_FOUND", "The requested resource was not found.",
				request, Map.of());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiErrorResponse> handleUnexpected(
			Exception exception,
			HttpServletRequest request) {
		String requestId = RequestIdFilter.getRequestId(request);
		if (exception instanceof ErrorResponse frameworkError) {
			HttpStatusCode status = frameworkError.getStatusCode();
			if (status.is4xxClientError()) {
				ErrorDetails details = errorDetails(status.value());
				return error(status, details.code(), details.message(), request, Map.of());
			}
			log.error("Framework error response. requestId={}, status={}", requestId, status.value(), exception);
			return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
					"An unexpected error occurred.", request, Map.of());
		}
		log.error("Unhandled API error. requestId={}", requestId, exception);
		return error(HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR",
				"An unexpected error occurred.", request, Map.of());
	}

	private ResponseEntity<ApiErrorResponse> error(
			HttpStatusCode status,
			String code,
			String message,
			HttpServletRequest request,
			Map<String, String> fieldErrors) {
		ApiErrorResponse body = new ApiErrorResponse(
				Instant.now(),
				status.value(),
				code,
				message,
				request.getRequestURI(),
				RequestIdFilter.getRequestId(request),
				fieldErrors);
		return ResponseEntity.status(status).body(body);
	}

	private ErrorDetails errorDetails(int status) {
		return switch (status) {
			case 400 -> new ErrorDetails("INVALID_REQUEST", "The request is invalid.");
			case 405 -> new ErrorDetails("METHOD_NOT_ALLOWED", "The HTTP method is not allowed for this resource.");
			case 406 -> new ErrorDetails("NOT_ACCEPTABLE", "The requested response format is not supported.");
			case 409 -> new ErrorDetails("CONFLICT", "The request conflicts with the current resource state.");
			case 413 -> new ErrorDetails("PAYLOAD_TOO_LARGE", "The request payload is too large.");
			case 415 -> new ErrorDetails("UNSUPPORTED_MEDIA_TYPE", "The request content type is not supported.");
			case 422 -> new ErrorDetails("VALIDATION_FAILED", "The request could not be processed.");
			case 429 -> new ErrorDetails("TOO_MANY_REQUESTS", "Too many requests. Please try again later.");
			default -> new ErrorDetails("REQUEST_REJECTED", "The request could not be completed.");
		};
	}

	private record ErrorDetails(String code, String message) {
	}
}
