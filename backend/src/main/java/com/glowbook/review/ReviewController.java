package com.glowbook.review;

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
public class ReviewController {
	private final ReviewService reviewService;

	public ReviewController(ReviewService reviewService) {
		this.reviewService = reviewService;
	}

	@GetMapping("/salons/{salonId}/reviews")
	public PagedResponse<ReviewResponse> list(
			@PathVariable String salonId,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
		return PagedResponse.from(reviewService.listVisible(salonId, pageable));
	}

	@PostMapping("/bookings/{bookingId}/reviews")
	@ResponseStatus(HttpStatus.CREATED)
	@PreAuthorize("hasRole('CUSTOMER')")
	public ReviewResponse create(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody CreateReviewRequest request) {
		return reviewService.create(bookingId, jwt.getSubject(), request);
	}

	@PatchMapping("/reviews/{bookingId}/visibility")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public ReviewResponse moderate(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody ReviewModerationRequest request) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return reviewService.moderate(bookingId, jwt.getSubject(),
				roles != null && roles.contains("PLATFORM_ADMIN"), request);
	}
}
