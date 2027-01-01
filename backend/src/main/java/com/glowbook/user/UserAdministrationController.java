package com.glowbook.user;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/admin/users")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class UserAdministrationController {
	private final UserAdministrationService userAdministrationService;

	public UserAdministrationController(UserAdministrationService userAdministrationService) {
		this.userAdministrationService = userAdministrationService;
	}

	@PatchMapping("/{userId}/roles")
	public AdminUserResponse updateRole(
			@PathVariable String userId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody UpdateUserRoleRequest request) {
		return userAdministrationService.updateRole(jwt.getSubject(), userId, request);
	}
}
