package com.glowbook.servicecatalog;

import java.math.BigDecimal;
import java.time.Instant;

public record ServiceResponse(
		String id,
		String salonId,
		String name,
		String description,
		String category,
		int durationMinutes,
		int bufferMinutes,
		BigDecimal price,
		String currency,
		boolean active,
		Instant createdAt,
		Instant updatedAt) {

	public static ServiceResponse from(SalonServiceItem item) {
		return new ServiceResponse(item.getId(), item.getSalonId(), item.getName(),
				item.getDescription(), item.getCategory(), item.getDurationMinutes(),
				item.getBufferMinutes(), item.getPrice(), item.getCurrency(),
				item.isActive(), item.getCreatedAt(), item.getUpdatedAt());
	}
}
