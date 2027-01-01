package com.glowbook.auth;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Local-development fallback used only when no SMTP host is configured at all.
 * It logs the token and, when {@code glowbook.auth.dev-auto-verify=true}, verifies the
 * account immediately so sign-up works without a mail server.
 */
@Component
@Profile("dev")
@ConditionalOnProperty(prefix = "spring.mail", name = "host", havingValue = "__never__", matchIfMissing = true)
public class DevEmailVerificationEmailSender implements EmailVerificationEmailSender {
	private static final Logger log = LoggerFactory.getLogger(DevEmailVerificationEmailSender.class);

	private final ObjectProvider<AuthService> authService;
	private final boolean autoVerify;

	public DevEmailVerificationEmailSender(
			ObjectProvider<AuthService> authService,
			@Value("${glowbook.auth.dev-auto-verify:false}") boolean autoVerify) {
		this.authService = authService;
		this.autoVerify = autoVerify;
	}

	@Override
	public void sendVerificationToken(String email, String token) {
		log.warn("DEV MAIL (no SMTP configured) verification token for {}: {}", email, token);
		if (autoVerify) {
			authService.getObject().verifyContact(new VerifyContactRequest(email, token));
			log.warn("DEV MAIL account {} auto-verified.", email);
		}
	}

	@Override
	public void sendPasswordResetToken(String email, String token) {
		log.warn("DEV MAIL (no SMTP configured) password reset token for {}: {}", email, token);
	}
}
