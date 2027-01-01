package com.glowbook.auth;

public interface EmailVerificationEmailSender {
	void sendVerificationToken(String email, String token);

	void sendPasswordResetToken(String email, String token);
}
