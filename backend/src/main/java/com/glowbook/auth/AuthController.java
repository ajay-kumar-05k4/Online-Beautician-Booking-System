package com.glowbook.auth;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
	private final AuthService authService;

	public AuthController(AuthService authService) {
		this.authService = authService;
	}

	@PostMapping("/register")
	public ResponseEntity<RegisterResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	@PostMapping("/login")
	public AuthTokenResponse login(
			@Valid @RequestBody AuthRequest request,
			HttpServletRequest httpRequest) {
		return authService.login(request, httpRequest.getRemoteAddr());
	}

	@PostMapping("/verify-contact")
	public ResponseEntity<Void> verifyContact(@Valid @RequestBody VerifyContactRequest request) {
		authService.verifyContact(request);
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/resend-verification")
	public ResponseEntity<ResendVerificationResponse> resendVerification(
			@Valid @RequestBody ResendVerificationRequest request,
			HttpServletRequest httpRequest) {
		authService.resendVerification(request, httpRequest.getRemoteAddr());
		return ResponseEntity.accepted()
				.body(new ResendVerificationResponse(
						"If the account is eligible, a verification message will be sent."));
	}

	@PostMapping("/forgot-password")
	public ResponseEntity<PasswordResetResponse> forgotPassword(
			@Valid @RequestBody ForgotPasswordRequest request,
			HttpServletRequest httpRequest) {
		return ResponseEntity.accepted()
				.body(authService.requestPasswordReset(request, httpRequest.getRemoteAddr()));
	}

	@PostMapping("/reset-password")
	public ResponseEntity<Void> resetPassword(
			@Valid @RequestBody ResetPasswordRequest request,
			HttpServletRequest httpRequest) {
		authService.resetPassword(request, httpRequest.getRemoteAddr());
		return ResponseEntity.noContent().build();
	}

	@PostMapping("/refresh")
	public AuthTokenResponse refresh(@Valid @RequestBody RefreshRequest request) {
		return authService.refresh(request);
	}

	@PostMapping("/logout")
	public ResponseEntity<Void> logout(@Valid @RequestBody RefreshRequest request) {
		authService.logout(request);
		return ResponseEntity.noContent().build();
	}
}
