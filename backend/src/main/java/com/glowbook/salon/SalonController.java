package com.glowbook.salon;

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
@RequestMapping("/api/v1/salons")
public class SalonController {
	private final SalonManagementService salonManagementService;

	public SalonController(SalonManagementService salonManagementService) {
		this.salonManagementService = salonManagementService;
	}

	@GetMapping
	public PagedResponse<SalonResponse> listActive(
			@RequestParam(required = false) String search,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("name").ascending());
		return PagedResponse.from(salonManagementService.listActive(search, pageable));
	}

	@GetMapping("/{salonId}")
	public SalonResponse getActive(@PathVariable String salonId) {
		return salonManagementService.getActive(salonId);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('PLATFORM_ADMIN')")
	public SalonResponse create(@Valid @RequestBody CreateSalonRequest request) {
		return salonManagementService.create(request);
	}

	@PatchMapping("/{salonId}")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public SalonResponse update(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody PatchSalonRequest request) {
		return salonManagementService.update(
				salonId, jwt.getSubject(), isPlatformAdmin(jwt), request);
	}

	@PatchMapping("/{salonId}/status")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public SalonResponse updateStatus(
			@PathVariable String salonId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody SalonStatusRequest request) {
		return salonManagementService.updateStatus(
				salonId, jwt.getSubject(), isPlatformAdmin(jwt), request);
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
