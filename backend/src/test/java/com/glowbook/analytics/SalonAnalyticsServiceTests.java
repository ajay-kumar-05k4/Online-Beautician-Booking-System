package com.glowbook.analytics;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.time.LocalDate;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.booking.BookingRepository;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;

class SalonAnalyticsServiceTests {
	@Test
	void convertsDateRangeUsingSalonTimezoneAndReportsAppointmentCounts() {
		BookingRepository bookings = mock(BookingRepository.class);
		SalonManagementService salons = mock(SalonManagementService.class);
		Salon salon = new Salon();
		salon.setTimezone("Asia/Kolkata");
		when(salons.requireManagementAccess("salon-1", "owner-1", false)).thenReturn(salon);
		when(bookings.countBySalonIdAndStartAtGreaterThanEqualAndStartAtLessThan(
				eq("salon-1"), any(Instant.class), any(Instant.class))).thenReturn(4L);
		when(bookings.countBySalonIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
				eq("salon-1"), any(), any(Instant.class), any(Instant.class))).thenReturn(2L);
		SalonAnalyticsService service = new SalonAnalyticsService(bookings, salons);
		LocalDate date = LocalDate.of(2026, 3, 5);

		SalonAnalyticsResponse response = service.summarize(
				"salon-1", "owner-1", false, date, date);

		assertEquals(4, response.totalAppointments());
		assertEquals(2, response.completed());
		verify(bookings).countBySalonIdAndStartAtGreaterThanEqualAndStartAtLessThan(
				"salon-1", Instant.parse("2026-03-04T18:30:00Z"),
				Instant.parse("2026-03-05T18:30:00Z"));
	}

	@Test
	void rejectsDateRangesLongerThanOneYear() {
		SalonManagementService salons = mock(SalonManagementService.class);
		Salon salon = new Salon();
		salon.setTimezone("UTC");
		when(salons.requireManagementAccess("salon-1", "owner-1", false)).thenReturn(salon);
		SalonAnalyticsService service = new SalonAnalyticsService(mock(BookingRepository.class), salons);

		ApiException exception = assertThrows(ApiException.class, () -> service.summarize(
				"salon-1", "owner-1", false,
				LocalDate.of(2025, 1, 1), LocalDate.of(2026, 1, 3)));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
		assertEquals("INVALID_ANALYTICS_RANGE", exception.getCode());
	}
}
