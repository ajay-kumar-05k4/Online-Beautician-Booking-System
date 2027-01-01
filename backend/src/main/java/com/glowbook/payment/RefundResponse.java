package com.glowbook.payment;

import java.time.Instant;

public record RefundResponse(
		String bookingId,
		String providerRefundId,
		long amountMinor,
		String currency,
		RefundStatus status,
		String reason,
		Instant createdAt) {

	static RefundResponse from(Refund refund) {
		return new RefundResponse(refund.getBookingId(), refund.getProviderRefundId(),
				refund.getAmountMinor(), refund.getCurrency(), refund.getStatus(),
				refund.getReason(), refund.getCreatedAt());
	}
}
