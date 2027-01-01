package com.glowbook.schedule;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileService;

@Service
public class ScheduleManagementService {
	private final WeeklyScheduleRepository weeklyRepository;
	private final ScheduleOverrideRepository overrideRepository;
	private final BeauticianProfileService profileService;
	private final SalonManagementService salonService;

	public ScheduleManagementService(
			WeeklyScheduleRepository weeklyRepository,
			ScheduleOverrideRepository overrideRepository,
			BeauticianProfileService profileService,
			SalonManagementService salonService) {
		this.weeklyRepository = weeklyRepository;
		this.overrideRepository = overrideRepository;
		this.profileService = profileService;
		this.salonService = salonService;
	}

	public ScheduleResponse getWeekly(String profileId, String actorId, boolean platformAdmin) {
		profileService.requireScheduleManagementAccess(profileId, actorId, platformAdmin);
		return weeklyRepository.findById(profileId)
				.map(ScheduleResponse::from)
				.orElseGet(() -> new ScheduleResponse(profileId, List.of(), null));
	}

	public ScheduleResponse replaceWeekly(
			String profileId,
			String actorId,
			boolean platformAdmin,
			WeeklyScheduleRequest request) {
		profileService.requireScheduleManagementAccess(profileId, actorId, platformAdmin);
		List<WorkingPeriod> periods = request.periods().stream()
				.map(periodRequest -> periodRequest.toPeriod())
				.toList();
		validatePeriods(periods);
		WeeklySchedule schedule = new WeeklySchedule();
		schedule.setProfileId(profileId);
		schedule.setPeriods(periods);
		schedule.setUpdatedAt(Instant.now());
		return ScheduleResponse.from(weeklyRepository.save(schedule));
	}

	public ScheduleOverride putOverride(
			String profileId,
			String actorId,
			boolean platformAdmin,
			LocalDate date,
			ScheduleOverrideRequest request) {
		BeauticianProfile profile =
				profileService.requireScheduleManagementAccess(profileId, actorId, platformAdmin);
		Salon salon = salonService.requireActive(profile.getSalonId());
		ZoneId zone = ZoneId.of(salon.getTimezone());
		if (date.isBefore(LocalDate.now(zone))) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "PAST_SCHEDULE_DATE",
					"Schedule overrides cannot be set for a past date.");
		}
		if (request.closed() && !request.periods().isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SCHEDULE_OVERRIDE",
					"A closed-day override cannot include working periods.");
		}
		if (!request.closed() && request.periods().isEmpty()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SCHEDULE_OVERRIDE",
					"An open-day override must include at least one working period.");
		}

		List<WorkingPeriod> periods = request.periods().stream()
				.map(period -> new WorkingPeriod(date.getDayOfWeek(), period.start(), period.end()))
				.toList();
		validatePeriods(periods);
		ScheduleOverride override = new ScheduleOverride();
		override.setId(overrideId(profileId, date));
		override.setProfileId(profileId);
		override.setDate(date);
		override.setClosed(request.closed());
		override.setPeriods(periods);
		override.setUpdatedAt(Instant.now());
		return overrideRepository.save(override);
	}

	public void deleteOverride(
			String profileId,
			String actorId,
			boolean platformAdmin,
			LocalDate date) {
		profileService.requireScheduleManagementAccess(profileId, actorId, platformAdmin);
		overrideRepository.deleteById(overrideId(profileId, date));
	}

	public ZoneId timezoneForProfile(String profileId) {
		BeauticianProfile profile = profileService.requireActiveProfile(profileId);
		return ZoneId.of(salonService.requireActive(profile.getSalonId()).getTimezone());
	}

	public List<WorkingPeriod> workingPeriods(String profileId, LocalDate date) {
		profileService.requireActiveProfile(profileId);
		var override = overrideRepository.findByProfileIdAndDate(profileId, date);
		if (override.isPresent()) {
			return override.get().isClosed() ? List.of() : override.get().getPeriods();
		}
		return weeklyRepository.findById(profileId)
				.map(schedule -> schedule.getPeriods())
				.orElseGet(List::of)
				.stream()
				.filter(period -> period.dayOfWeek() == date.getDayOfWeek())
				.toList();
	}

	public boolean isWithinWorkingPeriod(
			String profileId,
			LocalDate date,
			LocalTime start,
			LocalTime end) {
		return workingPeriods(profileId, date).stream().anyMatch(period ->
				!start.isBefore(period.start()) && !end.isAfter(period.end()));
	}

	private void validatePeriods(List<WorkingPeriod> periods) {
		Map<java.time.DayOfWeek, List<WorkingPeriod>> byDay = periods.stream()
				.collect(Collectors.groupingBy(period -> period.dayOfWeek()));
		for (List<WorkingPeriod> dayPeriods : byDay.values()) {
			List<WorkingPeriod> sorted = new ArrayList<>(dayPeriods);
			sorted.sort(Comparator.comparing(period -> period.start()));
			for (int index = 0; index < sorted.size(); index++) {
				WorkingPeriod period = sorted.get(index);
				if (!period.start().isBefore(period.end())) {
					throw invalidPeriods();
				}
				if (index > 0 && sorted.get(index - 1).end().isAfter(period.start())) {
					throw invalidPeriods();
				}
			}
		}
	}

	private String overrideId(String profileId, LocalDate date) {
		return profileId + ":" + date;
	}

	private ApiException invalidPeriods() {
		return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WORKING_PERIODS",
				"Working periods must have a positive duration and must not overlap.");
	}
}
