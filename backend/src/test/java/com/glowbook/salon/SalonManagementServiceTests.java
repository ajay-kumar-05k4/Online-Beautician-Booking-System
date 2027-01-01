package com.glowbook.salon;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;
import com.glowbook.user.UserAccountRepository;

class SalonManagementServiceTests {
	@Test
	void salonOwnerCannotManageAnotherOwnersSalon() {
		SalonRepository salonRepository = mock(SalonRepository.class);
		Salon salon = new Salon();
		salon.setOwnerUserId("owner-1");
		when(salonRepository.findById("salon-1")).thenReturn(Optional.of(salon));
		SalonManagementService service = new SalonManagementService(
				salonRepository, mock(UserAccountRepository.class));

		ApiException exception = assertThrows(ApiException.class,
				() -> service.requireManagementAccess("salon-1", "owner-2", false));

		assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
		assertEquals("SALON_ACCESS_DENIED", exception.getCode());
	}
}
