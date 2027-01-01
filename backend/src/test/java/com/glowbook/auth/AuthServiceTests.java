package com.glowbook.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.support.StaticListableBeanFactory;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.glowbook.user.UserAccount;
import com.glowbook.user.UserAccountRepository;
import com.glowbook.user.UserRole;
import com.glowbook.user.UserStatus;

class AuthServiceTests {

	@Test
	void registrationNormalizesEmailHashesPasswordAndAssignsOnlyCustomerRole() {
		UserAccountRepository userRepository = mock(UserAccountRepository.class);
		EmailVerificationTokenRepository tokenRepository = mock(EmailVerificationTokenRepository.class);
		PasswordResetTokenRepository passwordResetTokenRepository = mock(PasswordResetTokenRepository.class);
		org.springframework.data.mongodb.core.MongoTemplate mongoTemplate =
				mock(org.springframework.data.mongodb.core.MongoTemplate.class);
		MongoRateLimitService rateLimitService = mock(MongoRateLimitService.class);
		PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
		JwtService jwtService = mock(JwtService.class);
		RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
		EmailVerificationEmailSender sender = mock(EmailVerificationEmailSender.class);
		@SuppressWarnings("unchecked")
		ObjectProvider<EmailVerificationEmailSender> senderProvider = mock(ObjectProvider.class);
		when(senderProvider.getIfAvailable()).thenReturn(sender);
		when(userRepository.existsByEmail("person@example.com")).thenReturn(false);
		when(passwordEncoder.encode("correct-horse-battery-staple"))
				.thenReturn("bcrypt-hash");
		when(userRepository.save(any(UserAccount.class))).thenAnswer(invocation -> {
			UserAccount user = invocation.getArgument(0);
			user.setId("user-1");
			return user;
		});
		when(tokenRepository.save(any(EmailVerificationToken.class)))
				.thenAnswer(invocation -> invocation.getArgument(0));
		AtomicReference<String> sentToken = new AtomicReference<>();
		org.mockito.Mockito.doAnswer(invocation -> {
			sentToken.set(invocation.getArgument(1));
			return null;
		}).when(sender).sendVerificationToken(any(), any());

		AuthService authService = new AuthService(
				userRepository,
				tokenRepository,
				passwordResetTokenRepository,
				mongoTemplate,
				rateLimitService,
				passwordEncoder,
				jwtService,
				refreshTokenService,
				senderProvider,
				Duration.ofHours(24),
				Duration.ofMinutes(1),
				Duration.ofMinutes(30));

		RegisterResponse response = authService.register(new RegisterRequest(
				"Person Name", "  PERSON@EXAMPLE.COM ", "correct-horse-battery-staple"));

		assertEquals("person@example.com", response.email());
		assertEquals(UserStatus.PENDING_VERIFICATION.name(), response.status());
		assertNotNull(sentToken.get());
		org.mockito.ArgumentCaptor<UserAccount> userCaptor = org.mockito.ArgumentCaptor.forClass(UserAccount.class);
		org.mockito.Mockito.verify(userRepository).save(userCaptor.capture());
		UserAccount storedUser = userCaptor.getValue();
		assertEquals("bcrypt-hash", storedUser.getPasswordHash());
		assertNotEquals("correct-horse-battery-staple", storedUser.getPasswordHash());
		assertEquals(Set.of(UserRole.CUSTOMER), storedUser.getRoles());
		assertEquals(UserStatus.PENDING_VERIFICATION, storedUser.getStatus());

		org.mockito.ArgumentCaptor<EmailVerificationToken> tokenCaptor =
				org.mockito.ArgumentCaptor.forClass(EmailVerificationToken.class);
		org.mockito.Mockito.verify(tokenRepository, org.mockito.Mockito.times(2)).save(tokenCaptor.capture());
		assertNotEquals(sentToken.get(), tokenCaptor.getAllValues().get(0).getTokenHash());
		assertNotEquals(sentToken.get(), tokenCaptor.getAllValues().get(1).getTokenHash());
	}

	@Test
	void loginUsesSameCredentialErrorForUnknownEmailAndWrongPassword() {
		UserAccountRepository userRepository = mock(UserAccountRepository.class);
		EmailVerificationTokenRepository tokenRepository = mock(EmailVerificationTokenRepository.class);
		PasswordResetTokenRepository passwordResetTokenRepository = mock(PasswordResetTokenRepository.class);
		PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
		@SuppressWarnings("unchecked")
		ObjectProvider<EmailVerificationEmailSender> senderProvider = mock(ObjectProvider.class);
		UserAccount account = new UserAccount();
		account.setPasswordHash("stored-hash");
		when(userRepository.findByEmail("known@example.com")).thenReturn(Optional.of(account));
		when(userRepository.findByEmail("unknown@example.com")).thenReturn(Optional.empty());
		when(passwordEncoder.matches("wrong-password", "stored-hash")).thenReturn(false);
		AuthService authService = new AuthService(
				userRepository,
				tokenRepository,
				passwordResetTokenRepository,
				mock(org.springframework.data.mongodb.core.MongoTemplate.class),
				mock(MongoRateLimitService.class),
				passwordEncoder,
				mock(JwtService.class),
				mock(RefreshTokenService.class),
				senderProvider,
				Duration.ofHours(24),
				Duration.ofMinutes(1),
				Duration.ofMinutes(30));

		AuthApiException unknownEmail = assertThrows(AuthApiException.class,
				() -> authService.login(new AuthRequest("unknown@example.com", "wrong-password"), "127.0.0.1"));
		AuthApiException wrongPassword = assertThrows(AuthApiException.class,
				() -> authService.login(new AuthRequest("known@example.com", "wrong-password"), "127.0.0.1"));

		assertEquals(unknownEmail.getStatus(), wrongPassword.getStatus());
		assertEquals(unknownEmail.getCode(), wrongPassword.getCode());
		assertEquals(unknownEmail.getMessage(), wrongPassword.getMessage());
	}

	@Test
	void passwordResetRequestUsesSameMessageAndStoresOnlyATokenHash() {
		UserAccountRepository userRepository = mock(UserAccountRepository.class);
		EmailVerificationTokenRepository verificationRepository = mock(EmailVerificationTokenRepository.class);
		PasswordResetTokenRepository resetRepository = mock(PasswordResetTokenRepository.class);
		EmailVerificationEmailSender sender = mock(EmailVerificationEmailSender.class);
		@SuppressWarnings("unchecked")
		ObjectProvider<EmailVerificationEmailSender> senderProvider = mock(ObjectProvider.class);
		when(senderProvider.getIfAvailable()).thenReturn(sender);
		UserAccount account = new UserAccount();
		account.setId("user-1");
		account.setStatus(UserStatus.ACTIVE);
		when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(account));
		AtomicReference<PasswordResetToken> savedToken = new AtomicReference<>();
		when(resetRepository.save(any(PasswordResetToken.class))).thenAnswer(invocation -> {
			PasswordResetToken token = invocation.getArgument(0);
			savedToken.set(token);
			return token;
		});
		AtomicReference<String> sentToken = new AtomicReference<>();
		org.mockito.Mockito.doAnswer(invocation -> {
			sentToken.set(invocation.getArgument(1));
			return null;
		}).when(sender).sendPasswordResetToken(any(), any());

		AuthService authService = new AuthService(
				userRepository,
				verificationRepository,
				resetRepository,
				mock(org.springframework.data.mongodb.core.MongoTemplate.class),
				mock(MongoRateLimitService.class),
				mock(PasswordEncoder.class),
				mock(JwtService.class),
				mock(RefreshTokenService.class),
				senderProvider,
				Duration.ofHours(24),
				Duration.ofMinutes(1),
				Duration.ofMinutes(30));

		PasswordResetResponse response = authService.requestPasswordReset(
				new ForgotPasswordRequest("PERSON@EXAMPLE.COM"), "127.0.0.1");

		assertEquals("If the account is eligible, password reset instructions will be sent.",
				response.message());
		assertNotNull(savedToken.get());
		assertNotNull(sentToken.get());
		assertNotEquals(sentToken.get(), savedToken.get().getTokenHash());
	}

	@Test
	void passwordResetUpdatesPasswordAndRevokesRefreshTokens() {
		UserAccountRepository userRepository = mock(UserAccountRepository.class);
		UserAccount user = new UserAccount();
		user.setId("user-1");
		user.setEmail("person@example.com");
		user.setStatus(UserStatus.ACTIVE);
		when(userRepository.findByEmail("person@example.com")).thenReturn(Optional.of(user));
		org.springframework.data.mongodb.core.MongoTemplate mongoTemplate =
				mock(org.springframework.data.mongodb.core.MongoTemplate.class);
		when(mongoTemplate.findAndRemove(
				any(org.springframework.data.mongodb.core.query.Query.class),
				org.mockito.ArgumentMatchers.eq(PasswordResetToken.class)))
				.thenReturn(new PasswordResetToken());
		PasswordEncoder passwordEncoder = mock(PasswordEncoder.class);
		when(passwordEncoder.encode("new-secure-password")).thenReturn("new-hash");
		RefreshTokenService refreshTokenService = mock(RefreshTokenService.class);
		AuthService authService = new AuthService(
				userRepository,
				mock(EmailVerificationTokenRepository.class),
				mock(PasswordResetTokenRepository.class),
				mongoTemplate,
				mock(MongoRateLimitService.class),
				passwordEncoder,
				mock(JwtService.class),
				refreshTokenService,
				new StaticListableBeanFactory().getBeanProvider(EmailVerificationEmailSender.class),
				Duration.ofHours(24),
				Duration.ofMinutes(1),
				Duration.ofMinutes(30));

		authService.resetPassword(new ResetPasswordRequest(
				"person@example.com", "a".repeat(43), "new-secure-password"), "127.0.0.1");

		assertEquals("new-hash", user.getPasswordHash());
		org.mockito.Mockito.verify(userRepository).save(user);
		org.mockito.Mockito.verify(refreshTokenService).revokeAll("user-1");
	}
}
