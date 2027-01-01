package com.glowbook.analytics;

import java.time.LocalDate;

public record SalonAnalyticsResponse(
		String salonId,
		LocalDate from,
		LocalDate to,
		long totalAppointments,
		long confirmed,
		long inProgress,
		long completed,
		long cancelled,
		long noShows) {}
