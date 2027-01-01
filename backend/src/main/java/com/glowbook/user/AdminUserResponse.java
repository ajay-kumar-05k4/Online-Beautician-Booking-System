package com.glowbook.user;

import java.util.Set;

public record AdminUserResponse(String userId, Set<UserRole> roles) {
	public static AdminUserResponse from(UserAccount user) {
		return new AdminUserResponse(user.getId(), Set.copyOf(user.getRoles()));
	}
}
