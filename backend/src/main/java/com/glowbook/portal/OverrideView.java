package com.glowbook.portal;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public record OverrideView(LocalDate date, boolean closed, List<PeriodView> periods) {

	public record PeriodView(LocalTime start, LocalTime end) {
	}
}
