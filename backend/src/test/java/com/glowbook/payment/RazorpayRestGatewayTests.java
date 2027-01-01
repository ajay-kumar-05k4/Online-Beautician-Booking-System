package com.glowbook.payment;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
class RazorpayRestGatewayTests {
	@Test
	void verifiesClientAndWebhookSignaturesWithoutAcceptingTamperedPayloads() throws Exception {
		RazorpayRestGateway gateway = new RazorpayRestGateway(
				"https://example.invalid", "key-id", "key-secret", "webhook-secret");
		String orderId = "order-1";
		String paymentId = "payment-1";
		String clientSignature = sign("key-secret", orderId + "|" + paymentId);
		String payload = "{\"event\":\"payment.captured\"}";
		String webhookSignature = sign("webhook-secret", payload);

		assertTrue(gateway.verifyClientSignature(orderId, paymentId, clientSignature));
		assertFalse(gateway.verifyClientSignature(orderId, paymentId, sign("key-secret", "tampered")));
		assertTrue(gateway.verifyWebhookSignature(payload, webhookSignature));
		assertFalse(gateway.verifyWebhookSignature(payload + " ", webhookSignature));
		assertFalse(gateway.verifyWebhookSignature(payload, "not-hex"));
	}

	@Test
	void reportsWebhookReadinessSeparatelyFromPaymentCredentials() {
		RazorpayRestGateway gateway = new RazorpayRestGateway(
				"https://example.invalid", "key-id", "key-secret", "");

		assertTrue(gateway.isConfigured());
		assertFalse(gateway.isWebhookConfigured());
	}

	private String sign(String secret, String value) throws Exception {
		Mac mac = Mac.getInstance("HmacSHA256");
		mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
		return HexFormat.of().formatHex(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
	}
}
