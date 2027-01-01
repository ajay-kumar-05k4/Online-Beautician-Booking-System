package com.glowbook.schedule;

import java.time.DayOfWeek;
import java.time.LocalTime;

public record WorkingPeriod(DayOfWeek dayOfWeek, LocalTime start, LocalTime end) {
}
