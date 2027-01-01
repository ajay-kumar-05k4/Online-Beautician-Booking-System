package com.glowbook.notification;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.CompoundIndex;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("notification_outbox")
@CompoundIndex(name = "ix_notification_recipient_created", def = "{'recipientUserId': 1, 'createdAt': -1}")
@CompoundIndex(name = "ix_notification_delivery_retry", def = "{'deliveryStatus': 1, 'nextAttemptAt': 1}")
public class NotificationOutboxEntry {
	@Id
	private String id;
	private String recipientUserId;
	private String recipientEmail;
	private String title;
	private String message;
	private String eventKey;
	private NotificationDeliveryStatus deliveryStatus;
	private int attempts;
	private Instant nextAttemptAt;
	private Instant processingStartedAt;
	private Instant readAt;
	private String lastError;
	@Indexed(expireAfter = "365d", name = "ttl_notification_outbox_retention")
	private Instant createdAt;
	private Instant updatedAt;

	public String getId() { return id; }
	public void setId(String id) { this.id = id; }
	public String getRecipientUserId() { return recipientUserId; }
	public void setRecipientUserId(String recipientUserId) { this.recipientUserId = recipientUserId; }
	public String getRecipientEmail() { return recipientEmail; }
	public void setRecipientEmail(String recipientEmail) { this.recipientEmail = recipientEmail; }
	public String getTitle() { return title; }
	public void setTitle(String title) { this.title = title; }
	public String getMessage() { return message; }
	public void setMessage(String message) { this.message = message; }
	public String getEventKey() { return eventKey; }
	public void setEventKey(String eventKey) { this.eventKey = eventKey; }
	public NotificationDeliveryStatus getDeliveryStatus() { return deliveryStatus; }
	public void setDeliveryStatus(NotificationDeliveryStatus deliveryStatus) { this.deliveryStatus = deliveryStatus; }
	public int getAttempts() { return attempts; }
	public void setAttempts(int attempts) { this.attempts = attempts; }
	public Instant getNextAttemptAt() { return nextAttemptAt; }
	public void setNextAttemptAt(Instant nextAttemptAt) { this.nextAttemptAt = nextAttemptAt; }
	public Instant getProcessingStartedAt() { return processingStartedAt; }
	public void setProcessingStartedAt(Instant processingStartedAt) { this.processingStartedAt = processingStartedAt; }
	public Instant getReadAt() { return readAt; }
	public void setReadAt(Instant readAt) { this.readAt = readAt; }
	public String getLastError() { return lastError; }
	public void setLastError(String lastError) { this.lastError = lastError; }
	public Instant getCreatedAt() { return createdAt; }
	public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
	public Instant getUpdatedAt() { return updatedAt; }
	public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
