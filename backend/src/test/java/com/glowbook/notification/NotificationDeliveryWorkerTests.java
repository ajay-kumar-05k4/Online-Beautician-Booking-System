package com.glowbook.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;

import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.mail.MailSendException;

class NotificationDeliveryWorkerTests {
	@Test
	void failedEmailIsPersistedForRetryWithBackoff() {
		MongoTemplate mongoTemplate = mock(MongoTemplate.class);
		NotificationEmailSender sender = mock(NotificationEmailSender.class);
		NotificationOutboxEntry entry = new NotificationOutboxEntry();
		entry.setId("outbox-1");
		entry.setRecipientEmail("customer@example.com");
		entry.setDeliveryStatus(NotificationDeliveryStatus.PROCESSING);
		entry.setAttempts(1);
		entry.setCreatedAt(Instant.now());
		when(mongoTemplate.findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
				eq(NotificationOutboxEntry.class)))
				.thenReturn(entry)
				.thenReturn(null);
		doThrow(new MailSendException("mail server unavailable"))
				.when(sender).send("customer@example.com", null, null);
		NotificationDeliveryWorker worker = new NotificationDeliveryWorker(mongoTemplate, sender);

		worker.deliverPendingNotifications();

		assertEquals(NotificationDeliveryStatus.QUEUED, entry.getDeliveryStatus());
		assertEquals("MailSendException", entry.getLastError());
		assertNotNull(entry.getNextAttemptAt());
		verify(mongoTemplate).save(entry);
	}
}
