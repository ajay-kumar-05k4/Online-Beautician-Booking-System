package com.glowbook.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;

class UserAdministrationServiceTests {
	@Test
	void platformAdminCanAssignSalonRoleToActiveUser() {
		UserAccountRepository repository = mock(UserAccountRepository.class);
		UserAccount user = new UserAccount();
		user.setId("user-1");
		user.setStatus(UserStatus.ACTIVE);
		user.setRoles(Set.of(UserRole.CUSTOMER));
		when(repository.findById("user-1")).thenReturn(Optional.of(user));
		when(repository.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));
		UserAdministrationService service = new UserAdministrationService(repository);

		AdminUserResponse response = service.updateRole(
				"platform-admin",
				"user-1",
				new UpdateUserRoleRequest(UserRole.SALON_ADMIN, true));

		assertEquals(Set.of(UserRole.CUSTOMER, UserRole.SALON_ADMIN), response.roles());
		verify(repository).save(user);
	}

	@Test
	void endpointCannotAssignPlatformAdminRole() {
		UserAdministrationService service = new UserAdministrationService(
				mock(UserAccountRepository.class));

		ApiException exception = assertThrows(ApiException.class, () -> service.updateRole(
				"platform-admin",
				"user-1",
				new UpdateUserRoleRequest(UserRole.PLATFORM_ADMIN, true)));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
		assertEquals("ROLE_NOT_ASSIGNABLE", exception.getCode());
	}
}
