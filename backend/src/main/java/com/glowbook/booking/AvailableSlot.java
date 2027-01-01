package com.glowbook.booking;

import java.time.Instant;

public record AvailableSlot(
		String beauticianProfileId,
		String beauticianName,
		Instant startAt,
		Instant endAt) {
}
