package com.glowbook.booking;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.schedule.ScheduleManagementService;
import com.glowbook.schedule.WorkingPeriod;
import com.glowbook.servicecatalog.ServiceCatalogService;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileRepository;

@Service
public class AvailabilityService {
	private final ServiceCatalogService catalogService;
	private final BeauticianProfileRepository profileRepository;
	private final ScheduleManagementService scheduleService;
	private final BookingRepository bookingRepository;
	private final SalonManagementService salonService;

	public AvailabilityService(
			ServiceCatalogService catalogService,
			BeauticianProfileRepository profileRepository,
			ScheduleManagementService scheduleService,
			BookingRepository bookingRepository,
			SalonManagementService salonService) {
		this.catalogService = catalogService;
		this.profileRepository = profileRepository;
		this.scheduleService = scheduleService;
		this.bookingRepository = bookingRepository;
		this.salonService = salonService;
	}

	public List<AvailableSlot> findSlots(String serviceId, LocalDate date) {
		ServiceResponse service = catalogService.getActive(serviceId);
		Salon salon = salonService.requireActive(service.salonId());
		ZoneId salonZone = ZoneId.of(salon.getTimezone());
		if (date.isBefore(LocalDate.now(salonZone))
				|| date.isAfter(LocalDate.now(salonZone).plusDays(60))) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_AVAILABILITY_DATE",
					"Availability can only be requested for today through the next 60 days.");
		}
		List<AvailableSlot> slots = new ArrayList<>();
		for (BeauticianProfile profile : profileRepository.findAllBySalonIdAndActiveTrue(service.salonId())) {
			if (!profile.getServiceIds().contains(serviceId)) {
				continue;
			}
			ZoneId zone = scheduleService.timezoneForProfile(profile.getId());
			List<WorkingPeriod> periods = scheduleService.workingPeriods(profile.getId(), date);
			Instant dayStart = date.atStartOfDay(zone).toInstant();
			Instant dayEnd = date.plusDays(1).atStartOfDay(zone).toInstant();
			List<Booking> bookings = bookingRepository
					.findByProfileIdAndStatusAndStartAtLessThanAndEndAtGreaterThan(
							profile.getId(), BookingStatus.CONFIRMED, dayEnd, dayStart);
			int reservedMinutes = service.durationMinutes() + service.bufferMinutes();
			for (WorkingPeriod period : periods) {
				LocalTime start = period.start();
				int minuteOfDay = start.getHour() * 60 + start.getMinute();
				int remainder = minuteOfDay % 15;
				if (remainder != 0) {
					start = start.plusMinutes(15 - remainder);
				}
				while (!start.plusMinutes(reservedMinutes).isAfter(period.end())) {
					Instant slotStart = date.atTime(start).atZone(zone).toInstant();
					Instant slotEnd = slotStart.plusSeconds((long) reservedMinutes * 60);
					if (slotStart.isAfter(Instant.now()) && bookings.stream().noneMatch(booking ->
							booking.getStartAt().isBefore(slotEnd) && booking.getEndAt().isAfter(slotStart))) {
						slots.add(new AvailableSlot(profile.getId(), profile.getDisplayName(),
								slotStart, slotEnd));
					}
					start = start.plusMinutes(15);
				}
			}
		}
		slots.sort(Comparator.comparing((AvailableSlot slot) -> slot.startAt())
				.thenComparing(slot -> slot.beauticianName()));
		return List.copyOf(slots);
	}
}
