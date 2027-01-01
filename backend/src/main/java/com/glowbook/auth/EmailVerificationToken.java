package com.glowbook.auth;

import java.time.Instant;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("email_verification_tokens")
public class EmailVerificationToken {
	@Id
	private String userId;

	private String tokenHash;
	private Instant createdAt;
	private Instant lastSentAt;

	@Indexed(expireAfter = "0s", name = "ttl_email_verification_expiry")
	private Instant expiresAt;

	public String getUserId() {
		return userId;
	}

	public void setUserId(String userId) {
		this.userId = userId;
	}

	public String getTokenHash() {
		return tokenHash;
	}

	public void setTokenHash(String tokenHash) {
		this.tokenHash = tokenHash;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}

	public void setCreatedAt(Instant createdAt) {
		this.createdAt = createdAt;
	}

	public Instant getLastSentAt() {
		return lastSentAt;
	}

	public void setLastSentAt(Instant lastSentAt) {
		this.lastSentAt = lastSentAt;
	}

	public Instant getExpiresAt() {
		return expiresAt;
	}

	public void setExpiresAt(Instant expiresAt) {
		this.expiresAt = expiresAt;
	}
}
