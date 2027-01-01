package com.glowbook.notification;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.HexFormat;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserStatus;

@Service
public class NotificationOutboxService {
	private static final Logger logger = LoggerFactory.getLogger(NotificationOutboxService.class);
	private final NotificationOutboxRepository notificationRepository;
	private final UserAccountRepository userRepository;

	public NotificationOutboxService(
			NotificationOutboxRepository notificationRepository,
			UserAccountRepository userRepository) {
		this.notificationRepository = notificationRepository;
		this.userRepository = userRepository;
	}

	public boolean enqueue(String recipientUserId, String eventKey, String title, String message) {
		String id = digest(recipientUserId + ":" + eventKey);
		if (notificationRepository.existsById(id)) {
			return true;
		}
		UserAccount recipient = userRepository.findById(recipientUserId)
				.filter(user -> user.getStatus() == UserStatus.ACTIVE)
				.orElse(null);
		if (recipient == null) {
			logger.warn("Notification recipient is unavailable; userId={}", recipientUserId);
			return false;
		}
		Instant now = Instant.now();
		NotificationOutboxEntry entry = new NotificationOutboxEntry();
		entry.setId(id);
		entry.setRecipientUserId(recipient.getId());
		entry.setRecipientEmail(recipient.getEmail());
		entry.setTitle(title);
		entry.setMessage(message);
		entry.setEventKey(eventKey);
		entry.setDeliveryStatus(NotificationDeliveryStatus.QUEUED);
		entry.setAttempts(0);
		entry.setNextAttemptAt(now);
		entry.setCreatedAt(now);
		entry.setUpdatedAt(now);
		try {
			notificationRepository.insert(entry);
		} catch (DuplicateKeyException duplicateEvent) {
			if (!notificationRepository.existsById(id)) {
				throw duplicateEvent;
			}
		}
		return true;
	}

	public Page<NotificationResponse> list(String userId, Pageable pageable) {
		return notificationRepository.findByRecipientUserIdOrderByCreatedAtDesc(userId, pageable)
				.map(NotificationResponse::from);
	}

	public NotificationResponse markRead(String notificationId, String userId) {
		NotificationOutboxEntry entry = notificationRepository.findById(notificationId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
						"NOTIFICATION_NOT_FOUND", "The notification was not found."));
		if (!entry.getRecipientUserId().equals(userId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "NOTIFICATION_ACCESS_DENIED",
					"You are not allowed to update this notification.");
		}
		if (entry.getReadAt() == null) {
			entry.setReadAt(Instant.now());
			entry.setUpdatedAt(Instant.now());
			entry = notificationRepository.save(entry);
		}
		return NotificationResponse.from(entry);
	}

	private String digest(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}
}
