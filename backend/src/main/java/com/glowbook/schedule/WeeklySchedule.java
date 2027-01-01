package com.glowbook.schedule;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document("staff_weekly_schedules")
public class WeeklySchedule {
	@Id
	private String profileId;
	private List<WorkingPeriod> periods;
	private Instant updatedAt;

	public String getProfileId() {
		return profileId;
	}

	public void setProfileId(String profileId) {
		this.profileId = profileId;
	}

	public List<WorkingPeriod> getPeriods() {
		return periods;
	}

	public void setPeriods(List<WorkingPeriod> periods) {
		this.periods = periods;
	}

	public Instant getUpdatedAt() {
		return updatedAt;
	}

	public void setUpdatedAt(Instant updatedAt) {
		this.updatedAt = updatedAt;
	}
}
