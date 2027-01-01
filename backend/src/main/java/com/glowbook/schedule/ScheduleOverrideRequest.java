package com.glowbook.schedule;

import java.util.List;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ScheduleOverrideRequest(
		boolean closed,
		@NotNull @Size(max = 100) List<@jakarta.validation.Valid LocalTimePeriodRequest> periods) {
}
