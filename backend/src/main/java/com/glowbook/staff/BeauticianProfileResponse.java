package com.glowbook.staff;

import java.time.Instant;
import java.util.List;

public record BeauticianProfileResponse(
		String id,
		String salonId,
		String displayName,
		String biography,
		List<String> specialties,
		List<String> serviceIds,
		int yearsExperience,
		boolean active,
		Instant createdAt,
		Instant updatedAt) {

	public static BeauticianProfileResponse from(BeauticianProfile profile) {
		return new BeauticianProfileResponse(profile.getId(), profile.getSalonId(),
				profile.getDisplayName(), profile.getBiography(), profile.getSpecialties(),
				profile.getServiceIds(), profile.getYearsExperience(), profile.isActive(),
				profile.getCreatedAt(), profile.getUpdatedAt());
	}
}
