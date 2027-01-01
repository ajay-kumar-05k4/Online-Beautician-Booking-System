package com.glowbook.salon;

import java.time.Instant;

public record SalonResponse(
		String id,
		String name,
		String description,
		String address,
		String timezone,
		String contactEmail,
		SalonStatus status,
		Instant createdAt,
		Instant updatedAt) {

	public static SalonResponse from(Salon salon) {
		return new SalonResponse(salon.getId(), salon.getName(), salon.getDescription(),
				salon.getAddress(), salon.getTimezone(), salon.getContactEmail(),
				salon.getStatus(), salon.getCreatedAt(), salon.getUpdatedAt());
	}
}
