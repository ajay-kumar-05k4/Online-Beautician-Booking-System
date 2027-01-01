package com.glowbook.dev;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingPaymentMethod;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.booking.ServiceLocation;
import com.glowbook.review.Review;
import com.glowbook.review.ReviewRepository;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonRepository;
import com.glowbook.salon.SalonStatus;
import com.glowbook.schedule.WeeklySchedule;
import com.glowbook.schedule.WeeklyScheduleRepository;
import com.glowbook.schedule.WorkingPeriod;
import com.glowbook.servicecatalog.SalonServiceItem;
import com.glowbook.servicecatalog.ServiceCatalogRepository;
import com.glowbook.staff.BeauticianProfile;
import com.glowbook.staff.BeauticianProfileRepository;
import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

/**
 * Seeds a small, realistic data set for local development.
 * Runs only when glowbook.dev.seed-demo-data=true and the demo admin does not exist yet.
 */
@Component
@ConditionalOnProperty(name = "glowbook.dev.seed-demo-data", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {
	private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);
	public static final String PASSWORD = "GlowBook@2026!";
	private static final ZoneId ZONE = ZoneId.of("Asia/Kolkata");

	private record Svc(String name, String category, int minutes, int buffer, int price, String description) {}

	private record StaffDef(String name, String email, String bio, int years, int[] services, List<String> specialties) {}

	private record SalonDef(String name, String address, String description, double priceFactor, int[] staff) {}

	private static final List<Svc> SERVICES = List.of(
			new Svc("Haircut & Styling", "Haircut", 45, 15, 600, "Consultation, precision cut and a finishing style."),
			new Svc("Signature Blow-dry", "Haircut", 30, 10, 450, "Wash and a smooth, long-lasting blow-dry."),
			new Svc("Global Hair Colour", "Colouring", 120, 15, 2800, "Single-process colour with a gloss finish."),
			new Svc("Balayage Highlights", "Colouring", 180, 15, 5500, "Hand-painted highlights for a sun-kissed look."),
			new Svc("Keratin Smoothing", "Treatment", 150, 15, 4500, "Frizz-control treatment that lasts for months."),
			new Svc("Hydrating Facial", "Treatment", 60, 15, 1500, "Deep cleanse, massage and a glow-boosting mask."),
			new Svc("Party Makeup", "Makeup", 60, 15, 2500, "Camera-ready makeup for evenings and events."),
			new Svc("Bridal Makeup", "Makeup", 120, 30, 8500, "Long-wear bridal look with a trial consultation."));

	private static final List<StaffDef> STAFF = List.of(
			new StaffDef("Priya Sharma", "priya@glowbook.dev",
					"Colour specialist with eight years behind the chair.", 8,
					new int[] {0, 1, 2, 3, 4}, List.of("Hair cutting", "Colour correction")),
			new StaffDef("Meera Nair", "meera@glowbook.dev",
					"Skin and makeup artist who loves natural, glowing finishes.", 6,
					new int[] {5, 6, 7, 4}, List.of("Skin care", "Bridal makeup")),
			new StaffDef("Sana Khan", "sana@glowbook.dev",
					"Senior stylist known for effortless cuts and treatments.", 10,
					new int[] {0, 1, 2, 3, 4, 5}, List.of("Haircuts", "Keratin")),
			new StaffDef("Kavya Reddy", "kavya@glowbook.dev",
					"Makeup artist and hairstylist for weddings and parties.", 5,
					new int[] {0, 1, 6, 7}, List.of("Party makeup", "Hair styling")),
			new StaffDef("Ananya Rao", "ananya@glowbook.dev",
					"Colourist focused on healthy, shiny hair.", 7,
					new int[] {2, 3, 5, 4}, List.of("Balayage", "Facials")),
			new StaffDef("Riya Mehta", "riya@glowbook.dev",
					"Friendly all-rounder for quick refreshes.", 4,
					new int[] {0, 1, 5, 6}, List.of("Blow-dry", "Makeup")));

	private static final List<SalonDef> SALONS = List.of(
			new SalonDef("Aura Beauty Studio", "Road No. 36, Jubilee Hills, Hyderabad",
					"A calm, light-filled studio for hair, skin and makeup by senior artists.", 1.0, new int[] {0, 1}),
			new SalonDef("Velvet Glow Salon", "Road No. 12, Banjara Hills, Hyderabad",
					"Boutique salon with a celebrity-grade colour bar and bridal suite.", 1.15, new int[] {2, 3}),
			new SalonDef("Bloom & Co. Studio", "Nanakramguda Main Road, Gachibowli, Hyderabad",
					"Friendly neighbourhood studio with quick appointments and fair prices.", 0.9, new int[] {4, 5}));

	private static final String[] REVIEW_COMMENTS = {
			"Absolutely loved my haircut. Listened carefully and the result is perfect.",
			"Lovely, relaxing facial and my skin has been glowing all week.",
			"On time, hygienic and very professional. Will book again.",
			"The colour came out exactly like the reference photo. Thank you!",
			"Great makeup for a family function, it lasted the whole night.",
			"Good service overall, a little wait at the start but worth it."
	};

	private final UserAccountRepository userRepository;
	private final SalonRepository salonRepository;
	private final ServiceCatalogRepository serviceRepository;
	private final BeauticianProfileRepository profileRepository;
	private final WeeklyScheduleRepository scheduleRepository;
	private final BookingRepository bookingRepository;
	private final ReviewRepository reviewRepository;
	private final PasswordEncoder passwordEncoder;

	public DemoDataSeeder(
			UserAccountRepository userRepository,
			SalonRepository salonRepository,
			ServiceCatalogRepository serviceRepository,
			BeauticianProfileRepository profileRepository,
			WeeklyScheduleRepository scheduleRepository,
			BookingRepository bookingRepository,
			ReviewRepository reviewRepository,
			PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.salonRepository = salonRepository;
		this.serviceRepository = serviceRepository;
		this.profileRepository = profileRepository;
		this.scheduleRepository = scheduleRepository;
		this.bookingRepository = bookingRepository;
		this.reviewRepository = reviewRepository;
		this.passwordEncoder = passwordEncoder;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (userRepository.existsByEmail("admin@glowbook.dev")) {
			log.info("Demo data already present, skipping seed.");
			return;
		}
		String hash = passwordEncoder.encode(PASSWORD);
		UserAccount admin = user(hash, "Platform Admin", "admin@glowbook.dev", UserRole.PLATFORM_ADMIN);
		UserAccount owner = user(hash, "Rohan Kapoor", "owner@glowbook.dev", UserRole.SALON_ADMIN);
		UserAccount customer = user(hash, "Aisha Verma", "customer@glowbook.dev", UserRole.CUSTOMER);
		List<UserAccount> staffUsers = new ArrayList<>();
		for (StaffDef def : STAFF) {
			staffUsers.add(user(hash, def.name(), def.email(), UserRole.BEAUTICIAN));
		}

		List<BeauticianProfile> allProfiles = new ArrayList<>();
		List<String[]> serviceIdsBySalon = new ArrayList<>();
		for (SalonDef salonDef : SALONS) {
			Salon salon = saveSalon(owner, salonDef);
			String[] serviceIds = new String[SERVICES.size()];
			for (int i = 0; i < SERVICES.size(); i++) {
				serviceIds[i] = saveService(salon, SERVICES.get(i), salonDef.priceFactor()).getId();
			}
			serviceIdsBySalon.add(serviceIds);
			for (int staffIndex : salonDef.staff()) {
				StaffDef def = STAFF.get(staffIndex);
				String[] ids = Arrays.stream(def.services()).mapToObj(i -> serviceIds[i]).toArray(String[]::new);
				BeauticianProfile profile = saveProfile(salon, staffUsers.get(staffIndex), def, ids);
				saveSchedule(profile, staffIndex == 3);
				allProfiles.add(profile);
			}
		}

		seedHistory(customer, allProfiles);
		log.warn("DEMO DATA created. Sign in with admin@glowbook.dev, owner@glowbook.dev, "
				+ "priya@glowbook.dev or customer@glowbook.dev (password: {}). Admin id={}", PASSWORD, admin.getId());
	}

	private UserAccount user(String hash, String name, String email, UserRole role) {
		Instant now = Instant.now();
		UserAccount user = new UserAccount();
		user.setName(name);
		user.setEmail(email);
		user.setPasswordHash(hash);
		user.setRoles(new HashSet<>(List.of(role)));
		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerifiedAt(now);
		user.setCreatedAt(now);
		user.setUpdatedAt(now);
		return userRepository.save(user);
	}

	private Salon saveSalon(UserAccount owner, SalonDef def) {
		Instant now = Instant.now();
		Salon salon = new Salon();
		salon.setOwnerUserId(owner.getId());
		salon.setName(def.name());
		salon.setDescription(def.description());
		salon.setAddress(def.address());
		salon.setTimezone(ZONE.getId());
		salon.setContactEmail("hello@" + def.name().toLowerCase().replaceAll("[^a-z]", "") + ".example");
		salon.setStatus(SalonStatus.ACTIVE);
		salon.setCreatedAt(now);
		salon.setUpdatedAt(now);
		return salonRepository.save(salon);
	}

	private SalonServiceItem saveService(Salon salon, Svc svc, double factor) {
		Instant now = Instant.now();
		SalonServiceItem item = new SalonServiceItem();
		item.setSalonId(salon.getId());
		item.setName(svc.name());
		item.setDescription(svc.description());
		item.setCategory(svc.category());
		item.setDurationMinutes(svc.minutes());
		item.setBufferMinutes(svc.buffer());
		item.setPrice(BigDecimal.valueOf(Math.round(svc.price() * factor / 10.0) * 10L));
		item.setCurrency("INR");
		item.setActive(true);
		item.setCreatedAt(now);
		item.setUpdatedAt(now);
		return serviceRepository.save(item);
	}

	private BeauticianProfile saveProfile(Salon salon, UserAccount user, StaffDef def, String[] serviceIds) {
		Instant now = Instant.now();
		BeauticianProfile profile = new BeauticianProfile();
		profile.setSalonId(salon.getId());
		profile.setUserId(user.getId());
		profile.setDisplayName(def.name());
		profile.setBiography(def.bio());
		profile.setSpecialties(def.specialties());
		profile.setServiceIds(List.of(serviceIds));
		profile.setYearsExperience(def.years());
		profile.setActive(true);
		profile.setCreatedAt(now);
		profile.setUpdatedAt(now);
		return profileRepository.save(profile);
	}

	private void saveSchedule(BeauticianProfile profile, boolean lateShift) {
		LocalTime start = lateShift ? LocalTime.of(11, 0) : LocalTime.of(10, 0);
		LocalTime end = lateShift ? LocalTime.of(20, 0) : LocalTime.of(19, 0);
		List<WorkingPeriod> periods = new ArrayList<>();
		for (DayOfWeek day : DayOfWeek.values()) {
			if (day != DayOfWeek.SUNDAY) {
				periods.add(new WorkingPeriod(day, start, end));
			}
		}
		WeeklySchedule schedule = new WeeklySchedule();
		schedule.setProfileId(profile.getId());
		schedule.setPeriods(periods);
		schedule.setUpdatedAt(Instant.now());
		scheduleRepository.save(schedule);
	}

	private void seedHistory(UserAccount customer, List<BeauticianProfile> profiles) {
		for (int i = 0; i < 9; i++) {
			BeauticianProfile profile = profiles.get(i % profiles.size());
			List<String> serviceIds = profile.getServiceIds();
			SalonServiceItem service = serviceRepository.findById(serviceIds.get(i % serviceIds.size())).orElseThrow();
			LocalDate day = LocalDate.now(ZONE).minusDays(2L + i * 2L);
			Instant start = day.atTime(11 + (i % 3) * 2, 0).atZone(ZONE).toInstant();
			Instant end = start.plusSeconds((service.getDurationMinutes() + service.getBufferMinutes()) * 60L);
			Instant now = Instant.now();

			Booking booking = new Booking();
			booking.setIdempotencyHash(UUID.randomUUID().toString());
			booking.setBookingId(UUID.randomUUID().toString());
			booking.setCustomerId(customer.getId());
			booking.setSalonId(profile.getSalonId());
			booking.setServiceId(service.getId());
			booking.setProfileId(profile.getId());
			booking.setLockId(profile.getId() + ":" + day);
			booking.setStartAt(start);
			booking.setEndAt(end);
			booking.setPrice(service.getPrice());
			booking.setCurrency(service.getCurrency());
			booking.setStatus(i == 8 ? BookingStatus.CANCELLED : BookingStatus.COMPLETED);
			booking.setServiceLocation(ServiceLocation.SALON);
			booking.setPaymentMethod(BookingPaymentMethod.CASH);
			booking.setCreatedAt(start.minusSeconds(3L * 24 * 3600));
			booking.setUpdatedAt(now);
			bookingRepository.save(booking);

			if (i < REVIEW_COMMENTS.length && booking.getStatus() == BookingStatus.COMPLETED) {
				Review review = new Review();
				review.setBookingId(booking.getBookingId());
				review.setCustomerId(customer.getId());
				review.setSalonId(profile.getSalonId());
				review.setBeauticianProfileId(profile.getId());
				review.setRating(i % 3 == 1 ? 4 : 5);
				review.setComment(REVIEW_COMMENTS[i]);
				review.setVisible(true);
				review.setCreatedAt(end.plusSeconds(3600));
				review.setUpdatedAt(now);
				reviewRepository.save(review);
			}
		}
	}
}
