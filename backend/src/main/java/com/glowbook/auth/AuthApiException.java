package com.glowbook.auth;

import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;

public class AuthApiException extends ApiException {
	public AuthApiException(HttpStatus status, String code, String message) {
		super(status, code, message);
	}
}
