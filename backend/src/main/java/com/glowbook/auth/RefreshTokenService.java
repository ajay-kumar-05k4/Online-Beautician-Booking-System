package com.glowbook.auth;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class RefreshTokenService {
	private static final SecureRandom RANDOM = new SecureRandom();

	private final MongoTemplate mongoTemplate;
	private final RefreshTokenRepository refreshTokenRepository;
	private final Duration refreshTokenTtl;

	public RefreshTokenService(
			MongoTemplate mongoTemplate,
			RefreshTokenRepository refreshTokenRepository,
			@Value("${glowbook.security.jwt.refresh-token-ttl}") Duration refreshTokenTtl) {
		this.mongoTemplate = mongoTemplate;
		this.refreshTokenRepository = refreshTokenRepository;
		this.refreshTokenTtl = refreshTokenTtl;
	}

	public String create(String userId) {
		byte[] randomBytes = new byte[32];
		RANDOM.nextBytes(randomBytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
		Instant now = Instant.now();

		RefreshToken token = new RefreshToken();
		token.setTokenHash(TokenDigest.sha256(rawToken));
		token.setUserId(userId);
		token.setCreatedAt(now);
		token.setExpiresAt(now.plus(refreshTokenTtl));
		refreshTokenRepository.save(token);
		return rawToken;
	}

	public String consume(String rawToken) {
		String tokenHash = TokenDigest.sha256(rawToken);
		Instant now = Instant.now();
		Query query = Query.query(Criteria.where("_id").is(tokenHash)
				.and("revokedAt").is(null)
				.and("expiresAt").gt(now));
		RefreshToken consumed = mongoTemplate.findAndModify(
				query,
				new Update().set("revokedAt", now),
				FindAndModifyOptions.options().returnNew(true),
				RefreshToken.class);
		if (consumed != null) {
			return consumed.getUserId();
		}

		refreshTokenRepository.findById(tokenHash)
				.filter(token -> token.getRevokedAt() != null)
				.ifPresent(token -> revokeAll(token.getUserId()));
		throw invalidRefreshToken();
	}

	public void revoke(String rawToken) {
		Instant now = Instant.now();
		Query query = Query.query(Criteria.where("_id").is(TokenDigest.sha256(rawToken))
				.and("revokedAt").is(null));
		mongoTemplate.updateFirst(query, new Update().set("revokedAt", now), RefreshToken.class);
	}

	public void revokeAll(String userId) {
		Query query = Query.query(Criteria.where("userId").is(userId).and("revokedAt").is(null));
		mongoTemplate.updateMulti(query, new Update().set("revokedAt", Instant.now()), RefreshToken.class);
	}

	private AuthApiException invalidRefreshToken() {
		return new AuthApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
				"The refresh token is invalid or expired.");
	}
}
