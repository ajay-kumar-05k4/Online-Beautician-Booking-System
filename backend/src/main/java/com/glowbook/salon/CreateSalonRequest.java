package com.glowbook.salon;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateSalonRequest(
		@NotBlank String ownerUserId,
		@NotBlank @Size(min = 2, max = 120) String name,
		@Size(max = 2000) String description,
		@NotBlank @Size(max = 500) String address,
		@NotBlank @Size(max = 100) String timezone,
		@Email @Size(max = 254) String contactEmail) {
}
