package com.glowbook.analytics;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;

@Service
public class SalonAnalyticsService {
	private final BookingRepository bookingRepository;
	private final SalonManagementService salonService;

	public SalonAnalyticsService(
			BookingRepository bookingRepository,
			SalonManagementService salonService) {
		this.bookingRepository = bookingRepository;
		this.salonService = salonService;
	}

	public SalonAnalyticsResponse summarize(
			String salonId,
			String actorId,
			boolean platformAdmin,
			LocalDate from,
			LocalDate to) {
		Salon salon = salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		if (from.isAfter(to) || ChronoUnit.DAYS.between(from, to) > 366) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_ANALYTICS_RANGE",
					"Analytics date ranges must be ordered and no longer than 367 days.");
		}
		ZoneId zone = ZoneId.of(salon.getTimezone());
		var startAt = from.atStartOfDay(zone).toInstant();
		var endAt = to.plusDays(1).atStartOfDay(zone).toInstant();
		return new SalonAnalyticsResponse(
				salonId,
				from,
				to,
				bookingRepository.countBySalonIdAndStartAtGreaterThanEqualAndStartAtLessThan(
						salonId, startAt, endAt),
				count(salonId, BookingStatus.CONFIRMED, startAt, endAt),
				count(salonId, BookingStatus.IN_PROGRESS, startAt, endAt),
				count(salonId, BookingStatus.COMPLETED, startAt, endAt),
				count(salonId, BookingStatus.CANCELLED, startAt, endAt),
				count(salonId, BookingStatus.NO_SHOW, startAt, endAt));
	}

	private long count(String salonId, BookingStatus status, java.time.Instant from, java.time.Instant to) {
		return bookingRepository.countBySalonIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
				salonId, status, from, to);
	}
}
