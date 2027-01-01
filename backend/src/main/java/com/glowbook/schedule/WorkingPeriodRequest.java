package com.glowbook.schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record WorkingPeriodRequest(
		@NotNull DayOfWeek dayOfWeek,
		@NotNull LocalTime start,
		@NotNull LocalTime end) {

	public WorkingPeriod toPeriod() {
		return new WorkingPeriod(dayOfWeek, start, end);
	}
}
