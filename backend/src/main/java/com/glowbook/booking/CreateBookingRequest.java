package com.glowbook.booking;

import java.time.Instant;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateBookingRequest(
		@NotBlank String salonId,
		@NotBlank String serviceId,
		@NotBlank String beauticianProfileId,
		@NotNull Instant startAt,
		ServiceLocation serviceLocation,
		@Size(max = 300) String homeAddress,
		BookingPaymentMethod paymentMethod) {

	public CreateBookingRequest(
			String salonId,
			String serviceId,
			String beauticianProfileId,
			Instant startAt) {
		this(salonId, serviceId, beauticianProfileId, startAt,
				ServiceLocation.SALON, null, BookingPaymentMethod.ONLINE);
	}
}
