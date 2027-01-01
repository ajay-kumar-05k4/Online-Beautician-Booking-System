package com.glowbook.portal;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.common.response.PagedResponse;
import com.glowbook.salon.SalonResponse;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfileResponse;
import com.glowbook.user.UserProfileResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@Validated
@RequestMapping("/api/v1")
public class PortalController {
	private final PortalService portalService;

	public PortalController(PortalService portalService) {
		this.portalService = portalService;
	}

	// ---- public discovery ------------------------------------------------------------------

	@GetMapping("/salons/summaries")
	public PagedResponse<SalonSummaryResponse> summaries(
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
		return PagedResponse.from(portalService.summaries(search, pageable));
	}

	@GetMapping("/salons/{salonId}/summary")
	public SalonSummaryResponse summary(@PathVariable String salonId) {
		return portalService.summary(salonId);
	}

	// ---- customer --------------------------------------------------------------------------

	@GetMapping("/bookings/me/details")
	@PreAuthorize("hasRole('CUSTOMER')")
	public List<BookingDetailResponse> myBookingDetails(@AuthenticationPrincipal Jwt jwt) {
		return portalService.customerBookings(jwt.getSubject());
	}

	// ---- beautician ------------------------------------------------------------------------

	@GetMapping("/users/me/staff-profiles")
	@PreAuthorize("hasRole('BEAUTICIAN')")
	public List<BeauticianProfileResponse> myStaffProfiles(@AuthenticationPrincipal Jwt jwt) {
		return portalService.myStaffProfiles(jwt.getSubject());
	}

	@GetMapping("/users/me/appointments")
	@PreAuthorize("hasRole('BEAUTICIAN')")
	public PagedResponse<BookingDetailResponse> myAppointments(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "200") @Min(1) @Max(500) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("startAt").descending());
		return PagedResponse.from(portalService.staffBookings(jwt.getSubject(), pageable));
	}

	@GetMapping("/staff/{profileId}/schedule/overrides")
	@PreAuthorize("hasAnyRole('BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<OverrideView> overrides(
			@PathVariable String profileId,
			@AuthenticationPrincipal Jwt jwt) {
		return portalService.overrides(profileId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	// ---- salon management ------------------------------------------------------------------

	@GetMapping("/users/me/salons")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<SalonResponse> managedSalons(@AuthenticationPrincipal Jwt jwt) {
		return portalService.managedSalons(jwt.getSubject(), isPlatformAdmin(jwt));
	}

	@GetMapping("/salons/{salonId}/appointments/details")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public PagedResponse<BookingDetailResponse> salonAppointmentDetails(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "200") @Min(1) @Max(500) int size) {
		Pageable pageable = PageRequest.of(page, size);
		return PagedResponse.from(portalService.salonBookings(
				salonId, jwt.getSubject(), isPlatformAdmin(jwt), pageable));
	}

	@GetMapping("/salons/{salonId}/staff/all")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<BeauticianProfileResponse> allStaff(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt) {
		return portalService.allStaff(salonId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	@GetMapping("/salons/{salonId}/staff/candidates")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<StaffCandidateResponse> staffCandidates(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt) {
		return portalService.staffCandidates(salonId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	@GetMapping("/salons/{salonId}/services/all")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<ServiceResponse> allServices(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt) {
		return portalService.allServices(salonId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	// ---- platform admin --------------------------------------------------------------------

	@GetMapping("/admin/users")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	public PagedResponse<UserProfileResponse> users(
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "50") @Min(1) @Max(200) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
		return PagedResponse.from(portalService.users(search, pageable));
	}

	@PatchMapping("/admin/users/{userId}/status")
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	public UserProfileResponse setUserStatus(
			@PathVariable String userId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UserStatusRequest request) {
		return portalService.setUserStatus(jwt.getSubject(), userId, request.status());
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
