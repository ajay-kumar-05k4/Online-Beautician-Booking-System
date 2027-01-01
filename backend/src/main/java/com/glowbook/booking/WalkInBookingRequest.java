package com.glowbook.booking;

import java.time.Instant;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** A booking created by staff on behalf of an existing customer account (walk-in or phone booking). */
public record WalkInBookingRequest(
		@NotBlank @Email @Size(max = 254) String customerEmail,
		@NotBlank String serviceId,
		@NotBlank String beauticianProfileId,
		@NotNull Instant startAt,
		BookingPaymentMethod paymentMethod) {
}
