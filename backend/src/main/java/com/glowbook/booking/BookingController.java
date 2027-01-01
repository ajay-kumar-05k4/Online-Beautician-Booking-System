package com.glowbook.booking;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.common.response.PagedResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;

@RestController
@Validated
@RequestMapping("/api/v1")
public class BookingController {
	private final BookingService bookingService;
	private final AvailabilityService availabilityService;

	public BookingController(BookingService bookingService, AvailabilityService availabilityService) {
		this.bookingService = bookingService;
		this.availabilityService = availabilityService;
	}

	@GetMapping("/services/{serviceId}/availability")
	public List<AvailableSlot> availability(
			@PathVariable String serviceId,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
		return availabilityService.findSlots(serviceId, date);
	}

	@PostMapping("/bookings")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('CUSTOMER')")
	public BookingResponse create(
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
			@Valid @RequestBody CreateBookingRequest request) {
		return bookingService.create(jwt.getSubject(), idempotencyKey, request);
	}

	@GetMapping("/bookings/me")
	@PreAuthorize("hasRole('CUSTOMER')")
	public List<BookingResponse> myBookings(@AuthenticationPrincipal Jwt jwt) {
		return bookingService.listCustomerBookings(jwt.getSubject());
	}

	@GetMapping("/salons/{salonId}/appointments")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public PagedResponse<BookingResponse> salonAppointments(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("startAt").descending());
		return PagedResponse.from(bookingService.listSalonBookings(
				salonId, jwt.getSubject(), isPlatformAdmin(jwt), pageable));
	}

	@PatchMapping("/bookings/{bookingId}/cancel")
	@PreAuthorize("hasAnyRole('CUSTOMER', 'BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BookingResponse cancel(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return bookingService.cancel(bookingId, jwt.getSubject(),
				roles != null && roles.contains("PLATFORM_ADMIN"));
	}

	@PatchMapping("/bookings/{bookingId}/reschedule")
	@PreAuthorize("hasAnyRole('CUSTOMER', 'BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BookingResponse reschedule(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody RescheduleBookingRequest request) {
		return bookingService.reschedule(bookingId, jwt.getSubject(),
				isPlatformAdmin(jwt), request);
	}

	@PatchMapping("/appointments/{bookingId}/status")
	@PreAuthorize("hasAnyRole('BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BookingResponse transitionAppointment(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateAppointmentStatusRequest request) {
		return bookingService.transitionAppointment(
				bookingId, jwt.getSubject(), isPlatformAdmin(jwt), request.status());
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
