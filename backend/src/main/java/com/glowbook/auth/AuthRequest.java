package com.glowbook.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Login payload. The 12-character rule applies when a password is chosen (register / reset), not when it is checked. */
public record AuthRequest(
		@NotBlank @Email @Size(max = 254) String email,
		@NotBlank @Size(max = 128) String password) {
}
