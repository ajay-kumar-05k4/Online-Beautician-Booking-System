package com.glowbook.waitlist;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.booking.Booking;
import com.glowbook.common.exception.ApiException;
import com.glowbook.notification.NotificationOutboxService;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonRepository;
import com.glowbook.servicecatalog.SalonServiceItem;
import com.glowbook.servicecatalog.ServiceCatalogRepository;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileService;

@Service
public class WaitlistService {
	private final WaitlistRepository waitlistRepository;
	private final ServiceCatalogService catalogService;
	private final SalonManagementService salonService;
	private final SalonRepository salonRepository;
	private final ServiceCatalogRepository serviceRepository;
	private final BeauticianProfileService profileService;
	private final NotificationOutboxService notificationService;

	public WaitlistService(
			WaitlistRepository waitlistRepository,
			ServiceCatalogService catalogService,
			SalonManagementService salonService,
			SalonRepository salonRepository,
			ServiceCatalogRepository serviceRepository,
			BeauticianProfileService profileService,
			NotificationOutboxService notificationService) {
		this.waitlistRepository = waitlistRepository;
		this.catalogService = catalogService;
		this.salonService = salonService;
		this.salonRepository = salonRepository;
		this.serviceRepository = serviceRepository;
		this.profileService = profileService;
		this.notificationService = notificationService;
	}

	public WaitlistResponse join(String customerId, JoinWaitlistRequest request) {
		ServiceResponse service = catalogService.getActive(request.serviceId());
		Salon salon = salonService.requireActive(request.salonId());
		if (!service.salonId().equals(salon.getId())) {
			throw invalidWaitlistRequest();
		}
		if (request.beauticianProfileId() != null) {
			BeauticianProfile profile =
					profileService.requireActiveProfile(request.beauticianProfileId());
			if (!profile.getSalonId().equals(salon.getId())
					|| !profile.getServiceIds().contains(service.id())) {
				throw invalidWaitlistRequest();
			}
		}
		LocalDate today = LocalDate.now(ZoneId.of(salon.getTimezone()));
		if (request.date().isBefore(today) || request.date().isAfter(today.plusDays(60))) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WAITLIST_DATE",
					"Waitlist dates must be today or within the next 60 days.");
		}
		Instant now = Instant.now();
		WaitlistEntry entry = new WaitlistEntry();
		entry.setId(UUID.randomUUID().toString());
		entry.setCustomerId(customerId);
		entry.setSalonId(salon.getId());
		entry.setServiceId(service.id());
		entry.setProfileId(request.beauticianProfileId());
		entry.setDate(request.date());
		entry.setStatus(WaitlistStatus.WAITING);
		entry.setCreatedAt(now);
		entry.setUpdatedAt(now);
		try {
			return WaitlistResponse.from(waitlistRepository.insert(entry));
		} catch (DuplicateKeyException exception) {
			WaitlistEntry previous = waitlistRepository
					.findByCustomerIdAndServiceIdAndDateAndProfileId(
							customerId, service.id(), request.date(), request.beauticianProfileId())
					.orElse(null);
			if (previous != null && previous.getStatus() == WaitlistStatus.CANCELLED) {
				previous.setStatus(WaitlistStatus.WAITING);
				previous.setUpdatedAt(Instant.now());
				return WaitlistResponse.from(waitlistRepository.save(previous));
			}
			throw new ApiException(HttpStatus.CONFLICT, "WAITLIST_ENTRY_EXISTS",
					"You are already on the waitlist for this service and date.");
		}
	}

	public Page<WaitlistResponse> list(String customerId, Pageable pageable) {
		return waitlistRepository.findByCustomerIdOrderByCreatedAtDesc(customerId, pageable)
				.map(WaitlistResponse::from);
	}

	public WaitlistResponse cancel(String entryId, String customerId) {
		WaitlistEntry entry = waitlistRepository.findById(entryId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
						"WAITLIST_ENTRY_NOT_FOUND", "The waitlist entry was not found."));
		if (!entry.getCustomerId().equals(customerId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "WAITLIST_ACCESS_DENIED",
					"You are not allowed to update this waitlist entry.");
		}
		if (entry.getStatus() != WaitlistStatus.CANCELLED) {
			entry.setStatus(WaitlistStatus.CANCELLED);
			entry.setUpdatedAt(Instant.now());
			entry = waitlistRepository.save(entry);
		}
		return WaitlistResponse.from(entry);
	}

	public void notifySlotReleased(Booking booking, Instant releasedStartAt) {
		Salon salon = salonRepository.findById(booking.getSalonId()).orElseThrow(() ->
				new ApiException(HttpStatus.NOT_FOUND, "SALON_NOT_FOUND", "The salon was not found."));
		SalonServiceItem service = serviceRepository.findById(booking.getServiceId()).orElseThrow(() ->
				new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "The service was not found."));
		ZoneId zone = ZoneId.of(salon.getTimezone());
		LocalDate date = releasedStartAt.atZone(zone).toLocalDate();
		List<WaitlistEntry> waiting = waitlistRepository.findByServiceIdAndDateAndStatus(
				booking.getServiceId(), date, WaitlistStatus.WAITING);
		String time = releasedStartAt.atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"));
		for (WaitlistEntry entry : waiting) {
			if (entry.getProfileId() != null && !entry.getProfileId().equals(booking.getProfileId())) {
				continue;
			}
			boolean queued = notificationService.enqueue(entry.getCustomerId(),
					"waitlist-slot:" + booking.getBookingId() + ":" + entry.getId(),
					"An appointment slot opened",
					"A " + service.getName() + " slot is available on " + date + " at " + time
							+ ". Book it soon; the slot is not reserved.");
			entry.setStatus(queued ? WaitlistStatus.NOTIFIED : WaitlistStatus.CANCELLED);
			entry.setUpdatedAt(Instant.now());
			waitlistRepository.save(entry);
		}
	}

	private ApiException invalidWaitlistRequest() {
		return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_WAITLIST_REQUEST",
				"The salon, service, and beautician do not match.");
	}
}
