package com.glowbook.booking;

import java.time.Instant;

import jakarta.validation.constraints.NotNull;

public record RescheduleBookingRequest(@NotNull Instant startAt) {
}
