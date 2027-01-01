package com.glowbook.schedule;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/staff/{profileId}")
@PreAuthorize("hasAnyRole('BEAUTICIAN', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
public class ScheduleController {
	private final ScheduleManagementService scheduleService;

	public ScheduleController(ScheduleManagementService scheduleService) {
		this.scheduleService = scheduleService;
	}

	@GetMapping("/schedule")
	public ScheduleResponse getWeekly(
			@PathVariable String profileId,
			@AuthenticationPrincipal Jwt jwt) {
		return scheduleService.getWeekly(
				profileId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	@PutMapping("/schedule")
	public ScheduleResponse replaceWeekly(
			@PathVariable String profileId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody WeeklyScheduleRequest request) {
		return scheduleService.replaceWeekly(
				profileId, jwt.getSubject(), isPlatformAdmin(jwt), request);
	}

	@PutMapping("/schedule/overrides/{date}")
	public ScheduleOverride putOverride(
			@PathVariable String profileId,
			@PathVariable LocalDate date,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ScheduleOverrideRequest request) {
		return scheduleService.putOverride(
				profileId, jwt.getSubject(), isPlatformAdmin(jwt), date, request);
	}

	@DeleteMapping("/schedule/overrides/{date}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteOverride(
			@PathVariable String profileId,
			@PathVariable LocalDate date,
			@AuthenticationPrincipal Jwt jwt) {
		scheduleService.deleteOverride(
				profileId, jwt.getSubject(), isPlatformAdmin(jwt), date);
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
