package com.glowbook.notification;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface NotificationOutboxRepository extends MongoRepository<NotificationOutboxEntry, String> {
	Page<NotificationOutboxEntry> findByRecipientUserIdOrderByCreatedAtDesc(
			String recipientUserId, Pageable pageable);

	void deleteByRecipientUserId(String recipientUserId);
}
