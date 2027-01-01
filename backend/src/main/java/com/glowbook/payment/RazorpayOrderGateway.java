package com.glowbook.payment;

public interface RazorpayOrderGateway {
	boolean isConfigured();

	boolean isWebhookConfigured();

	RazorpayOrder createOrder(long amountMinor, String currency, String receipt);

	RazorpayPayment fetchPayment(String paymentId);

	RazorpayRefund refund(String paymentId, long amountMinor, String receipt);

	boolean verifyClientSignature(String orderId, String paymentId, String signature);

	boolean verifyWebhookSignature(String payload, String signature);

	record RazorpayOrder(String id) {}

	record RazorpayPayment(String id, String orderId, long amount, String currency, String status) {}

	record RazorpayRefund(String id, String paymentId, long amount, String status) {}
}
