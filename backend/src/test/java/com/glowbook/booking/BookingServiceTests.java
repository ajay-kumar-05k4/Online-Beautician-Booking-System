package com.glowbook.booking;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;
import com.glowbook.notification.NotificationOutboxService;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonStatus;
import com.glowbook.schedule.ScheduleManagementService;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileService;
import com.glowbook.waitlist.WaitlistService;

class BookingServiceTests {
	@Test
	void rejectsConcurrentIntervalConflictBeforePersistingBooking() {
		BookingRepository bookingRepository = mock(BookingRepository.class);
		when(bookingRepository.findById(any())).thenReturn(Optional.empty());
		MongoTemplate mongoTemplate = mock(MongoTemplate.class);
		when(mongoTemplate.findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class),
				eq(BookingDayLock.class)))
				.thenThrow(new DuplicateKeyException("concurrent lock"))
				.thenReturn(null);

		ServiceCatalogService catalogService = mock(ServiceCatalogService.class);
		when(catalogService.getActive("service-1")).thenReturn(new ServiceResponse(
				"service-1", "salon-1", "Cut", null, "Hair", 30, 0,
				new BigDecimal("25.00"), "USD", true, Instant.now(), Instant.now()));
		BeauticianProfile profile = new BeauticianProfile();
		profile.setId("profile-1");
		profile.setSalonId("salon-1");
		profile.setServiceIds(List.of("service-1"));
		BeauticianProfileService profileService = mock(BeauticianProfileService.class);
		when(profileService.requireActiveProfile("profile-1")).thenReturn(profile);
		ScheduleManagementService scheduleService = mock(ScheduleManagementService.class);
		when(scheduleService.timezoneForProfile("profile-1")).thenReturn(ZoneId.of("UTC"));
		when(scheduleService.isWithinWorkingPeriod(
				eq("profile-1"), any(), any(), any())).thenReturn(true);
		Salon salon = new Salon();
		salon.setId("salon-1");
		salon.setStatus(SalonStatus.ACTIVE);
		SalonManagementService salonService = mock(SalonManagementService.class);
		when(salonService.requireActive("salon-1")).thenReturn(salon);

		BookingService service = new BookingService(
				bookingRepository, mongoTemplate, catalogService, profileService,
				scheduleService, salonService,
				mock(NotificationOutboxService.class), mock(WaitlistService.class));
		Instant startAt = Instant.now().plusSeconds(2 * 24 * 60 * 60L)
				.atZone(ZoneId.of("UTC")).withHour(10).withMinute(0).withSecond(0).withNano(0)
				.toInstant();

		ApiException exception = assertThrows(ApiException.class, () -> service.create(
				"customer-1", "request-key",
				new CreateBookingRequest("salon-1", "service-1", "profile-1", startAt)));

		assertEquals(HttpStatus.CONFLICT, exception.getStatus());
		assertEquals("BOOKING_TIME_UNAVAILABLE", exception.getCode());
		verify(bookingRepository, never()).save(any());
	}
}
