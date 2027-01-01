package com.glowbook.notification;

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
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.common.response.PagedResponse;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

@RestController
@Validated
@RequestMapping("/api/v1/notifications")
@PreAuthorize("isAuthenticated()")
public class NotificationController {
	private final NotificationOutboxService notificationService;

	public NotificationController(NotificationOutboxService notificationService) {
		this.notificationService = notificationService;
	}

	@GetMapping("/me")
	public PagedResponse<NotificationResponse> list(
			@AuthenticationPrincipal Jwt jwt,
			@RequestParam(defaultValue = "0") @Min(0) int page,
			@RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) {
		Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
		return PagedResponse.from(notificationService.list(jwt.getSubject(), pageable));
	}

	@PatchMapping("/{notificationId}/read")
	public NotificationResponse markRead(
			@PathVariable String notificationId,
			@AuthenticationPrincipal Jwt jwt) {
		return notificationService.markRead(notificationId, jwt.getSubject());
	}
}
