package com.glowbook.staff;

import java.util.List;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.common.response.PagedResponse;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@Validated
@RequestMapping("/api/v1")
public class BeauticianProfileController {
	private final BeauticianProfileService profileService;

	public BeauticianProfileController(BeauticianProfileService profileService) {
		this.profileService = profileService;
	}

	@GetMapping("/salons/{salonId}/staff")
	public PagedResponse<BeauticianProfileResponse> listActive(
			@PathVariable String salonId,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("displayName").ascending());
		return PagedResponse.from(profileService.listActive(salonId, pageable));
	}

	@GetMapping("/staff/{profileId}")
	public BeauticianProfileResponse getActive(@PathVariable String profileId) {
		return profileService.getActive(profileId);
	}

	@PostMapping("/salons/{salonId}/staff")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BeauticianProfileResponse create(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CreateBeauticianProfileRequest request) {
		return profileService.create(
				salonId, jwt.getSubject(), isPlatformAdmin(jwt), request);
	}

	@PatchMapping("/staff/{profileId}")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public BeauticianProfileResponse update(
			@PathVariable String profileId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody PatchBeauticianProfileRequest request) {
		return profileService.update(
				profileId, jwt.getSubject(), isPlatformAdmin(jwt), request);
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
