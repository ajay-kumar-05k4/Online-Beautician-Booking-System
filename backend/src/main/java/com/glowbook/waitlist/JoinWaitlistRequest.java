package com.glowbook.waitlist;

import java.time.LocalDate;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record JoinWaitlistRequest(
		@NotBlank String salonId,
		@NotBlank String serviceId,
		String beauticianProfileId,
		@NotNull LocalDate date) {}
