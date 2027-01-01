package com.glowbook.notification;

public interface NotificationEmailSender {
	void send(String recipient, String subject, String message);
}
