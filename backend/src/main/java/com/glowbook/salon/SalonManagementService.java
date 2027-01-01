package com.glowbook.salon;

import java.time.Instant;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

@Service
public class SalonManagementService {
	private final SalonRepository salonRepository;
	private final UserAccountRepository userAccountRepository;

	public SalonManagementService(
			SalonRepository salonRepository,
			UserAccountRepository userAccountRepository) {
		this.salonRepository = salonRepository;
		this.userAccountRepository = userAccountRepository;
	}

	public SalonResponse create(CreateSalonRequest request) {
		UserAccount owner = userAccountRepository.findById(request.ownerUserId())
				.filter(user -> user.getStatus() == UserStatus.ACTIVE)
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALON_OWNER",
						"The salon owner must be an active user."));
		if (owner.getRoles() == null || !owner.getRoles().contains(UserRole.SALON_ADMIN)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SALON_OWNER",
					"The assigned user must have the SALON_ADMIN role.");
		}

		Salon salon = new Salon();
		salon.setOwnerUserId(owner.getId());
		salon.setName(request.name().trim());
		salon.setDescription(normalizeOptional(request.description()));
		salon.setAddress(request.address().trim());
		salon.setTimezone(validateTimezone(request.timezone()));
		salon.setContactEmail(normalizeOptionalEmail(request.contactEmail()));
		salon.setStatus(SalonStatus.ACTIVE);
		salon.setCreatedAt(Instant.now());
		salon.setUpdatedAt(Instant.now());
		return SalonResponse.from(salonRepository.save(salon));
	}

	public Page<SalonResponse> listActive(String search, Pageable pageable) {
		Page<Salon> salons = search == null || search.isBlank()
				? salonRepository.findByStatus(SalonStatus.ACTIVE, pageable)
				: salonRepository.findByStatusAndNameContainingIgnoreCase(
						SalonStatus.ACTIVE, search.trim(), pageable);
		return salons.map(SalonResponse::from);
	}

	public SalonResponse getActive(String salonId) {
		return salonRepository.findById(salonId)
				.filter(salon -> salon.getStatus() == SalonStatus.ACTIVE)
				.map(SalonResponse::from)
				.orElseThrow(() -> salonNotFound());
	}

	public Salon requireActive(String salonId) {
		return salonRepository.findById(salonId)
				.filter(salon -> salon.getStatus() == SalonStatus.ACTIVE)
				.orElseThrow(() -> salonNotFound());
	}

	public Salon requireManagementAccess(String salonId, String userId, boolean platformAdmin) {
		Salon salon = salonRepository.findById(salonId).orElseThrow(this::salonNotFound);
		if (!platformAdmin && !salon.getOwnerUserId().equals(userId)) {
			throw new ApiException(HttpStatus.FORBIDDEN, "SALON_ACCESS_DENIED",
					"You are not allowed to manage this salon.");
		}
		return salon;
	}

	public SalonResponse update(
			String salonId,
			String userId,
			boolean platformAdmin,
			PatchSalonRequest request) {
		Salon salon = requireManagementAccess(salonId, userId, platformAdmin);
		if (request.name() != null) {
			salon.setName(request.name().trim());
		}
		if (request.description() != null) {
			salon.setDescription(normalizeOptional(request.description()));
		}
		if (request.address() != null) {
			salon.setAddress(request.address().trim());
		}
		if (request.timezone() != null) {
			salon.setTimezone(validateTimezone(request.timezone()));
		}
		if (request.contactEmail() != null) {
			salon.setContactEmail(normalizeOptionalEmail(request.contactEmail()));
		}
		salon.setUpdatedAt(Instant.now());
		return SalonResponse.from(salonRepository.save(salon));
	}

	public SalonResponse updateStatus(
			String salonId,
			String userId,
			boolean platformAdmin,
			SalonStatusRequest request) {
		Salon salon = requireManagementAccess(salonId, userId, platformAdmin);
		salon.setStatus(request.active() ? SalonStatus.ACTIVE : SalonStatus.INACTIVE);
		salon.setUpdatedAt(Instant.now());
		return SalonResponse.from(salonRepository.save(salon));
	}

	private String validateTimezone(String timezone) {
		String normalized = timezone.trim();
		if (!ZoneId.getAvailableZoneIds().contains(normalized)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIMEZONE",
					"Timezone must be a valid IANA timezone.");
		}
		try {
			return ZoneId.of(normalized).getId();
		} catch (DateTimeException exception) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_TIMEZONE",
					"Timezone must be a valid IANA timezone.");
		}
	}

	private String normalizeOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private String normalizeOptionalEmail(String email) {
		return email == null || email.isBlank() ? null : email.trim().toLowerCase(Locale.ROOT);
	}

	private ApiException salonNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "SALON_NOT_FOUND", "The salon was not found.");
	}
}
