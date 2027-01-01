package com.glowbook.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;

import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;

class MongoRateLimitServiceTests {
	@Test
	void rejectsRequestsAfterSharedMongoBucketExceedsLimit() {
		MongoTemplate mongoTemplate = mock(MongoTemplate.class);
		AuthRateLimitBucket bucket = new AuthRateLimitBucket();
		bucket.setCount(4);
		when(mongoTemplate.findAndModify(
				any(Query.class),
				any(Update.class),
				any(FindAndModifyOptions.class),
				eq(AuthRateLimitBucket.class)))
				.thenReturn(bucket);
		MongoRateLimitService service = new MongoRateLimitService(
				mongoTemplate,
				new SecretKeySpec(new byte[32], "HmacSHA256"));

		ApiException exception = assertThrows(ApiException.class,
				() -> service.check("login", "user@example.com", 3, Duration.ofMinutes(5)));

		assertEquals(HttpStatus.TOO_MANY_REQUESTS, exception.getStatus());
		assertEquals("RATE_LIMITED", exception.getCode());
	}
}
