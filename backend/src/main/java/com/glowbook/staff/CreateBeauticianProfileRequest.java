package com.glowbook.staff;

import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBeauticianProfileRequest(
		@NotBlank String userId,
		@NotBlank @Size(min = 2, max = 100) String displayName,
		@Size(max = 2000) String biography,
		@NotNull @Size(max = 20) List<@NotBlank @Size(max = 60) String> specialties,
		@NotNull @Size(min = 1, max = 50) List<@NotBlank String> serviceIds,
		@Min(0) @Max(80) int yearsExperience) {
}
