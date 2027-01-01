package com.glowbook.schedule;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record WeeklyScheduleRequest(
		@NotNull @Size(max = 100) List<@Valid WorkingPeriodRequest> periods) {
}
