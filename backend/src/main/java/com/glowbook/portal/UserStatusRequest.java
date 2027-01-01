package com.glowbook.portal;

import com.glowbook.user.UserStatus;

import jakarta.validation.constraints.NotNull;

public record UserStatusRequest(@NotNull UserStatus status) {
}
