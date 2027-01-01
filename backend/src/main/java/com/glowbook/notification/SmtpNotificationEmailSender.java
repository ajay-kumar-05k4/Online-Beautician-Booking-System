package com.glowbook.notification;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnExpression("!'${spring.mail.host:}'.trim().isEmpty()")
public class SmtpNotificationEmailSender implements NotificationEmailSender {
	private final JavaMailSender mailSender;
	private final String fromAddress;

	public SmtpNotificationEmailSender(
			JavaMailSender mailSender,
			@Value("${glowbook.mail.from:no-reply@glowbook.local}") String fromAddress) {
		this.mailSender = mailSender;
		this.fromAddress = fromAddress;
	}

	@Override
	public void send(String recipient, String subject, String messageText) {
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(fromAddress);
		message.setTo(recipient);
		message.setSubject(subject);
		message.setText(messageText);
		mailSender.send(message);
	}
}
