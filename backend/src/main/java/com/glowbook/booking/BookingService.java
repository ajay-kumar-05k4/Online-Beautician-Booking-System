package com.glowbook.booking;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.notification.NotificationOutboxService;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.schedule.ScheduleManagementService;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileService;
import com.glowbook.waitlist.WaitlistService;

@Service
public class BookingService {
	private final BookingRepository bookingRepository;
	private final MongoTemplate mongoTemplate;
	private final ServiceCatalogService catalogService;
	private final BeauticianProfileService profileService;
	private final ScheduleManagementService scheduleService;
	private final SalonManagementService salonService;
	private final NotificationOutboxService notificationService;
	private final WaitlistService waitlistService;

	public BookingService(
			BookingRepository bookingRepository,
			MongoTemplate mongoTemplate,
			ServiceCatalogService catalogService,
			BeauticianProfileService profileService,
			ScheduleManagementService scheduleService,
			SalonManagementService salonService,
			NotificationOutboxService notificationService,
			WaitlistService waitlistService) {
		this.bookingRepository = bookingRepository;
		this.mongoTemplate = mongoTemplate;
		this.catalogService = catalogService;
		this.profileService = profileService;
		this.scheduleService = scheduleService;
		this.salonService = salonService;
		this.notificationService = notificationService;
		this.waitlistService = waitlistService;
	}

	public BookingResponse create(String customerId, String idempotencyKey, CreateBookingRequest request) {
		String idempotencyHash = sha256(customerId + ":" + idempotencyKey);
		var existing = bookingRepository.findById(idempotencyHash);
		if (existing.isPresent()) {
			BookingResponse response = replayOrConflict(existing.get(), request);
			notifyCustomer(existing.get(), "booking-confirmed", "Booking confirmed",
					"Your booking is confirmed for " + existing.get().getStartAt() + ".");
			return response;
		}

		ServiceResponse service = catalogService.getActive(request.serviceId());
		if (request.serviceLocation() == ServiceLocation.HOME
				&& (request.homeAddress() == null || request.homeAddress().trim().length() < 5)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "HOME_ADDRESS_REQUIRED",
					"A home address is required for at-home service.");
		}
		BeauticianProfile profile = profileService.requireActiveProfile(request.beauticianProfileId());
		Salon salon = salonService.requireActive(request.salonId());
		if (!service.salonId().equals(salon.getId())
				|| !profile.getSalonId().equals(salon.getId())
				|| !profile.getServiceIds().contains(service.id())) {
			throw invalidBooking();
		}

		Instant startAt = request.startAt();
		Instant now = Instant.now();
		ZoneId zone = scheduleService.timezoneForProfile(profile.getId());
		var localStart = startAt.atZone(zone);
		if (!startAt.isAfter(now) || startAt.isAfter(now.plusSeconds(60L * 24 * 60 * 60))
				|| localStart.getMinute() % 15 != 0
				|| localStart.getSecond() != 0 || localStart.getNano() != 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BOOKING_TIME",
					"Booking must start in the future, within 60 days, on a 15-minute boundary.");
		}
		Instant endAt = startAt.plusSeconds((long) (service.durationMinutes() + service.bufferMinutes()) * 60);
		LocalDate localDate = startAt.atZone(zone).toLocalDate();
		if (!endAt.atZone(zone).toLocalDate().equals(localDate)
				|| !scheduleService.isWithinWorkingPeriod(profile.getId(), localDate,
						startAt.atZone(zone).toLocalTime(), endAt.atZone(zone).toLocalTime())) {
			throw new ApiException(HttpStatus.CONFLICT, "OUTSIDE_WORKING_HOURS",
					"The selected time is outside the beautician's working hours.");
		}

		String bookingId = UUID.randomUUID().toString();
		String lockId = profile.getId() + ":" + localDate;
		BookingInterval interval = new BookingInterval(bookingId, startAt, endAt, now);
		acquireInterval(lockId, interval, null);

		Booking booking = new Booking();
		booking.setIdempotencyHash(idempotencyHash);
		booking.setBookingId(bookingId);
		booking.setCustomerId(customerId);
		booking.setSalonId(salon.getId());
		booking.setServiceId(service.id());
		booking.setProfileId(profile.getId());
		booking.setLockId(lockId);
		booking.setStartAt(startAt);
		booking.setEndAt(endAt);
		booking.setPrice(service.price());
		booking.setCurrency(service.currency());
		booking.setStatus(BookingStatus.CONFIRMED);
		booking.setServiceLocation(request.serviceLocation() == null
				? ServiceLocation.SALON : request.serviceLocation());
		booking.setHomeAddress(request.serviceLocation() == ServiceLocation.HOME
				? request.homeAddress().trim() : null);
		booking.setPaymentMethod(request.paymentMethod() == null
				? BookingPaymentMethod.ONLINE : request.paymentMethod());
		booking.setCreatedAt(now);
		booking.setUpdatedAt(now);
		Booking saved;
		try {
			saved = bookingRepository.save(booking);
		} catch (DuplicateKeyException exception) {
			releaseInterval(lockId, bookingId);
			Booking duplicate = bookingRepository.findById(idempotencyHash).orElse(null);
			if (duplicate != null) {
				return replayOrConflict(duplicate, request);
			}
			throw new ApiException(HttpStatus.CONFLICT, "BOOKING_CONFLICT",
					"The selected time could not be reserved.");
		} catch (RuntimeException exception) {
			releaseInterval(lockId, bookingId);
			throw exception;
		}
		notifyCustomer(saved, "booking-confirmed", "Booking confirmed",
				"Your booking is confirmed for " + saved.getStartAt() + ".");
		return BookingResponse.from(saved);
	}

	public List<BookingResponse> listCustomerBookings(String customerId) {
		return bookingRepository.findByCustomerIdOrderByStartAtDesc(
						customerId, org.springframework.data.domain.PageRequest.of(0, 100))
				.map(BookingResponse::from)
				.getContent();
	}

	public org.springframework.data.domain.Page<BookingResponse> listSalonBookings(
			String salonId,
			String actorId,
			boolean platformAdmin,
			org.springframework.data.domain.Pageable pageable) {
		salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		return bookingRepository.findBySalonIdOrderByStartAtDesc(salonId, pageable)
				.map(BookingResponse::from);
	}

	public BookingResponse transitionAppointment(
			String bookingId,
			String actorId,
			boolean platformAdmin,
			BookingStatus nextStatus) {
		Booking booking = bookingRepository.findByBookingId(bookingId)
				.orElseThrow(this::bookingNotFound);
		profileService.requireScheduleManagementAccess(booking.getProfileId(), actorId, platformAdmin);
		if (booking.getStatus() == nextStatus) {
			notifyCustomer(booking, "appointment-" + nextStatus.name().toLowerCase(),
					"Appointment updated", "Your appointment status is now " + nextStatus + ".");
			return BookingResponse.from(booking);
		}
		Instant now = Instant.now();
		boolean allowed = (booking.getStatus() == BookingStatus.CONFIRMED
				&& nextStatus == BookingStatus.IN_PROGRESS
				&& !booking.getStartAt().isAfter(now))
				|| (booking.getStatus() == BookingStatus.CONFIRMED
						&& nextStatus == BookingStatus.NO_SHOW
						&& booking.getStartAt().plusSeconds(15 * 60L).isBefore(now))
				|| (booking.getStatus() == BookingStatus.IN_PROGRESS
						&& nextStatus == BookingStatus.COMPLETED);
		if (!allowed) {
			throw new ApiException(HttpStatus.CONFLICT, "INVALID_APPOINTMENT_TRANSITION",
					"The appointment cannot transition to the requested status.");
		}
		booking.setStatus(nextStatus);
		booking.setUpdatedAt(now);
		Booking updated = bookingRepository.save(booking);
		notifyCustomer(updated, "appointment-" + nextStatus.name().toLowerCase(),
				"Appointment updated", "Your appointment status is now " + nextStatus + ".");
		return BookingResponse.from(updated);
	}

	public BookingResponse cancel(String bookingId, String actorId, boolean platformAdmin) {
		Booking booking = bookingRepository.findByBookingId(bookingId)
				.orElseThrow(this::bookingNotFound);
		authorizeBookingManagement(booking, actorId, platformAdmin);
		if (booking.getStatus() == BookingStatus.CANCELLED) {
			notifyCustomer(booking, "booking-cancelled", "Booking cancelled",
					"Your booking has been cancelled.");
			waitlistService.notifySlotReleased(booking, booking.getStartAt());
			return BookingResponse.from(booking);
		}
		if (!booking.getStartAt().isAfter(Instant.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "BOOKING_NOT_CANCELLABLE",
					"A booking cannot be cancelled after its start time.");
		}
		booking.setStatus(BookingStatus.CANCELLED);
		booking.setUpdatedAt(Instant.now());
		Booking updated = bookingRepository.save(booking);
		releaseInterval(booking.getLockId(), booking.getBookingId());
		notifyCustomer(updated, "booking-cancelled", "Booking cancelled",
				"Your booking has been cancelled.");
		waitlistService.notifySlotReleased(updated, updated.getStartAt());
		return BookingResponse.from(updated);
	}

	public BookingResponse reschedule(
			String bookingId,
			String actorId,
			boolean platformAdmin,
			RescheduleBookingRequest request) {
		Booking booking = bookingRepository.findByBookingId(bookingId)
				.orElseThrow(this::bookingNotFound);
		authorizeBookingManagement(booking, actorId, platformAdmin);
		if (booking.getStatus() != BookingStatus.CONFIRMED
				|| !booking.getStartAt().isAfter(Instant.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "BOOKING_NOT_RESCHEDULABLE",
					"Only future confirmed bookings can be rescheduled.");
		}
		if (booking.getStartAt().equals(request.startAt())) {
			notifyCustomer(booking, "booking-rescheduled", "Booking rescheduled",
					"Your booking has been rescheduled to " + booking.getStartAt() + ".");
			return BookingResponse.from(booking);
		}

		ServiceResponse service = catalogService.getActive(booking.getServiceId());
		BeauticianProfile profile = profileService.requireActiveProfile(booking.getProfileId());
		ZoneId zone = scheduleService.timezoneForProfile(profile.getId());
		Instant newStartAt = request.startAt();
		Instant now = Instant.now();
		var localStart = newStartAt.atZone(zone);
		if (!newStartAt.isAfter(now) || newStartAt.isAfter(now.plusSeconds(60L * 24 * 60 * 60))
				|| localStart.getSecond() != 0 || localStart.getNano() != 0
				|| localStart.getMinute() % 15 != 0) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BOOKING_TIME",
					"New booking time must be in the future, within 60 days, and on a 15-minute boundary.");
		}
		Instant newEndAt = newStartAt.plusSeconds(
				(long) (service.durationMinutes() + service.bufferMinutes()) * 60);
		LocalDate newDate = newStartAt.atZone(zone).toLocalDate();
		if (!newEndAt.atZone(zone).toLocalDate().equals(newDate)
				|| !scheduleService.isWithinWorkingPeriod(profile.getId(), newDate,
						newStartAt.atZone(zone).toLocalTime(), newEndAt.atZone(zone).toLocalTime())) {
			throw new ApiException(HttpStatus.CONFLICT, "OUTSIDE_WORKING_HOURS",
					"The selected time is outside the beautician's working hours.");
		}

		String newLockId = profile.getId() + ":" + newDate;
		BookingInterval newInterval = new BookingInterval(
				booking.getBookingId(), newStartAt, newEndAt, now);
		acquireInterval(newLockId, newInterval, booking.getBookingId());
		String oldLockId = booking.getLockId();
		Instant oldStartAt = booking.getStartAt();
		booking.setStartAt(newStartAt);
		booking.setEndAt(newEndAt);
		booking.setLockId(newLockId);
		booking.setUpdatedAt(now);
		Booking updated;
		try {
			updated = bookingRepository.save(booking);
		} catch (RuntimeException exception) {
			releaseInterval(newLockId, booking.getBookingId(), newStartAt);
			throw exception;
		}
		releaseInterval(oldLockId, booking.getBookingId(), oldStartAt);
		notifyCustomer(updated, "booking-rescheduled", "Booking rescheduled",
				"Your booking has been rescheduled to " + updated.getStartAt() + ".");
		waitlistService.notifySlotReleased(updated, oldStartAt);
		return BookingResponse.from(updated);
	}

	private void notifyCustomer(Booking booking, String event, String title, String message) {
		notificationService.enqueue(booking.getCustomerId(),
				event + ":" + booking.getBookingId(), title, message);
	}

	public List<Booking> overlappingBookings(
			String profileId,
			Instant dayStart,
			Instant dayEnd) {
		return bookingRepository.findByProfileIdAndStatusAndStartAtLessThanAndEndAtGreaterThan(
				profileId, BookingStatus.CONFIRMED, dayEnd, dayStart);
	}

	private void acquireInterval(String lockId, BookingInterval interval, String ignoredBookingId) {
		Criteria overlap = Criteria.where("startAt").lt(interval.endAt())
				.and("endAt").gt(interval.startAt());
		if (ignoredBookingId != null) {
			overlap.and("bookingId").ne(ignoredBookingId);
		}
		Query query = Query.query(Criteria.where("_id").is(lockId)
				.and("reservations").not().elemMatch(overlap));
		Update update = new Update().push("reservations", interval);
		if (tryAcquireInterval(query, update)) {
			return;
		}
		releaseExpiredIntervals(lockId);
		if (tryAcquireInterval(query, update)) {
			return;
		}
		throw new ApiException(HttpStatus.CONFLICT, "BOOKING_TIME_UNAVAILABLE",
				"The selected time is no longer available.");
	}

	private boolean tryAcquireInterval(Query query, Update update) {
		try {
			var lock = mongoTemplate.findAndModify(query, update,
					FindAndModifyOptions.options().upsert(true).returnNew(true), BookingDayLock.class);
			return lock != null;
		} catch (DuplicateKeyException concurrentFirstWrite) {
			var lock = mongoTemplate.findAndModify(query, update,
					FindAndModifyOptions.options().returnNew(true), BookingDayLock.class);
			return lock != null;
		}
	}

	private void releaseExpiredIntervals(String lockId) {
		BookingDayLock lock = mongoTemplate.findById(lockId, BookingDayLock.class);
		if (lock == null || lock.getReservations() == null) {
			return;
		}
		Instant expirationThreshold = Instant.now().minusSeconds(10 * 60L);
		for (BookingInterval reservation : lock.getReservations()) {
			if (reservation.createdAt() == null || reservation.createdAt().isAfter(expirationThreshold)) {
				continue;
			}
			boolean hasConfirmedBooking = bookingRepository.findByBookingId(reservation.bookingId())
					.filter(booking -> booking.getStatus() == BookingStatus.CONFIRMED)
					.isPresent();
			if (!hasConfirmedBooking) {
				releaseInterval(lockId, reservation.bookingId());
			}
		}
	}

	private void releaseInterval(String lockId, String bookingId) {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(lockId)),
				new Update().pull("reservations", Map.of("bookingId", bookingId)),
				BookingDayLock.class);
	}

	private void releaseInterval(String lockId, String bookingId, Instant startAt) {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(lockId)),
				new Update().pull("reservations", Map.of("bookingId", bookingId, "startAt", startAt)),
				BookingDayLock.class);
	}

	private void authorizeBookingManagement(Booking booking, String actorId, boolean platformAdmin) {
		if (!platformAdmin && !booking.getCustomerId().equals(actorId)) {
			try {
				salonService.requireManagementAccess(booking.getSalonId(), actorId, false);
			} catch (ApiException notSalonManager) {
				// the beautician who owns the appointment may also cancel or reschedule it
				profileService.requireScheduleManagementAccess(booking.getProfileId(), actorId, false);
			}
		}
	}

	private BookingResponse replayOrConflict(Booking existing, CreateBookingRequest request) {
		if (existing.getSalonId().equals(request.salonId())
				&& existing.getServiceId().equals(request.serviceId())
				&& existing.getProfileId().equals(request.beauticianProfileId())
				&& existing.getStartAt().equals(request.startAt())) {
			return BookingResponse.from(existing);
		}
		throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
				"The idempotency key was already used for a different booking.");
	}

	private String sha256(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}

	private ApiException invalidBooking() {
		return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BOOKING",
				"The selected salon, service, and beautician do not match.");
	}

	private ApiException bookingNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
				"The booking was not found.");
	}
}
