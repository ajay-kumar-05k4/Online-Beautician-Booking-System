package com.glowbook.analytics;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.booking.BookingRepository;
import com.glowbook.payment.PaymentRepository;
import com.glowbook.salon.SalonRepository;
import com.glowbook.user.UserAccountRepository;

@RestController
@RequestMapping("/api/v1/admin/analytics")
@PreAuthorize("hasRole('PLATFORM_ADMIN')")
public class PlatformAnalyticsController {
	private final UserAccountRepository userRepository;
	private final SalonRepository salonRepository;
	private final BookingRepository bookingRepository;
	private final PaymentRepository paymentRepository;

	public PlatformAnalyticsController(
			UserAccountRepository userRepository,
			SalonRepository salonRepository,
			BookingRepository bookingRepository,
			PaymentRepository paymentRepository) {
		this.userRepository = userRepository;
		this.salonRepository = salonRepository;
		this.bookingRepository = bookingRepository;
		this.paymentRepository = paymentRepository;
	}

	@GetMapping("/overview")
	public PlatformAnalyticsResponse overview() {
		return new PlatformAnalyticsResponse(
				userRepository.count(), salonRepository.count(),
				bookingRepository.count(), paymentRepository.count());
	}
}
