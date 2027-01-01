package com.glowbook.payment;

public record PaymentOrderResponse(
		String bookingId,
		String providerOrderId,
		String publicKeyId,
		long amountMinor,
		String currency,
		PaymentStatus status) {}
