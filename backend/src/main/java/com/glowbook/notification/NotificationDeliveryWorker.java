package com.glowbook.notification;

import java.time.Instant;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.mail.MailException;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@ConditionalOnBean(NotificationEmailSender.class)
public class NotificationDeliveryWorker {
	private static final Logger logger = LoggerFactory.getLogger(NotificationDeliveryWorker.class);
	private static final int MAX_ATTEMPTS = 8;

	private final MongoTemplate mongoTemplate;
	private final NotificationEmailSender emailSender;

	public NotificationDeliveryWorker(
			MongoTemplate mongoTemplate,
			NotificationEmailSender emailSender) {
		this.mongoTemplate = mongoTemplate;
		this.emailSender = emailSender;
	}

	@Scheduled(fixedDelayString = "${glowbook.notifications.poll-interval-ms:10000}")
	public void deliverPendingNotifications() {
		for (int index = 0; index < 25; index++) {
			NotificationOutboxEntry entry = claimNext();
			if (entry == null) {
				return;
			}
			deliver(entry);
		}
	}

	private NotificationOutboxEntry claimNext() {
		Instant now = Instant.now();
		Criteria ready = new Criteria().orOperator(
				new Criteria().andOperator(
						Criteria.where("deliveryStatus").is(NotificationDeliveryStatus.QUEUED),
						Criteria.where("nextAttemptAt").lte(now)),
				new Criteria().andOperator(
						Criteria.where("deliveryStatus").is(NotificationDeliveryStatus.PROCESSING),
						Criteria.where("processingStartedAt").lt(now.minusSeconds(300))));
		return mongoTemplate.findAndModify(
				Query.query(ready),
				new Update().set("deliveryStatus", NotificationDeliveryStatus.PROCESSING)
						.set("processingStartedAt", now)
						.set("updatedAt", now)
						.inc("attempts", 1),
				FindAndModifyOptions.options().returnNew(true),
				NotificationOutboxEntry.class);
	}

	private void deliver(NotificationOutboxEntry entry) {
		try {
			emailSender.send(entry.getRecipientEmail(), entry.getTitle(), entry.getMessage());
			entry.setDeliveryStatus(NotificationDeliveryStatus.DELIVERED);
			entry.setLastError(null);
		} catch (MailException exception) {
			entry.setLastError(exception.getClass().getSimpleName());
			if (entry.getAttempts() >= MAX_ATTEMPTS) {
				entry.setDeliveryStatus(NotificationDeliveryStatus.FAILED);
			} else {
				entry.setDeliveryStatus(NotificationDeliveryStatus.QUEUED);
				long retryDelaySeconds = Math.min(3600L, 10L << Math.min(entry.getAttempts(), 8));
				entry.setNextAttemptAt(Instant.now().plusSeconds(retryDelaySeconds));
			}
			logger.warn("Notification delivery failed; id={}, attempt={}, errorType={}",
					entry.getId(), entry.getAttempts(), exception.getClass().getSimpleName());
		}
		entry.setProcessingStartedAt(null);
		entry.setUpdatedAt(Instant.now());
		mongoTemplate.save(entry);
	}
}
