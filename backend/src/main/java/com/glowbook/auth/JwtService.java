package com.glowbook.auth;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

import com.glowbook.user.UserAccount;

@Service
public class JwtService {
	private final JwtEncoder jwtEncoder;
	private final String issuer;
	private final Duration accessTokenTtl;

	public JwtService(
			JwtEncoder jwtEncoder,
			@Value("${glowbook.security.jwt.issuer}") String issuer,
			@Value("${glowbook.security.jwt.access-token-ttl}") Duration accessTokenTtl) {
		this.jwtEncoder = jwtEncoder;
		this.issuer = issuer;
		this.accessTokenTtl = accessTokenTtl;
	}

	public String createAccessToken(UserAccount user) {
		Instant issuedAt = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer(issuer)
				.subject(user.getId())
				.issuedAt(issuedAt)
				.expiresAt(issuedAt.plus(accessTokenTtl))
				.claim("roles", user.getRoles().stream().map(role -> role.name()).toList())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
	}

	public long accessTokenExpiresInSeconds() {
		return accessTokenTtl.toSeconds();
	}
}
