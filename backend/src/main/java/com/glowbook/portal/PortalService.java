package com.glowbook.portal;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingPaymentMethod;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.ServiceLocation;
import com.glowbook.common.exception.ApiException;
import com.glowbook.payment.Payment;
import com.glowbook.payment.PaymentRepository;
import com.glowbook.review.Review;
import com.glowbook.review.ReviewRepository;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonRepository;
import com.glowbook.salon.SalonResponse;
import com.glowbook.schedule.ScheduleOverrideRepository;
import com.glowbook.servicecatalog.SalonServiceItem;
import com.glowbook.servicecatalog.ServiceCatalogRepository;
import com.glowbook.servicecatalog.ServiceResponse;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileRepository;
import com.glowbook.staff.BeauticianProfileResponse;
import com.glowbook.staff.BeauticianProfileService;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserProfileResponse;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

/**
 * Read models and small admin operations the web/mobile clients need on top of the core API.
 */
@Service
public class PortalService {
	private final BookingRepository bookingRepository;
	private final SalonRepository salonRepository;
	private final ServiceCatalogRepository serviceRepository;
	private final BeauticianProfileRepository profileRepository;
	private final UserAccountRepository userRepository;
	private final PaymentRepository paymentRepository;
	private final ReviewRepository reviewRepository;
	private final ScheduleOverrideRepository overrideRepository;
	private final SalonManagementService salonService;
	private final BeauticianProfileService profileService;

	public PortalService(
			BookingRepository bookingRepository,
			SalonRepository salonRepository,
			ServiceCatalogRepository serviceRepository,
			BeauticianProfileRepository profileRepository,
			UserAccountRepository userRepository,
			PaymentRepository paymentRepository,
			ReviewRepository reviewRepository,
			ScheduleOverrideRepository overrideRepository,
			SalonManagementService salonService,
			BeauticianProfileService profileService) {
		this.bookingRepository = bookingRepository;
		this.salonRepository = salonRepository;
		this.serviceRepository = serviceRepository;
		this.profileRepository = profileRepository;
		this.userRepository = userRepository;
		this.paymentRepository = paymentRepository;
		this.reviewRepository = reviewRepository;
		this.overrideRepository = overrideRepository;
		this.salonService = salonService;
		this.profileService = profileService;
	}

	// ---- discovery -------------------------------------------------------------------------

	public Page<SalonSummaryResponse> summaries(String search, Pageable pageable) {
		return salonService.listActive(search, pageable).map(this::summarize);
	}

	public SalonSummaryResponse summary(String salonId) {
		return summarize(salonService.getActive(salonId));
	}

	private SalonSummaryResponse summarize(SalonResponse salon) {
		List<SalonServiceItem> services = serviceRepository.findAllBySalonIdAndActiveTrue(salon.id());
		List<Review> reviews = reviewRepository.findBySalonIdAndVisibleTrue(salon.id());
		double average = reviews.stream().mapToInt(Review::getRating).average().orElse(0);
		BigDecimal min = services.stream().map(SalonServiceItem::getPrice)
				.min(Comparator.naturalOrder()).orElse(null);
		BigDecimal max = services.stream().map(SalonServiceItem::getPrice)
				.max(Comparator.naturalOrder()).orElse(null);
		String currency = services.stream().map(SalonServiceItem::getCurrency)
				.findFirst().orElse("INR");
		List<String> categories = services.stream().map(SalonServiceItem::getCategory)
				.distinct().sorted().toList();
		int staffCount = profileRepository.findAllBySalonIdAndActiveTrue(salon.id()).size();
		return new SalonSummaryResponse(salon.id(), salon.name(), salon.description(), salon.address(),
				salon.timezone(), Math.round(average * 10) / 10.0, reviews.size(), min, max, currency,
				categories, staffCount);
	}

	// ---- bookings --------------------------------------------------------------------------

	public List<BookingDetailResponse> customerBookings(String customerId) {
		List<Booking> bookings = bookingRepository
				.findByCustomerIdOrderByStartAtDesc(customerId, PageRequest.of(0, 200)).getContent();
		return enrich(bookings);
	}

	public Page<BookingDetailResponse> salonBookings(
			String salonId, String actorId, boolean platformAdmin, Pageable pageable) {
		salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		Page<Booking> page = bookingRepository.findBySalonIdOrderByStartAtDesc(salonId, pageable);
		return new PageImpl<>(enrich(page.getContent()), pageable, page.getTotalElements());
	}

	public Page<BookingDetailResponse> staffBookings(String userId, Pageable pageable) {
		List<String> profileIds = profileRepository.findByUserId(userId).stream()
				.map(BeauticianProfile::getId).toList();
		if (profileIds.isEmpty()) {
			return Page.empty(pageable);
		}
		Page<Booking> page = bookingRepository.findByProfileIdIn(profileIds, pageable);
		return new PageImpl<>(enrich(page.getContent()), pageable, page.getTotalElements());
	}

	private List<BookingDetailResponse> enrich(List<Booking> bookings) {
		if (bookings.isEmpty()) {
			return List.of();
		}
		Map<String, Salon> salons = index(salonRepository.findAllById(
				ids(bookings, Booking::getSalonId)), Salon::getId);
		Map<String, SalonServiceItem> services = index(serviceRepository.findAllById(
				ids(bookings, Booking::getServiceId)), SalonServiceItem::getId);
		Map<String, BeauticianProfile> profiles = index(profileRepository.findAllById(
				ids(bookings, Booking::getProfileId)), BeauticianProfile::getId);
		Map<String, UserAccount> users = index(userRepository.findAllById(
				ids(bookings, Booking::getCustomerId)), UserAccount::getId);
		Set<String> bookingIds = ids(bookings, Booking::getBookingId);
		Map<String, Payment> payments = index(paymentRepository.findAllById(bookingIds), Payment::getBookingId);
		Map<String, Review> reviews = index(reviewRepository.findAllById(bookingIds), Review::getBookingId);

		return bookings.stream().map(booking -> {
			Salon salon = salons.get(booking.getSalonId());
			SalonServiceItem service = services.get(booking.getServiceId());
			BeauticianProfile profile = profiles.get(booking.getProfileId());
			UserAccount customer = users.get(booking.getCustomerId());
			Payment payment = payments.get(booking.getBookingId());
			Review review = reviews.get(booking.getBookingId());
			return new BookingDetailResponse(
					booking.getBookingId(), booking.getSalonId(),
					salon == null ? null : salon.getName(),
					salon == null ? null : salon.getTimezone(),
					booking.getServiceId(),
					service == null ? null : service.getName(),
					service == null ? null : service.getCategory(),
					booking.getProfileId(),
					profile == null ? null : profile.getDisplayName(),
					booking.getCustomerId(),
					customer == null ? null : customer.getName(),
					customer == null ? null : customer.getEmail(),
					booking.getStartAt(), booking.getEndAt(), booking.getPrice(), booking.getCurrency(),
					booking.getStatus(),
					booking.getServiceLocation() == null ? ServiceLocation.SALON : booking.getServiceLocation(),
					booking.getHomeAddress(),
					booking.getPaymentMethod() == null ? BookingPaymentMethod.ONLINE : booking.getPaymentMethod(),
					payment == null ? null : payment.getStatus(),
					review == null ? null : review.getRating(),
					booking.getCreatedAt());
		}).toList();
	}

	// ---- "my" resources & management lists --------------------------------------------------

	public List<BeauticianProfileResponse> myStaffProfiles(String userId) {
		return profileRepository.findByUserId(userId).stream()
				.map(BeauticianProfileResponse::from).toList();
	}

	public List<SalonResponse> managedSalons(String userId, boolean platformAdmin) {
		List<Salon> salons = platformAdmin
				? salonRepository.findAll(Sort.by("name").ascending())
				: salonRepository.findByOwnerUserId(userId);
		return salons.stream().map(SalonResponse::from).toList();
	}

	public List<BeauticianProfileResponse> allStaff(String salonId, String actorId, boolean platformAdmin) {
		salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		return profileRepository.findBySalonId(salonId).stream()
				.sorted(Comparator.comparing(BeauticianProfile::getDisplayName))
				.map(BeauticianProfileResponse::from).toList();
	}

	public List<ServiceResponse> allServices(String salonId, String actorId, boolean platformAdmin) {
		salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		return serviceRepository.findBySalonId(salonId).stream()
				.sorted(Comparator.comparing(SalonServiceItem::getName))
				.map(ServiceResponse::from).toList();
	}

	public List<StaffCandidateResponse> staffCandidates(String salonId, String actorId, boolean platformAdmin) {
		salonService.requireManagementAccess(salonId, actorId, platformAdmin);
		Set<String> assigned = profileRepository.findBySalonId(salonId).stream()
				.map(BeauticianProfile::getUserId).collect(Collectors.toSet());
		return userRepository.findByRolesContaining(UserRole.BEAUTICIAN).stream()
				.filter(user -> user.getStatus() == UserStatus.ACTIVE && !assigned.contains(user.getId()))
				.map(user -> new StaffCandidateResponse(user.getId(), user.getName(), user.getEmail()))
				.toList();
	}

	public List<OverrideView> overrides(String profileId, String actorId, boolean platformAdmin) {
		profileService.requireScheduleManagementAccess(profileId, actorId, platformAdmin);
		return overrideRepository
				.findByProfileIdAndDateGreaterThanEqualOrderByDateAsc(profileId, LocalDate.now().minusDays(1))
				.stream()
				.map(override -> new OverrideView(override.getDate(), override.isClosed(),
						override.getPeriods() == null ? List.of()
								: override.getPeriods().stream()
										.map(period -> new OverrideView.PeriodView(period.start(), period.end()))
										.toList()))
				.toList();
	}

	// ---- platform admin ---------------------------------------------------------------------

	public Page<UserProfileResponse> users(String search, Pageable pageable) {
		Page<UserAccount> page = search == null || search.isBlank()
				? userRepository.findAll(pageable)
				: userRepository.findByEmailContainingIgnoreCaseOrNameContainingIgnoreCase(
						search.trim(), search.trim(), pageable);
		return page.map(UserProfileResponse::from);
	}

	public UserProfileResponse setUserStatus(String actorId, String userId, UserStatus status) {
		if (actorId.equals(userId)) {
			throw new ApiException(HttpStatus.CONFLICT, "CANNOT_CHANGE_OWN_STATUS",
					"You cannot change your own account status.");
		}
		if (status != UserStatus.ACTIVE && status != UserStatus.SUSPENDED) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_USER_STATUS",
					"Only ACTIVE and SUSPENDED can be set.");
		}
		UserAccount user = userRepository.findById(userId).orElseThrow(() ->
				new ApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND", "The user was not found."));
		if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
			throw new ApiException(HttpStatus.CONFLICT, "USER_NOT_VERIFIED",
					"The user has not verified their email yet.");
		}
		user.setStatus(status);
		user.setUpdatedAt(Instant.now());
		return UserProfileResponse.from(userRepository.save(user));
	}

	// ---- helpers ---------------------------------------------------------------------------

	private static Set<String> ids(List<Booking> bookings, Function<Booking, String> getter) {
		return bookings.stream().map(getter).filter(Objects::nonNull).collect(Collectors.toSet());
	}

	private static <T> Map<String, T> index(Iterable<T> items, Function<T, String> key) {
		Map<String, T> map = new HashMap<>();
		for (T item : items) {
			map.put(key.apply(item), item);
		}
		return map;
	}
}
