package com.glowbook.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResetPasswordRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(min = 32, max = 128) String token,
		@NotBlank @Size(min = 12, max = 128) String newPassword) {
}
