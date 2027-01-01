package com.glowbook.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.glowbook.schedule.ScheduleManagementService;
import com.glowbook.schedule.WorkingPeriod;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileRepository;

class AvailabilityServiceTests {
	@Test
	void removesSlotsThatOverlapConfirmedBookings() {
		LocalDate date = LocalDate.now(ZoneId.of("UTC")).plusDays(2);
		Instant bookedStart = date.atTime(10, 0).atZone(ZoneId.of("UTC")).toInstant();
		Booking existing = new Booking();
		existing.setStartAt(bookedStart);
		existing.setEndAt(bookedStart.plusSeconds(30 * 60L));

		ServiceCatalogService catalogService = mock(ServiceCatalogService.class);
		when(catalogService.getActive("service-1")).thenReturn(new ServiceResponse(
				"service-1", "salon-1", "Cut", null, "Hair", 30, 0,
				new BigDecimal("25.00"), "USD", true, Instant.now(), Instant.now()));
		BeauticianProfile profile = new BeauticianProfile();
		profile.setId("profile-1");
		profile.setDisplayName("Stylist");
		profile.setServiceIds(List.of("service-1"));
		BeauticianProfileRepository profileRepository = mock(BeauticianProfileRepository.class);
		when(profileRepository.findAllBySalonIdAndActiveTrue("salon-1")).thenReturn(List.of(profile));
		ScheduleManagementService scheduleService = mock(ScheduleManagementService.class);
		when(scheduleService.timezoneForProfile("profile-1")).thenReturn(ZoneId.of("UTC"));
		when(scheduleService.workingPeriods("profile-1", date)).thenReturn(List.of(
				new WorkingPeriod(date.getDayOfWeek(), LocalTime.of(10, 0), LocalTime.of(11, 0))));
		BookingRepository bookingRepository = mock(BookingRepository.class);
		when(bookingRepository.findByProfileIdAndStatusAndStartAtLessThanAndEndAtGreaterThan(
				org.mockito.ArgumentMatchers.eq("profile-1"),
				org.mockito.ArgumentMatchers.eq(BookingStatus.CONFIRMED),
				org.mockito.ArgumentMatchers.any(Instant.class),
				org.mockito.ArgumentMatchers.any(Instant.class)))
				.thenReturn(List.of(existing));

		Salon salon = new Salon();
		salon.setTimezone("UTC");
		SalonManagementService salonManagementService = mock(SalonManagementService.class);
		when(salonManagementService.requireActive("salon-1")).thenReturn(salon);
		AvailabilityService service = new AvailabilityService(
				catalogService, profileRepository, scheduleService, bookingRepository,
				salonManagementService);

		List<AvailableSlot> slots = service.findSlots("service-1", date);

		assertEquals(1, slots.size());
		assertEquals(date.atTime(10, 30).atZone(ZoneId.of("UTC")).toInstant(), slots.get(0).startAt());
	}
}
