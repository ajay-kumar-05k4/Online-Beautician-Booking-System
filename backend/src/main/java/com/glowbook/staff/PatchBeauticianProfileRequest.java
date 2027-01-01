package com.glowbook.staff;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PatchBeauticianProfileRequest(
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(min = 2, max = 100) String displayName,
		@Size(max = 2000) String biography,
		@Size(max = 20) List<@Size(max = 60) String> specialties,
		@Size(min = 1, max = 50) List<String> serviceIds,
		@Min(0) @Max(80) Integer yearsExperience,
		Boolean active) {
}
