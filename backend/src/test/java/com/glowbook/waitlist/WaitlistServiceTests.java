package com.glowbook.waitlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;

import com.glowbook.booking.Booking;
import com.glowbook.notification.NotificationOutboxService;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonRepository;
import com.glowbook.servicecatalog.SalonServiceItem;
import com.glowbook.servicecatalog.ServiceCatalogRepository;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfileService;

class WaitlistServiceTests {
	@Test
	void joinsValidatedSalonServiceAndDate() {
		WaitlistRepository waitlistRepository = mock(WaitlistRepository.class);
		ServiceCatalogService catalogService = mock(ServiceCatalogService.class);
		SalonManagementService salonService = mock(SalonManagementService.class);
		Salon salon = salon();
		when(salonService.requireActive("salon-1")).thenReturn(salon);
		when(catalogService.getActive("service-1")).thenReturn(service());
		when(waitlistRepository.insert(any(WaitlistEntry.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		WaitlistService service = new WaitlistService(
				waitlistRepository, catalogService, salonService, mock(SalonRepository.class),
				mock(ServiceCatalogRepository.class), mock(BeauticianProfileService.class),
				mock(NotificationOutboxService.class));

		WaitlistResponse response = service.join("customer-1",
				new JoinWaitlistRequest("salon-1", "service-1", null,
						LocalDate.now().plusDays(2)));

		assertEquals("salon-1", response.salonId());
		assertEquals("service-1", response.serviceId());
		assertEquals(WaitlistStatus.WAITING, response.status());
	}

	@Test
	void notifiesMatchingWaitersWhenBookingSlotIsReleased() {
		WaitlistRepository waitlistRepository = mock(WaitlistRepository.class);
		NotificationOutboxService notificationService = mock(NotificationOutboxService.class);
		WaitlistEntry entry = new WaitlistEntry();
		entry.setId("entry-1");
		entry.setCustomerId("customer-2");
		entry.setServiceId("service-1");
		entry.setStatus(WaitlistStatus.WAITING);
		LocalDate date = LocalDate.now().plusDays(3);
		Booking booking = new Booking();
		booking.setBookingId("booking-1");
		booking.setSalonId("salon-1");
		booking.setServiceId("service-1");
		booking.setProfileId("profile-1");
		Instant released = date.atTime(11, 0).atZone(java.time.ZoneId.of("Asia/Kolkata")).toInstant();
		when(waitlistRepository.findByServiceIdAndDateAndStatus(
				"service-1", date, WaitlistStatus.WAITING)).thenReturn(List.of(entry));
		SalonRepository salonRepository = mock(SalonRepository.class);
		when(salonRepository.findById("salon-1")).thenReturn(Optional.of(salon()));
		ServiceCatalogRepository serviceRepository = mock(ServiceCatalogRepository.class);
		SalonServiceItem item = new SalonServiceItem();
		item.setName("Haircut");
		when(serviceRepository.findById("service-1")).thenReturn(Optional.of(item));
		when(notificationService.enqueue(anyString(), anyString(), anyString(), anyString()))
				.thenReturn(true);
		when(waitlistRepository.save(any(WaitlistEntry.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		WaitlistService service = new WaitlistService(
				waitlistRepository, mock(ServiceCatalogService.class), mock(SalonManagementService.class),
				salonRepository, serviceRepository, mock(BeauticianProfileService.class), notificationService);

		service.notifySlotReleased(booking, released);

		assertEquals(WaitlistStatus.NOTIFIED, entry.getStatus());
		verify(notificationService).enqueue(
				eq("customer-2"), eq("waitlist-slot:booking-1:entry-1"),
				eq("An appointment slot opened"), any(String.class));
	}

	private Salon salon() {
		Salon salon = new Salon();
		salon.setId("salon-1");
		salon.setTimezone("Asia/Kolkata");
		return salon;
	}

	private ServiceResponse service() {
		return new ServiceResponse("service-1", "salon-1", "Haircut", null, "Hair",
				30, 0, new BigDecimal("25.00"), "INR", true, Instant.now(), Instant.now());
	}
}
