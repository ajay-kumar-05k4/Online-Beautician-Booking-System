package com.glowbook.booking;

import java.math.BigDecimal;
import java.time.Instant;

public record BookingResponse(
		String bookingId,
		String salonId,
		String serviceId,
		String beauticianProfileId,
		Instant startAt,
		Instant endAt,
		BigDecimal price,
		String currency,
		BookingStatus status,
		Instant createdAt,
		ServiceLocation serviceLocation,
		String homeAddress,
		BookingPaymentMethod paymentMethod) {

	public BookingResponse(
			String bookingId,
			String salonId,
			String serviceId,
			String beauticianProfileId,
			Instant startAt,
			Instant endAt,
			BigDecimal price,
			String currency,
			BookingStatus status,
			Instant createdAt) {
		this(bookingId, salonId, serviceId, beauticianProfileId, startAt, endAt, price,
				currency, status, createdAt, ServiceLocation.SALON, null, BookingPaymentMethod.ONLINE);
	}

	public static BookingResponse from(Booking booking) {
		return new BookingResponse(booking.getBookingId(), booking.getSalonId(),
				booking.getServiceId(), booking.getProfileId(), booking.getStartAt(),
				booking.getEndAt(), booking.getPrice(), booking.getCurrency(),
				booking.getStatus(), booking.getCreatedAt(),
				booking.getServiceLocation() == null ? ServiceLocation.SALON : booking.getServiceLocation(),
				booking.getHomeAddress(),
				booking.getPaymentMethod() == null ? BookingPaymentMethod.ONLINE : booking.getPaymentMethod());
	}
}
