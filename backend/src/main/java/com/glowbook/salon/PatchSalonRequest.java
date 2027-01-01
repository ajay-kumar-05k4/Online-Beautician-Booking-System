package com.glowbook.salon;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PatchSalonRequest(
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(min = 2, max = 120) String name,
		@Size(max = 2000) String description,
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(max = 500) String address,
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(max = 100) String timezone,
		@Email @Size(max = 254) String contactEmail) {
}
