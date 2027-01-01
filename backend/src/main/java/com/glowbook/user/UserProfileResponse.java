package com.glowbook.user;

import java.time.Instant;
import java.util.Set;

public record UserProfileResponse(
		String id,
		String name,
		String email,
		Set<UserRole> roles,
		UserStatus status,
		Instant createdAt) {

	public static UserProfileResponse from(UserAccount account) {
		return new UserProfileResponse(
				account.getId(),
				account.getName(),
				account.getEmail(),
				Set.copyOf(account.getRoles()),
				account.getStatus(),
				account.getCreatedAt());
	}
}
