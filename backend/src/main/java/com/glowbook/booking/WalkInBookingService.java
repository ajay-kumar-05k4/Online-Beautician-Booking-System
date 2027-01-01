package com.glowbook.booking;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileService;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

@Service
public class WalkInBookingService {
	private final BookingService bookingService;
	private final BeauticianProfileService profileService;
	private final UserAccountRepository userRepository;

	public WalkInBookingService(
			BookingService bookingService,
			BeauticianProfileService profileService,
			UserAccountRepository userRepository) {
		this.bookingService = bookingService;
		this.profileService = profileService;
		this.userRepository = userRepository;
	}

	public BookingResponse create(String actorId, boolean platformAdmin, WalkInBookingRequest request) {
		BeauticianProfile profile = profileService.requireScheduleManagementAccess(
				request.beauticianProfileId(), actorId, platformAdmin);
		UserAccount customer = userRepository.findByEmail(request.customerEmail().trim().toLowerCase())
				.filter(user -> user.getStatus() == UserStatus.ACTIVE)
				.filter(user -> user.getRoles() != null && user.getRoles().contains(UserRole.CUSTOMER))
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "CUSTOMER_NOT_FOUND",
						"No active customer account exists for that email."));
		CreateBookingRequest create = new CreateBookingRequest(
				profile.getSalonId(), request.serviceId(), profile.getId(), request.startAt(),
				ServiceLocation.SALON, null,
				request.paymentMethod() == null ? BookingPaymentMethod.CASH : request.paymentMethod());
		return bookingService.create(customer.getId(), "walkin-" + UUID.randomUUID(), create);
	}
}
