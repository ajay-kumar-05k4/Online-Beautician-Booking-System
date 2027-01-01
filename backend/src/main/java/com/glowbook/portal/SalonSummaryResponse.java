package com.glowbook.portal;

import java.math.BigDecimal;
import java.util.List;

public record SalonSummaryResponse(
		String id,
		String name,
		String description,
		String address,
		String timezone,
		double averageRating,
		int reviewCount,
		BigDecimal minPrice,
		BigDecimal maxPrice,
		String currency,
		List<String> categories,
		int staffCount) {
}
