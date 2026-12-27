package edu.sst.independentmakersmarketplace.exception;

import edu.sst.independentmakersmarketplace.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.ConstraintViolationException;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.method.ParameterValidationResult;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.ServletRequestBindingException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(SellerProfileNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleSellerProfileNotFound(
			SellerProfileNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(ProductNotFoundException.class)
	public ResponseEntity<ErrorResponse> handleProductNotFound(
			ProductNotFoundException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(DuplicateSellerProfileEmailException.class)
	public ResponseEntity<ErrorResponse> handleDuplicateSellerProfileEmail(
			DuplicateSellerProfileEmailException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.CONFLICT, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(InvalidRequestException.class)
	public ResponseEntity<ErrorResponse> handleInvalidRequest(
			InvalidRequestException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), request, ex.getErrors());
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ErrorResponse> handleBodyValidation(
			MethodArgumentNotValidException ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			String message = fieldError.getDefaultMessage() == null ? "invalid value" : fieldError.getDefaultMessage();
			errors.putIfAbsent(fieldError.getField(), message);
		}
		ex.getBindingResult().getGlobalErrors().forEach(globalError -> {
			String message = globalError.getDefaultMessage() == null ? "invalid request" : globalError.getDefaultMessage();
			errors.putIfAbsent(globalError.getObjectName(), message);
		});
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ErrorResponse> handleParameterValidation(
			ConstraintViolationException ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (ConstraintViolation<?> violation : ex.getConstraintViolations()) {
			String paramName = extractParameterName(violation.getPropertyPath().toString());
			errors.putIfAbsent(paramName, violation.getMessage());
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler(HandlerMethodValidationException.class)
	public ResponseEntity<ErrorResponse> handleParameterValidation(
			HandlerMethodValidationException ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (ParameterValidationResult result : ex.getParameterValidationResults()) {
			String paramName = result.getMethodParameter().getParameterName();
			String key = paramName == null ? "parameter" : paramName;
			for (MessageSourceResolvable error : result.getResolvableErrors()) {
				String message = error.getDefaultMessage() == null ? "invalid value" : error.getDefaultMessage();
				errors.putIfAbsent(key, message);
			}
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed", request, errors);
	}

	@ExceptionHandler({
			HttpMessageNotReadableException.class,
			MethodArgumentTypeMismatchException.class,
			MissingServletRequestParameterException.class,
			ServletRequestBindingException.class,
			BindException.class
	})
	public ResponseEntity<ErrorResponse> handleMalformedRequest(
			Exception ex,
			HttpServletRequest request
	) {
		Map<String, String> errors = new LinkedHashMap<>();
		String message = "Malformed request";

		if (ex instanceof MethodArgumentTypeMismatchException mismatch) {
			message = "Invalid parameter value";
			String requiredType = mismatch.getRequiredType() == null
					? "valid value"
					: mismatch.getRequiredType().getSimpleName();
			errors.put(mismatch.getName(), "must be of type " + requiredType);
		} else if (ex instanceof MissingServletRequestParameterException missing) {
			message = "Missing required request parameter";
			errors.put(missing.getParameterName(), "is required");
		} else if (ex instanceof HttpMessageNotReadableException) {
			message = "Malformed or unreadable JSON request body";
		} else if (ex instanceof BindException bindException) {
			message = "Request binding failed";
			for (FieldError fieldError : bindException.getBindingResult().getFieldErrors()) {
				String fieldMsg = fieldError.getDefaultMessage() == null ? "invalid value" : fieldError.getDefaultMessage();
				errors.putIfAbsent(fieldError.getField(), fieldMsg);
			}
		}

		return buildResponse(HttpStatus.BAD_REQUEST, message, request, errors);
	}

	@ExceptionHandler(HttpRequestMethodNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMethodNotSupported(
			HttpRequestMethodNotSupportedException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.METHOD_NOT_ALLOWED, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler(HttpMediaTypeNotSupportedException.class)
	public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
			HttpMediaTypeNotSupportedException ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.UNSUPPORTED_MEDIA_TYPE, ex.getMessage(), request, Collections.emptyMap());
	}

	@ExceptionHandler({NoResourceFoundException.class, NoHandlerFoundException.class})
	public ResponseEntity<ErrorResponse> handleNoResourceFound(
			Exception ex,
			HttpServletRequest request
	) {
		return buildResponse(HttpStatus.NOT_FOUND, "Resource not found", request, Collections.emptyMap());
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ErrorResponse> catchAll(Exception ex, HttpServletRequest request) {
		log.error("Unhandled exception for {} {}", request.getMethod(), request.getRequestURI(), ex);
		return buildResponse(
				HttpStatus.INTERNAL_SERVER_ERROR,
				"Internal server error",
				request,
				Collections.emptyMap()
		);
	}

	private ResponseEntity<ErrorResponse> buildResponse(
			HttpStatus status,
			String message,
			HttpServletRequest request,
			Map<String, String> errors
	) {
		ErrorResponse body = new ErrorResponse(status.value(), message, request.getRequestURI(), errors);
		return ResponseEntity.status(status).body(body);
	}

	private String extractParameterName(String propertyPath) {
		int lastDot = propertyPath.lastIndexOf('.');
		return lastDot >= 0 ? propertyPath.substring(lastDot + 1) : propertyPath;
	}

}
