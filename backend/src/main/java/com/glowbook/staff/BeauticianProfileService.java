package com.glowbook.staff;

import java.time.Instant;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonStatus;
import com.glowbook.servicecatalog.SalonServiceItem;
import com.glowbook.servicecatalog.ServiceCatalogRepository;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

@Service
public class BeauticianProfileService {
	private final BeauticianProfileRepository profileRepository;
	private final UserAccountRepository userRepository;
	private final ServiceCatalogRepository serviceRepository;
	private final SalonManagementService salonService;

	public BeauticianProfileService(
			BeauticianProfileRepository profileRepository,
			UserAccountRepository userRepository,
			ServiceCatalogRepository serviceRepository,
			SalonManagementService salonService) {
		this.profileRepository = profileRepository;
		this.userRepository = userRepository;
		this.serviceRepository = serviceRepository;
		this.salonService = salonService;
	}

	public Page<BeauticianProfileResponse> listActive(String salonId, Pageable pageable) {
		salonService.requireActive(salonId);
		return profileRepository.findBySalonIdAndActiveTrue(salonId, pageable)
				.map(BeauticianProfileResponse::from);
	}

	public BeauticianProfileResponse getActive(String profileId) {
		BeauticianProfile profile = requireActiveProfile(profileId);
		return BeauticianProfileResponse.from(profile);
	}

	public BeauticianProfile requireActiveProfile(String profileId) {
		BeauticianProfile profile = profileRepository.findById(profileId)
				.filter(beauticianProfile -> beauticianProfile.isActive())
				.orElseThrow(this::profileNotFound);
		salonService.requireActive(profile.getSalonId());
		return profile;
	}

	public BeauticianProfile requireScheduleManagementAccess(
			String profileId,
			String actorId,
			boolean platformAdmin) {
		BeauticianProfile profile = profileRepository.findById(profileId)
				.orElseThrow(this::profileNotFound);
		if (!platformAdmin && !profile.getUserId().equals(actorId)) {
			salonService.requireManagementAccess(profile.getSalonId(), actorId, false);
		}
		return profile;
	}

	public BeauticianProfileResponse create(
			String salonId,
			String actorId,
			boolean platformAdmin,
			CreateBeauticianProfileRequest request) {
		Salon salon = salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		UserAccount user = userRepository.findById(request.userId())
				.filter(account -> account.getStatus() == UserStatus.ACTIVE)
				.filter(account -> account.getRoles() != null
						&& account.getRoles().contains(UserRole.BEAUTICIAN))
				.orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "INVALID_BEAUTICIAN",
						"An active user with the BEAUTICIAN role is required."));
		if (profileRepository.findBySalonIdAndUserId(salonId, user.getId()).isPresent()) {
			throw new ApiException(HttpStatus.CONFLICT, "STAFF_ALREADY_EXISTS",
					"This beautician is already assigned to the salon.");
		}
		if (salon.getStatus() == SalonStatus.INACTIVE) {
			throw new ApiException(HttpStatus.CONFLICT, "SALON_INACTIVE",
					"Staff cannot be added to an inactive salon.");
		}

		BeauticianProfile profile = new BeauticianProfile();
		profile.setSalonId(salonId);
		profile.setUserId(user.getId());
		profile.setDisplayName(request.displayName().trim());
		profile.setBiography(normalizeOptional(request.biography()));
		profile.setSpecialties(normalizeList(request.specialties()));
		profile.setServiceIds(validateServices(salonId, request.serviceIds()));
		profile.setYearsExperience(request.yearsExperience());
		profile.setActive(true);
		profile.setCreatedAt(Instant.now());
		profile.setUpdatedAt(Instant.now());
		try {
			return BeauticianProfileResponse.from(profileRepository.save(profile));
		} catch (DuplicateKeyException exception) {
			throw new ApiException(HttpStatus.CONFLICT, "STAFF_ALREADY_EXISTS",
					"This beautician is already assigned to the salon.");
		}
	}

	public BeauticianProfileResponse update(
			String profileId,
			String actorId,
			boolean platformAdmin,
			PatchBeauticianProfileRequest request) {
		BeauticianProfile profile = profileRepository.findById(profileId)
				.orElseThrow(this::profileNotFound);
		salonService.requireManagementAccess(profile.getSalonId(), actorId, platformAdmin);
		if (request.displayName() != null) {
			profile.setDisplayName(request.displayName().trim());
		}
		if (request.biography() != null) {
			profile.setBiography(normalizeOptional(request.biography()));
		}
		if (request.specialties() != null) {
			profile.setSpecialties(normalizeList(request.specialties()));
		}
		if (request.serviceIds() != null) {
			profile.setServiceIds(validateServices(profile.getSalonId(), request.serviceIds()));
		}
		if (request.yearsExperience() != null) {
			profile.setYearsExperience(request.yearsExperience());
		}
		if (request.active() != null) {
			profile.setActive(request.active());
		}
		profile.setUpdatedAt(Instant.now());
		return BeauticianProfileResponse.from(profileRepository.save(profile));
	}

	private List<String> validateServices(String salonId, List<String> serviceIds) {
		List<String> uniqueIds = serviceIds.stream().distinct().toList();
		if (uniqueIds.size() != serviceIds.size()) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SERVICE_ASSIGNMENT",
					"Service identifiers must not contain duplicates.");
		}
		List<SalonServiceItem> services = serviceRepository.findByIdIn(uniqueIds);
		if (services.size() != uniqueIds.size()
				|| services.stream().anyMatch(service ->
						!service.getSalonId().equals(salonId) || !service.isActive())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_SERVICE_ASSIGNMENT",
					"Every assigned service must be active and belong to this salon.");
		}
		return uniqueIds;
	}

	private List<String> normalizeList(List<String> values) {
		return values.stream().map(value -> value.trim())
				.filter(value -> !value.isEmpty()).distinct().toList();
	}

	private String normalizeOptional(String value) {
		return value == null || value.isBlank() ? null : value.trim();
	}

	private ApiException profileNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "STAFF_PROFILE_NOT_FOUND",
				"The beautician profile was not found.");
	}
}
