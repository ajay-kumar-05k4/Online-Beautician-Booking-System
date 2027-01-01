package com.glowbook.auth;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.SecretKey;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;

@Service
public class MongoRateLimitService {
	private final MongoTemplate mongoTemplate;
	private final SecretKey key;

	public MongoRateLimitService(MongoTemplate mongoTemplate, SecretKey jwtSigningKey) {
		this.mongoTemplate = mongoTemplate;
		this.key = jwtSigningKey;
	}

	public void check(String action, String subject, long limit, Duration window) {
		if (limit < 1 || window.isNegative() || window.getSeconds() < 1) {
			throw new IllegalArgumentException("Rate limit and window must be positive.");
		}

		long nowSeconds = Instant.now().getEpochSecond();
		long windowSeconds = window.getSeconds();
		long bucketNumber = nowSeconds / windowSeconds;
		Instant expiresAt = Instant.ofEpochSecond((bucketNumber + 1) * windowSeconds);
		String bucketId = digest(action + ":" + subject + ":" + bucketNumber);

		Query query = Query.query(Criteria.where("_id").is(bucketId));
		Update update = new Update()
				.inc("count", 1)
				.setOnInsert("expiresAt", expiresAt);
		FindAndModifyOptions options = FindAndModifyOptions.options()
				.upsert(true)
				.returnNew(true);
		AuthRateLimitBucket bucket;
		try {
			bucket = mongoTemplate.findAndModify(query, update, options, AuthRateLimitBucket.class);
		} catch (DuplicateKeyException concurrentUpsert) {
			bucket = mongoTemplate.findAndModify(
					query, update, FindAndModifyOptions.options().returnNew(true), AuthRateLimitBucket.class);
			if (bucket == null) {
				throw concurrentUpsert;
			}
		}

		if (bucket == null) {
			throw new IllegalStateException("MongoDB did not return the updated rate-limit bucket.");
		}
		if (bucket.getCount() > limit) {
			throw new ApiException(HttpStatus.TOO_MANY_REQUESTS, "RATE_LIMITED",
					"Too many requests. Please try again later.");
		}
	}

	private String digest(String value) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(key);
			return Base64.getUrlEncoder().withoutPadding()
					.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
		} catch (java.security.GeneralSecurityException exception) {
			throw new IllegalStateException("Unable to create a rate-limit key.", exception);
		}
	}
}
