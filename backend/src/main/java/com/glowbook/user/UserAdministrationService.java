package com.glowbook.user;

import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;

@Service
public class UserAdministrationService {
	private static final Logger log = LoggerFactory.getLogger(UserAdministrationService.class);
	private static final Set<UserRole> ASSIGNABLE_ROLES =
			Set.of(UserRole.SALON_ADMIN, UserRole.BEAUTICIAN);

	private final UserAccountRepository userRepository;

	public UserAdministrationService(UserAccountRepository userRepository) {
		this.userRepository = userRepository;
	}

	public AdminUserResponse updateRole(String actorId, String userId, UpdateUserRoleRequest request) {
		if (!ASSIGNABLE_ROLES.contains(request.role())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "ROLE_NOT_ASSIGNABLE",
					"Only salon administrator and beautician roles can be assigned through this endpoint.");
		}
		UserAccount user = userRepository.findById(userId)
				.filter(account -> account.getStatus() == UserStatus.ACTIVE)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
						"The active user was not found."));
		Set<UserRole> roles = user.getRoles() == null
				? new HashSet<>()
				: new HashSet<>(user.getRoles());
		if (request.enabled()) {
			roles.add(request.role());
		} else {
			roles.remove(request.role());
		}
		if (roles.isEmpty()) {
			throw new ApiException(HttpStatus.CONFLICT, "USER_REQUIRES_ROLE",
					"An active user must retain at least one role.");
		}
		user.setRoles(Set.copyOf(roles));
		user.setUpdatedAt(Instant.now());
		UserAccount updated = userRepository.save(user);
		log.info("User role updated by platform admin. actorId={}, userId={}, role={}, enabled={}",
				actorId, userId, request.role(), request.enabled());
		return AdminUserResponse.from(updated);
	}
}
