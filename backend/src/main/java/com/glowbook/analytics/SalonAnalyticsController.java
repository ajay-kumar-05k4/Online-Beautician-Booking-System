package com.glowbook.analytics;

import java.time.LocalDate;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/salons/{salonId}/analytics")
@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
public class SalonAnalyticsController {
	private final SalonAnalyticsService analyticsService;

	public SalonAnalyticsController(SalonAnalyticsService analyticsService) {
		this.analyticsService = analyticsService;
	}

	@GetMapping
	public SalonAnalyticsResponse summarize(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
			@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		boolean platformAdmin = roles != null && roles.contains("PLATFORM_ADMIN");
		return analyticsService.summarize(salonId, jwt.getSubject(), platformAdmin, from, to);
	}
}
