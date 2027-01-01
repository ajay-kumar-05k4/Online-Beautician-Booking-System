package com.glowbook.payment;

import java.util.UUID;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Primary;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

import com.glowbook.common.exception.ApiException;

/**
 * Local-development payment provider. Enabled only with glowbook.payment.mock-enabled=true.
 * It lets the whole pay-and-refund flow run without Razorpay credentials. Never enable in production.
 */
@Component
@Primary
@ConditionalOnProperty(name = "glowbook.payment.mock-enabled", havingValue = "true")
public class MockRazorpayGateway implements RazorpayOrderGateway {
	public static final String MOCK_SIGNATURE = "mock_signature";
	private static final String ORDER_PREFIX = "order_mock_";
	private static final String PAYMENT_PREFIX = "pay_mock_";

	@Override
	public boolean isConfigured() {
		return true;
	}

	@Override
	public boolean isWebhookConfigured() {
		return false;
	}

	@Override
	public RazorpayOrder createOrder(long amountMinor, String currency, String receipt) {
		String suffix = UUID.randomUUID().toString().substring(0, 8);
		return new RazorpayOrder(ORDER_PREFIX + amountMinor + "_" + currency + "_" + suffix);
	}

	@Override
	public RazorpayPayment fetchPayment(String paymentId) {
		if (paymentId == null || !paymentId.startsWith(PAYMENT_PREFIX)) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT", "Unknown mock payment.");
		}
		String orderId = paymentId.substring(PAYMENT_PREFIX.length());
		String[] parts = orderId.split("_");
		if (parts.length < 5) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT", "Malformed mock payment.");
		}
		return new RazorpayPayment(paymentId, orderId, Long.parseLong(parts[2]), parts[3], "captured");
	}

	@Override
	public RazorpayRefund refund(String paymentId, long amountMinor, String receipt) {
		return new RazorpayRefund("rfnd_mock_" + UUID.randomUUID().toString().substring(0, 8),
				paymentId, amountMinor, "processed");
	}

	@Override
	public boolean verifyClientSignature(String orderId, String paymentId, String signature) {
		return MOCK_SIGNATURE.equals(signature) && paymentId != null
				&& paymentId.equals(PAYMENT_PREFIX + orderId);
	}

	@Override
	public boolean verifyWebhookSignature(String payload, String signature) {
		return false;
	}
}
