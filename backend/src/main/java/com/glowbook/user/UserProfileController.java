package com.glowbook.user;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.auth.AuthService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/users/me")
public class UserProfileController {
	private final AuthService authService;

	public UserProfileController(AuthService authService) {
		this.authService = authService;
	}

	@GetMapping
	public UserProfileResponse getMyProfile(@AuthenticationPrincipal Jwt jwt) {
		return UserProfileResponse.from(authService.getActiveUser(jwt.getSubject()));
	}

	@PatchMapping
	public UserProfileResponse updateMyProfile(
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateProfileRequest request) {
		return UserProfileResponse.from(authService.updateName(jwt.getSubject(), request.name()));
	}
}
