package com.glowbook.portal;

import java.math.BigDecimal;
import java.time.Instant;

import com.glowbook.booking.BookingPaymentMethod;
import com.glowbook.booking.BookingStatus;
import com.glowbook.booking.ServiceLocation;
import com.glowbook.payment.PaymentStatus;

public record BookingDetailResponse(
		String bookingId,
		String salonId,
		String salonName,
		String salonTimezone,
		String serviceId,
		String serviceName,
		String serviceCategory,
		String beauticianProfileId,
		String beauticianName,
		String customerId,
		String customerName,
		String customerEmail,
		Instant startAt,
		Instant endAt,
		BigDecimal price,
		String currency,
		BookingStatus status,
		ServiceLocation serviceLocation,
		String homeAddress,
		BookingPaymentMethod paymentMethod,
		PaymentStatus paymentStatus,
		Integer reviewRating,
		Instant createdAt) {
}
