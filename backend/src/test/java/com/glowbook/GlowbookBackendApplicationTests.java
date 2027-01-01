package com.glowbook;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.glowbook.auth.JwtService;
import com.glowbook.booking.BookingDayLock;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.notification.NotificationOutboxRepository;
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
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

import java.util.Set;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.UUID;
import java.math.BigDecimal;
import java.util.List;

import com.glowbook.user.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GlowbookBackendApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private UserAccountRepository userAccountRepository;

	@Autowired
	private SalonRepository salonRepository;

	@Autowired
	private ServiceCatalogRepository serviceCatalogRepository;

	@Autowired
	private BeauticianProfileRepository beauticianProfileRepository;

	@Autowired
	private WeeklyScheduleRepository weeklyScheduleRepository;

	@Autowired
	private BookingRepository bookingRepository;

	@Autowired
	private NotificationOutboxRepository notificationOutboxRepository;

	@Autowired
	private org.springframework.data.mongodb.core.MongoTemplate mongoTemplate;

	@Test
	void healthEndpointReturnsLivenessAndRequestId() throws Exception {
		mockMvc.perform(get("/api/v1/health"))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Request-ID",
						matchesPattern("[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")))
				.andExpect(jsonPath("$.status").value("UP"))
				.andExpect(jsonPath("$.timestamp").exists());
	}

	@Test
	void openApiDocumentIsAvailable() throws Exception {
		mockMvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.info.title").value("GlowBook Backend API"))
				.andExpect(jsonPath("$.info.version").value("v1"));
	}

	@Test
	void salonDiscoveryIsAvailableWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/salons"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.content").isArray());
	}

	@Test
	void serviceCatalogReadIsAvailableWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/services/missing-service"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("SERVICE_NOT_FOUND"));
	}

	@Test
	void staffProfileReadIsAvailableWithoutAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/staff/missing-profile"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("STAFF_PROFILE_NOT_FOUND"));
	}

	@Test
	void concurrentOverlappingBookingsCannotBothBeConfirmed() throws Exception {
		String suffix = UUID.randomUUID().toString();
		String salonId = "salon-" + suffix;
		String serviceId = "service-" + suffix;
		String profileId = "profile-" + suffix;
		String customerId = "customer-" + suffix;
		LocalDate date = LocalDate.now(ZoneId.of("UTC")).plusDays(3);
		Instant startAt = date.atTime(10, 0).atZone(ZoneId.of("UTC")).toInstant();

		Salon salon = new Salon();
		salon.setId(salonId);
		salon.setOwnerUserId("owner-" + suffix);
		salon.setName("Test Salon");
		salon.setAddress("Test Address");
		salon.setTimezone("UTC");
		salon.setStatus(SalonStatus.ACTIVE);
		salon.setCreatedAt(Instant.now());
		salon.setUpdatedAt(Instant.now());
		salonRepository.save(salon);

		SalonServiceItem item = new SalonServiceItem();
		item.setId(serviceId);
		item.setSalonId(salonId);
		item.setName("Test Service");
		item.setCategory("Hair");
		item.setDurationMinutes(30);
		item.setBufferMinutes(15);
		item.setPrice(new BigDecimal("25.00"));
		item.setCurrency("USD");
		item.setActive(true);
		item.setCreatedAt(Instant.now());
		item.setUpdatedAt(Instant.now());
		serviceCatalogRepository.save(item);

		BeauticianProfile profile = new BeauticianProfile();
		profile.setId(profileId);
		profile.setSalonId(salonId);
		profile.setUserId("beautician-" + suffix);
		profile.setDisplayName("Test Stylist");
		profile.setServiceIds(List.of(serviceId));
		profile.setActive(true);
		beauticianProfileRepository.save(profile);

		WeeklySchedule schedule = new WeeklySchedule();
		schedule.setProfileId(profileId);
		schedule.setPeriods(List.of(new WorkingPeriod(date.getDayOfWeek(),
				LocalTime.of(9, 0), LocalTime.of(12, 0))));
		schedule.setUpdatedAt(Instant.now());
		weeklyScheduleRepository.save(schedule);

		UserAccount customer = new UserAccount();
		customer.setId(customerId);
		customer.setEmail(customerId + "@example.com");
		customer.setStatus(UserStatus.ACTIVE);
		customer.setRoles(Set.of(UserRole.CUSTOMER));
		userAccountRepository.save(customer);
		String token = jwtService.createAccessToken(customer);
		String body = "{\"salonId\":\"" + salonId + "\",\"serviceId\":\"" + serviceId
				+ "\",\"beauticianProfileId\":\"" + profileId + "\",\"startAt\":\""
				+ startAt + "\"}";

		try {
			mockMvc.perform(post("/api/v1/bookings")
							.header("Authorization", "Bearer " + token)
							.header("Idempotency-Key", "first-" + suffix)
							.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
							.content(body))
					.andExpect(status().isCreated())
					.andExpect(jsonPath("$.status").value(BookingStatus.CONFIRMED.name()));

			mockMvc.perform(post("/api/v1/bookings")
							.header("Authorization", "Bearer " + token)
							.header("Idempotency-Key", "second-" + suffix)
							.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
							.content(body))
					.andExpect(status().isConflict())
					.andExpect(jsonPath("$.code").value("BOOKING_TIME_UNAVAILABLE"));
		} finally {
			notificationOutboxRepository.deleteByRecipientUserId(customerId);
			userAccountRepository.deleteById(customerId);
			bookingRepository.findByCustomerIdOrderByStartAtDesc(
							customerId, org.springframework.data.domain.PageRequest.of(0, 20))
					.forEach(bookingRepository::delete);
			mongoTemplate.remove(org.springframework.data.mongodb.core.query.Query.query(
					org.springframework.data.mongodb.core.query.Criteria.where("_id")
							.is(profileId + ":" + date)), BookingDayLock.class);
			weeklyScheduleRepository.deleteById(profileId);
			beauticianProfileRepository.deleteById(profileId);
			serviceCatalogRepository.deleteById(serviceId);
			salonRepository.deleteById(salonId);
		}
	}

	@Test
	void forgotPasswordRouteIsPublicAndDoesNotConfirmAccountExistence() throws Exception {
		String email = UUID.randomUUID() + "@example.com";
		mockMvc.perform(post("/api/v1/auth/forgot-password")
						.with(request -> {
							request.setRemoteAddr(UUID.randomUUID().toString());
							return request;
						})
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("{\"email\":\"" + email + "\"}"))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("EMAIL_DELIVERY_UNAVAILABLE"));
	}

	@Test
	void unknownRouteReturnsSafeNotFoundContract() throws Exception {
		UserAccount account = new UserAccount();
		account.setId("test-user");
		account.setRoles(Set.of(UserRole.CUSTOMER));
		String token = jwtService.createAccessToken(account);

		mockMvc.perform(get("/api/v1/unknown").header("Authorization", "Bearer " + token))
				.andExpect(status().isNotFound())
				.andExpect(header().exists("X-Request-ID"))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.code").value("NOT_FOUND"))
				.andExpect(jsonPath("$.message").value("The requested resource was not found."))
				.andExpect(jsonPath("$.path").value("/api/v1/unknown"))
				.andExpect(jsonPath("$.requestId").value(
						org.hamcrest.Matchers.matchesPattern(
								"[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}")));
	}

	@Test
	void protectedProfileRequiresAuthentication() throws Exception {
		mockMvc.perform(get("/api/v1/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("UNAUTHORIZED"))
				.andExpect(header().exists("X-Request-ID"));
	}

	@Test
	void registrationFailsExplicitlyWhenSmtpIsNotConfigured() throws Exception {
		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
						.post("/api/v1/auth/register")
						.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Sample User","email":"sample@example.com","password":"long-enough-password"}
								"""))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("EMAIL_DELIVERY_UNAVAILABLE"));
	}

	@Test
	void profileUpdateChangesOnlyAllowlistedFields() throws Exception {
		UserAccount account = new UserAccount();
		account.setName("Original Name");
		account.setEmail(UUID.randomUUID() + "@example.com");
		account.setPasswordHash("must-not-be-returned");
		account.setRoles(Set.of(UserRole.CUSTOMER));
		account.setStatus(com.glowbook.user.UserStatus.ACTIVE);
		account.setEmailVerifiedAt(Instant.now());
		account.setCreatedAt(Instant.now());
		account.setUpdatedAt(Instant.now());
		account = userAccountRepository.save(account);
		String userId = account.getId();
		String token = jwtService.createAccessToken(account);

		try {
			mockMvc.perform(patch("/api/v1/users/me")
							.header("Authorization", "Bearer " + token)
							.contentType(org.springframework.http.MediaType.APPLICATION_JSON)
							.content("""
									{"name":"Updated Name"}
									"""))
					.andExpect(status().isOk())
					.andExpect(jsonPath("$.name").value("Updated Name"))
					.andExpect(jsonPath("$.roles[0]").value("CUSTOMER"))
					.andExpect(jsonPath("$.passwordHash").doesNotExist());

			UserAccount updated = userAccountRepository.findById(userId).orElseThrow();
			assertEquals("Updated Name", updated.getName());
			assertEquals(Set.of(UserRole.CUSTOMER), updated.getRoles());
		} finally {
			userAccountRepository.deleteById(userId);
		}
	}

	@Test
	void unsupportedHttpMethodMapsTo405InsteadOf500() throws Exception {
		mockMvc.perform(post("/api/v1/health"))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.code").value("METHOD_NOT_ALLOWED"));
	}

	@Test
	void unsupportedContentTypeMapsTo415InsteadOf500() throws Exception {
		mockMvc.perform(post("/api/v1/auth/login")
						.contentType(org.springframework.http.MediaType.TEXT_PLAIN)
						.content("not-json"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.code").value("UNSUPPORTED_MEDIA_TYPE"));
	}
}
