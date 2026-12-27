package edu.sst.independentmakersmarketplace.exception;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public class InvalidRequestException extends RuntimeException {

	private final Map<String, String> errors;

	public InvalidRequestException(String message) {
		this(message, Collections.emptyMap());
	}

	public InvalidRequestException(String message, Map<String, String> errors) {
		super(message);
		this.errors = errors == null ? Collections.emptyMap() : new LinkedHashMap<>(errors);
	}

	public Map<String, String> getErrors() {
		return new LinkedHashMap<>(errors);
	}

}
