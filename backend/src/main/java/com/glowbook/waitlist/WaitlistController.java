package com.glowbook.waitlist;

import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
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
@RequestMapping("/api/v1/waitlist")
@PreAuthorize("hasRole('CUSTOMER')")
public class WaitlistController {
	private final WaitlistService waitlistService;

	public WaitlistController(WaitlistService waitlistService) {
		this.waitlistService = waitlistService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public WaitlistResponse join(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody JoinWaitlistRequest request) {
		return waitlistService.join(jwt.getSubject(), request);
	}

	@GetMapping("/me")
	public PagedResponse<WaitlistResponse> list(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
		return PagedResponse.from(waitlistService.list(jwt.getSubject(), pageable));
	}

	@DeleteMapping("/{entryId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void cancel(
			@PathVariable String entryId,
			@AuthenticationPrincipal Jwt jwt) {
		waitlistService.cancel(entryId, jwt.getSubject());
	}
}
