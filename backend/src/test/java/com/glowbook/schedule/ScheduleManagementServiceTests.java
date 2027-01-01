package com.glowbook.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

import java.time.DayOfWeek;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.staff.BeauticianProfileService;

class ScheduleManagementServiceTests {
	@Test
	void rejectsOverlappingWorkingPeriods() {
		WeeklyScheduleRepository weeklyRepository = mock(WeeklyScheduleRepository.class);
		ScheduleOverrideRepository overrideRepository = mock(ScheduleOverrideRepository.class);
		BeauticianProfileService profileService = mock(BeauticianProfileService.class);
		ScheduleManagementService service = new ScheduleManagementService(
				weeklyRepository, overrideRepository, profileService,
				mock(SalonManagementService.class));

		ApiException exception = assertThrows(ApiException.class, () -> service.replaceWeekly(
				"profile-1",
				"user-1",
				false,
				new WeeklyScheduleRequest(java.util.List.of(
						new WorkingPeriodRequest(DayOfWeek.MONDAY,
								LocalTime.of(9, 0), LocalTime.of(12, 0)),
						new WorkingPeriodRequest(DayOfWeek.MONDAY,
								LocalTime.of(11, 0), LocalTime.of(13, 0))))));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
		assertEquals("INVALID_WORKING_PERIODS", exception.getCode());
		verifyNoInteractions(weeklyRepository, overrideRepository);
	}
}
