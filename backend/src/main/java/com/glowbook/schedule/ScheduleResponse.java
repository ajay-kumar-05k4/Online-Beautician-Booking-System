package com.glowbook.schedule;

import java.time.Instant;
import java.util.List;

public record ScheduleResponse(String profileId, List<WorkingPeriod> periods, Instant updatedAt) {
	public static ScheduleResponse from(WeeklySchedule schedule) {
		return new ScheduleResponse(schedule.getProfileId(), schedule.getPeriods(), schedule.getUpdatedAt());
	}
}
