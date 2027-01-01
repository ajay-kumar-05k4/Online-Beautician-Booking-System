package com.glowbook.analytics;

public record PlatformAnalyticsResponse(
		long users,
		long salons,
		long bookings,
		long payments) {}
