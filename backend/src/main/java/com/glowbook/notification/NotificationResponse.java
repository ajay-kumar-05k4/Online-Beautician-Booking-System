package com.glowbook.notification;

import java.time.Instant;

public record NotificationResponse(
		String id,
		String title,
		String message,
		NotificationDeliveryStatus deliveryStatus,
		int deliveryAttempts,
		Instant readAt,
		Instant createdAt) {

	static NotificationResponse from(NotificationOutboxEntry entry) {
		return new NotificationResponse(entry.getId(), entry.getTitle(), entry.getMessage(),
				entry.getDeliveryStatus(), entry.getAttempts(), entry.getReadAt(), entry.getCreatedAt());
	}
}
