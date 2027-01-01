package com.glowbook.booking;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/appointments")
public class WalkInBookingController {
	private final WalkInBookingService walkInService;

	public WalkInBookingController(WalkInBookingService walkInService) {
		this.walkInService = walkInService;
	}

	@PostMapping("/walk-in")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BookingResponse create(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody WalkInBookingRequest request) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return walkInService.create(jwt.getSubject(),
				roles != null && roles.contains("PLATFORM_ADMIN"), request);
	}
}
