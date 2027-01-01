package com.glowbook.schedule;

import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record LocalTimePeriodRequest(
		@NotNull LocalTime start,
		@NotNull LocalTime end) {
}
