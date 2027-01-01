package com.glowbook.servicecatalog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonStatus;

class ServiceCatalogServiceTests {
	private final ServiceCatalogRepository serviceRepository = mock(ServiceCatalogRepository.class);
	private final SalonManagementService salonManagementService = mock(SalonManagementService.class);
	private final ServiceCatalogService service = new ServiceCatalogService(
			serviceRepository, salonManagementService);

	@Test
	void rejectsPricePrecisionUnsupportedByCurrency() {
		Salon salon = new Salon();
		salon.setStatus(SalonStatus.ACTIVE);
		when(salonManagementService.requireManagementAccess("salon-1", "admin-1", false))
				.thenReturn(salon);

		ApiException exception = assertThrows(ApiException.class, () -> service.create(
				"salon-1",
				"admin-1",
				false,
				new CreateServiceRequest("Cut", null, "Hair", 45, 0,
						new BigDecimal("25.001"), "USD")));

		assertEquals(HttpStatus.BAD_REQUEST, exception.getStatus());
		assertEquals("INVALID_PRICE_PRECISION", exception.getCode());
		verifyNoInteractions(serviceRepository);
	}

	@Test
	void acceptsCurrencyMinorUnitPrecision() {
		Salon salon = new Salon();
		salon.setStatus(SalonStatus.ACTIVE);
		when(salonManagementService.requireManagementAccess("salon-1", "admin-1", false))
				.thenReturn(salon);
		when(serviceRepository.save(org.mockito.ArgumentMatchers.any(SalonServiceItem.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));

		ServiceResponse response = service.create(
				"salon-1",
				"admin-1",
				false,
				new CreateServiceRequest(" Cut ", null, " Hair ", 45, 0,
						new BigDecimal("25.00"), "USD"));

		assertEquals("Cut", response.name());
		assertEquals("Hair", response.category());
		assertEquals(new BigDecimal("25.00"), response.price());
		assertEquals("USD", response.currency());
		verify(serviceRepository).save(org.mockito.ArgumentMatchers.any(SalonServiceItem.class));
	}
}
