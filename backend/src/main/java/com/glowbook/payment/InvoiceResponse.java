package com.glowbook.payment;

import java.math.BigDecimal;
import java.time.Instant;

import com.glowbook.booking.BookingStatus;

public record InvoiceResponse(
		String bookingId,
		String salonName,
		String serviceName,
		Instant appointmentStart,
		Instant appointmentEnd,
		BigDecimal amount,
		String currency,
		BookingStatus appointmentStatus,
		PaymentStatus paymentStatus,
		long refundedAmountMinor) {}
