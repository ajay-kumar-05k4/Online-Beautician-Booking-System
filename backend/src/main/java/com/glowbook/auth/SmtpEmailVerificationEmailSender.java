package com.glowbook.auth;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(prefix = "spring.mail", name = "host")
public class SmtpEmailVerificationEmailSender implements EmailVerificationEmailSender {
	private final JavaMailSender mailSender;
	private final String fromAddress;

	public SmtpEmailVerificationEmailSender(
			JavaMailSender mailSender,
			@Value("${glowbook.mail.from:no-reply@glowbook.local}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@Override
	public void sendVerificationToken(String email, String token) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(email);
		message.setSubject("Verify your GlowBook email");
		message.setText("Your GlowBook email verification token is:\n\n" + token
				+ "\n\nThis token expires automatically. If you did not create an account, ignore this message.");
		mailSender.send(message);
	}

	@Override
	public void sendPasswordResetToken(String email, String token) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(email);
		message.setSubject("Reset your GlowBook password");
		message.setText("Your GlowBook password reset token is:\n\n" + token
				+ "\n\nThis token expires automatically. If you did not request a reset, ignore this message.");
		mailSender.send(message);
	}
}
