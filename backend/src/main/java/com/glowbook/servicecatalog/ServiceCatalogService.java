package com.glowbook.servicecatalog;

import java.time.Instant;
import java.util.Currency;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonStatus;

@Service
public class ServiceCatalogService {
	private final ServiceCatalogRepository serviceRepository;
	private final SalonManagementService salonManagementService;

	public ServiceCatalogService(
			ServiceCatalogRepository serviceRepository,
			SalonManagementService salonManagementService) {
		this.serviceRepository = serviceRepository;
		this.salonManagementService = salonManagementService;
	}

	public Page<ServiceResponse> listActive(String salonId, Pageable pageable) {
		salonManagementService.requireActive(salonId);
		return serviceRepository.findBySalonIdAndActiveTrue(salonId, pageable)
				.map(ServiceResponse::from);
	}

	public ServiceResponse getActive(String serviceId) {
		SalonServiceItem item = serviceRepository.findById(serviceId)
				.filter(service -> service.isActive())
				.orElseThrow(this::serviceNotFound);
		salonManagementService.requireActive(item.getSalonId());
		return ServiceResponse.from(item);
	}

	public ServiceResponse create(
			String salonId,
			String userId,
			boolean platformAdmin,
			CreateServiceRequest request) {
		Salon salon = salonManagementService.requireManagementAccess(salonId, userId, platformAdmin);
		if (salon.getStatus() == SalonStatus.INACTIVE) {
			throw new ApiException(HttpStatus.CONFLICT, "SALON_INACTIVE",
					"Services cannot be added to an inactive salon.");
		}

		SalonServiceItem item = new SalonServiceItem();
		item.setSalonId(salonId);
		item.setName(request.name().trim());
		item.setDescription(normalizeOptional(request.description()));
		item.setCategory(request.category().trim());
		item.setDurationMinutes(request.durationMinutes());
		item.setBufferMinutes(request.bufferMinutes());
		item.setPrice(request.price());
		item.setCurrency(validateCurrency(request.currency(), request.price()));
		item.setActive(true);
		item.setCreatedAt(Instant.now());
		item.setUpdatedAt(Instant.now());
		return ServiceResponse.from(serviceRepository.save(item));
	}

	public ServiceResponse update(
			String serviceId,
			String userId,
			boolean platformAdmin,
			PatchServiceRequest request) {
		SalonServiceItem item = serviceRepository.findById(serviceId)
				.orElseThrow(this::serviceNotFound);
		salonManagementService.requireManagementAccess(item.getSalonId(), userId, platformAdmin);

		if (request.name() != null) {
			item.setName(request.name().trim());
		}
		if (request.description() != null) {
			item.setDescription(normalizeOptional(request.description()));
		}
		if (request.category() != null) {
			item.setCategory(request.category().trim());
		}
		if (request.durationMinutes() != null) {
			item.setDurationMinutes(request.durationMinutes());
		}
		if (request.bufferMinutes() != null) {
			item.setBufferMinutes(request.bufferMinutes());
		}
		var updatedPrice = request.price() == null ? item.getPrice() : request.price();
		var updatedCurrency = request.currency() == null
				? item.getCurrency()
				: request.currency();
		String validatedCurrency = validateCurrency(updatedCurrency, updatedPrice);
		item.setPrice(updatedPrice);
		item.setCurrency(validatedCurrency);
		if (request.active() != null) {
			item.setActive(request.active());
		}
		item.setUpdatedAt(Instant.now());
		return ServiceResponse.from(serviceRepository.save(item));
	}

	private String validateCurrency(String currencyCode, java.math.BigDecimal price) {
		try {
			Currency currency = Currency.getInstance(currencyCode);
			int fractionDigits = currency.getDefaultFractionDigits();
			if (fractionDigits < 0) {
				throw new IllegalArgumentException("Currency has no standard fraction digits.");
			}
			int amountScale = price.stripTrailingZeros().scale();
			if (amountScale > fractionDigits) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PRICE_PRECISION",
						"Price has more fractional digits than the selected currency supports.");
			}
			return currency.getCurrencyCode();
		} catch (ApiException exception) {
			throw exception;
		} catch (IllegalArgumentException exception) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_CURRENCY",
					"Currency must be a supported ISO 4217 currency code.");
		}
	}

	private String normalizeOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private ApiException serviceNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND",
				"The salon service was not found.");
	}
}
