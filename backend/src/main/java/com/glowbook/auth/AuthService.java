package com.glowbook.auth;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Locale;
import java.util.Optional;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

@Service
public class AuthService {
	private static final SecureRandom RANDOM = new SecureRandom();
	private static final String GENERIC_RESET_MESSAGE =
			"If the account is eligible, password reset instructions will be sent.";

	private final UserAccountRepository userRepository;
	private final EmailVerificationTokenRepository verificationTokenRepository;
	private final PasswordResetTokenRepository passwordResetTokenRepository;
	private final MongoTemplate mongoTemplate;
	private final MongoRateLimitService rateLimitService;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;
	private final RefreshTokenService refreshTokenService;
	private final ObjectProvider<EmailVerificationEmailSender> emailSenderProvider;
	private final Duration verificationTokenTtl;
	private final Duration resendCooldown;
	private final Duration passwordResetTokenTtl;

	public AuthService(
			UserAccountRepository userRepository,
			EmailVerificationTokenRepository verificationTokenRepository,
			PasswordResetTokenRepository passwordResetTokenRepository,
			MongoTemplate mongoTemplate,
			MongoRateLimitService rateLimitService,
			PasswordEncoder passwordEncoder,
			JwtService jwtService,
			RefreshTokenService refreshTokenService,
			ObjectProvider<EmailVerificationEmailSender> emailSenderProvider,
			@Value("${glowbook.security.verification.token-ttl}") Duration verificationTokenTtl,
			@Value("${glowbook.security.verification.resend-cooldown}") Duration resendCooldown,
			@Value("${glowbook.security.password-reset.token-ttl}") Duration passwordResetTokenTtl) {
		this.userRepository = userRepository;
		this.verificationTokenRepository = verificationTokenRepository;
		this.passwordResetTokenRepository = passwordResetTokenRepository;
		this.mongoTemplate = mongoTemplate;
		this.rateLimitService = rateLimitService;
		this.passwordEncoder = passwordEncoder;
		this.jwtService = jwtService;
		this.refreshTokenService = refreshTokenService;
		this.emailSenderProvider = emailSenderProvider;
		this.verificationTokenTtl = verificationTokenTtl;
		this.resendCooldown = resendCooldown;
		this.passwordResetTokenTtl = passwordResetTokenTtl;
	}

	public RegisterResponse register(RegisterRequest request) {
		EmailVerificationEmailSender emailSender = requireEmailSender();
		String email = normalizeEmail(request.email());
		if (userRepository.existsByEmail(email)) {
			throw new AuthApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED",
					"An account with this email already exists.");
		}

		Instant now = Instant.now();
		UserAccount user = new UserAccount();
		user.setName(request.name().trim());
		user.setEmail(email);
		user.setPasswordHash(passwordEncoder.encode(request.password()));
		user.setRoles(java.util.Set.of(UserRole.CUSTOMER));
		user.setStatus(UserStatus.PENDING_VERIFICATION);
		user.setCreatedAt(now);
		user.setUpdatedAt(now);

		try {
			user = userRepository.save(user);
		} catch (DuplicateKeyException exception) {
			throw duplicateEmail();
		}

		GeneratedVerificationToken generatedToken = createVerificationToken(user.getId(), now);
		verificationTokenRepository.save(generatedToken.token());
		sendVerificationEmail(emailSender, email, generatedToken);
		return new RegisterResponse(user.getId(), email, UserStatus.PENDING_VERIFICATION.name(),
				"Check your email to verify your account.");
	}

	public AuthTokenResponse login(AuthRequest request, String clientIp) {
		String email = normalizeEmail(request.email());
		rateLimitService.check("login-ip", clientIp, 60, Duration.ofMinutes(15));
		rateLimitService.check("login-account", clientIp + ":" + email, 10, Duration.ofMinutes(15));
		Optional<UserAccount> account = userRepository.findByEmail(email);
		if (account.isEmpty() || !passwordEncoder.matches(request.password(), account.get().getPasswordHash())) {
			throw new AuthApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
					"Email or password is incorrect.");
		}

		UserAccount user = account.get();
		if (user.getStatus() == UserStatus.PENDING_VERIFICATION) {
			throw new AuthApiException(HttpStatus.FORBIDDEN, "CONTACT_NOT_VERIFIED",
					"Verify your email before signing in.");
		}
		if (user.getStatus() != UserStatus.ACTIVE) {
			throw new AuthApiException(HttpStatus.FORBIDDEN, "ACCOUNT_UNAVAILABLE",
					"This account is not available.");
		}
		return issueTokens(user);
	}

	public void verifyContact(VerifyContactRequest request) {
		String email = normalizeEmail(request.email());
		UserAccount user = userRepository.findByEmail(email)
				.orElseThrow(this::invalidVerificationToken);
		String tokenHash = TokenDigest.sha256(request.token());
		Instant now = Instant.now();
		Query query = Query.query(Criteria.where("_id").is(user.getId())
				.and("tokenHash").is(tokenHash)
				.and("expiresAt").gt(now));
		EmailVerificationToken token = mongoTemplate.findAndRemove(query, EmailVerificationToken.class);
		if (token == null || user.getStatus() != UserStatus.PENDING_VERIFICATION) {
			throw invalidVerificationToken();
		}

		user.setStatus(UserStatus.ACTIVE);
		user.setEmailVerifiedAt(now);
		user.setUpdatedAt(now);
		userRepository.save(user);
	}

	public void resendVerification(ResendVerificationRequest request, String clientIp) {
		String email = normalizeEmail(request.email());
		rateLimitService.check("verification-resend-ip", clientIp, 30, Duration.ofHours(1));
		rateLimitService.check("verification-resend-account",
				clientIp + ":" + email, 3, Duration.ofHours(1));
		EmailVerificationEmailSender emailSender = requireEmailSender();
		Optional<UserAccount> account = userRepository.findByEmail(email);
		if (account.isEmpty() || account.get().getStatus() != UserStatus.PENDING_VERIFICATION) {
			return;
		}

		UserAccount user = account.get();
		Instant now = Instant.now();
		Optional<EmailVerificationToken> existing = verificationTokenRepository.findById(user.getId());
		if (existing.isPresent()
				&& existing.get().getLastSentAt() != null
				&& existing.get().getLastSentAt().plus(resendCooldown).isAfter(now)) {
			return;
		}

		GeneratedVerificationToken generatedToken = createVerificationToken(user.getId(), now);
		verificationTokenRepository.save(generatedToken.token());
		sendVerificationEmail(emailSender, email, generatedToken);
	}

	public PasswordResetResponse requestPasswordReset(ForgotPasswordRequest request, String clientIp) {
		String email = normalizeEmail(request.email());
		rateLimitService.check("password-reset-request-ip", clientIp, 30, Duration.ofHours(1));
		rateLimitService.check("password-reset-request-account",
				clientIp + ":" + email, 3, Duration.ofHours(1));
		EmailVerificationEmailSender emailSender = requireEmailSender();
		Optional<UserAccount> account = userRepository.findByEmail(email);
		if (account.isEmpty() || account.get().getStatus() != UserStatus.ACTIVE) {
			return new PasswordResetResponse(GENERIC_RESET_MESSAGE);
		}

		GeneratedPasswordResetToken generatedToken =
				createPasswordResetToken(account.get().getId(), Instant.now());
		passwordResetTokenRepository.save(generatedToken.token());
		try {
			emailSender.sendPasswordResetToken(email, generatedToken.rawToken());
		} catch (MailException exception) {
			throw new AuthApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_FAILED",
					"Password reset email could not be sent. Please try again later.");
		}
		return new PasswordResetResponse(GENERIC_RESET_MESSAGE);
	}

	public void resetPassword(ResetPasswordRequest request, String clientIp) {
		String email = normalizeEmail(request.email());
		rateLimitService.check("password-reset-complete-ip", clientIp, 30, Duration.ofHours(1));
		rateLimitService.check("password-reset-complete-account",
				clientIp + ":" + email, 10, Duration.ofHours(1));
		UserAccount user = userRepository.findByEmail(email).orElseThrow(this::invalidPasswordResetToken);
		Instant now = Instant.now();
		Query query = Query.query(Criteria.where("_id").is(user.getId())
				.and("tokenHash").is(TokenDigest.sha256(request.token()))
				.and("expiresAt").gt(now));
		PasswordResetToken token = mongoTemplate.findAndRemove(query, PasswordResetToken.class);
		if (token == null || user.getStatus() != UserStatus.ACTIVE) {
			throw invalidPasswordResetToken();
		}

		user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
		user.setUpdatedAt(now);
		userRepository.save(user);
		refreshTokenService.revokeAll(user.getId());
	}

	public AuthTokenResponse refresh(RefreshRequest request) {
		String userId = refreshTokenService.consume(request.refreshToken());
		UserAccount user = userRepository.findById(userId)
				.filter(account -> account.getStatus() == UserStatus.ACTIVE)
				.orElseThrow(this::invalidRefreshToken);
		return issueTokens(user);
	}

	public void logout(RefreshRequest request) {
		refreshTokenService.revoke(request.refreshToken());
	}

	public UserAccount getActiveUser(String userId) {
		return userRepository.findById(userId)
				.filter(account -> account.getStatus() == UserStatus.ACTIVE)
				.orElseThrow(() -> new AuthApiException(HttpStatus.NOT_FOUND, "USER_NOT_FOUND",
						"The user was not found."));
	}

	public UserAccount updateName(String userId, String name) {
		UserAccount user = getActiveUser(userId);
		user.setName(name.trim());
		user.setUpdatedAt(Instant.now());
		return userRepository.save(user);
	}

	private AuthTokenResponse issueTokens(UserAccount user) {
		return new AuthTokenResponse(
				jwtService.createAccessToken(user),
				refreshTokenService.create(user.getId()),
				"Bearer",
				jwtService.accessTokenExpiresInSeconds());
	}

	private GeneratedVerificationToken createVerificationToken(String userId, Instant now) {
		byte[] randomBytes = new byte[32];
		RANDOM.nextBytes(randomBytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
		EmailVerificationToken token = new EmailVerificationToken();
		token.setUserId(userId);
		token.setTokenHash(TokenDigest.sha256(rawToken));
		token.setCreatedAt(now);
		token.setExpiresAt(now.plus(verificationTokenTtl));
		token.setLastSentAt(null);
		return new GeneratedVerificationToken(token, rawToken);
	}

	private GeneratedPasswordResetToken createPasswordResetToken(String userId, Instant now) {
		byte[] randomBytes = new byte[32];
		RANDOM.nextBytes(randomBytes);
		String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);
		PasswordResetToken token = new PasswordResetToken();
		token.setUserId(userId);
		token.setTokenHash(TokenDigest.sha256(rawToken));
		token.setCreatedAt(now);
		token.setExpiresAt(now.plus(passwordResetTokenTtl));
		return new GeneratedPasswordResetToken(token, rawToken);
	}

	private void sendVerificationEmail(
			EmailVerificationEmailSender emailSender,
			String email,
			GeneratedVerificationToken generatedToken) {
		try {
			emailSender.sendVerificationToken(email, generatedToken.rawToken());
		} catch (MailException exception) {
			throw new AuthApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_FAILED",
					"Verification email could not be sent. Please try again later.");
		}
		EmailVerificationToken token = generatedToken.token();
		token.setLastSentAt(Instant.now());
		verificationTokenRepository.save(token);
	}

	private EmailVerificationEmailSender requireEmailSender() {
		EmailVerificationEmailSender sender = emailSenderProvider.getIfAvailable();
		if (sender == null) {
			throw new AuthApiException(HttpStatus.SERVICE_UNAVAILABLE, "EMAIL_DELIVERY_UNAVAILABLE",
					"Email verification is not configured.");
		}
		return sender;
	}

	private String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	private AuthApiException duplicateEmail() {
		return new AuthApiException(HttpStatus.CONFLICT, "EMAIL_ALREADY_REGISTERED",
				"An account with this email already exists.");
	}

	private AuthApiException invalidVerificationToken() {
		return new AuthApiException(HttpStatus.BAD_REQUEST, "INVALID_VERIFICATION_TOKEN",
				"The verification token is invalid or expired.");
	}

	private AuthApiException invalidRefreshToken() {
		return new AuthApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
				"The refresh token is invalid or expired.");
	}

	private AuthApiException invalidPasswordResetToken() {
		return new AuthApiException(HttpStatus.BAD_REQUEST, "INVALID_PASSWORD_RESET_TOKEN",
				"The password reset token is invalid or expired.");
	}

	private record GeneratedVerificationToken(EmailVerificationToken token, String rawToken) {
	}

	private record GeneratedPasswordResetToken(PasswordResetToken token, String rawToken) {
	}
}
