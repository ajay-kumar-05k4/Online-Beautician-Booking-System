package com.glowbook.booking;

import java.time.Instant;

public record BookingInterval(
		String bookingId,
		Instant startAt,
		Instant endAt,
		Instant createdAt) {
}
