package com.glowbook.user;

import jakarta.validation.constraints.NotNull;

public record UpdateUserRoleRequest(
		@NotNull UserRole role,
		boolean enabled) {
}
