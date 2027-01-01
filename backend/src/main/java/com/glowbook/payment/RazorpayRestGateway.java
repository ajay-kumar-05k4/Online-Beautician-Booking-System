package com.glowbook.payment;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.glowbook.common.exception.ApiException;

@Component
public class RazorpayRestGateway implements RazorpayOrderGateway {
	private final RestClient restClient;
	private final String keyId;
	private final String keySecret;
	private final String webhookSecret;

	public RazorpayRestGateway(
			@Value("${glowbook.payment.razorpay.base-url:https://api.razorpay.com/v1}") String baseUrl,
			@Value("${glowbook.payment.razorpay.key-id:}") String keyId,
			@Value("${glowbook.payment.razorpay.key-secret:}") String keySecret,
			@Value("${glowbook.payment.razorpay.webhook-secret:}") String webhookSecret) {
		this.restClient = RestClient.builder().baseUrl(baseUrl).build();
		this.keyId = keyId;
		this.keySecret = keySecret;
		this.webhookSecret = webhookSecret;
	}

	@Override
	public boolean isConfigured() {
		return !keyId.isBlank() && !keySecret.isBlank();
	}

	@Override
	public boolean isWebhookConfigured() {
		return isConfigured() && !webhookSecret.isBlank();
	}

	@Override
	public RazorpayOrder createOrder(long amountMinor, String currency, String receipt) {
		return request(() -> restClient.post().uri("/orders")
				.headers(headers -> headers.setBasicAuth(keyId, keySecret))
				.body(Map.of("amount", amountMinor, "currency", currency, "receipt", receipt))
				.retrieve().body(RazorpayOrder.class));
	}

	@Override
	public RazorpayPayment fetchPayment(String paymentId) {
		return request(() -> restClient.get().uri("/payments/{paymentId}", paymentId)
				.headers(headers -> headers.setBasicAuth(keyId, keySecret))
				.retrieve().body(RazorpayPayment.class));
	}

	@Override
	public RazorpayRefund refund(String paymentId, long amountMinor, String receipt) {
		return request(() -> restClient.post().uri("/payments/{paymentId}/refund", paymentId)
				.headers(headers -> headers.setBasicAuth(keyId, keySecret))
				.body(Map.of("amount", amountMinor, "notes", Map.of("refund_reference", receipt)))
				.retrieve().body(RazorpayRefund.class));
	}

	@Override
	public boolean verifyClientSignature(String orderId, String paymentId, String signature) {
		return verify(keySecret, orderId + "|" + paymentId, signature);
	}

	@Override
	public boolean verifyWebhookSignature(String payload, String signature) {
		return verify(webhookSecret, payload, signature);
	}

	private boolean verify(String secret, String payload, String suppliedSignature) {
		if (secret.isBlank() || suppliedSignature == null || suppliedSignature.isBlank()) {
			return false;
		}
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
			byte[] expected = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
			byte[] supplied = HexFormat.of().parseHex(suppliedSignature);
			return MessageDigest.isEqual(expected, supplied);
		} catch (java.security.GeneralSecurityException | IllegalArgumentException exception) {
			return false;
		}
	}

	private <T> T request(java.util.function.Supplier<T> operation) {
		try {
			T response = operation.get();
			if (response == null) {
				throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
						"The payment provider returned an empty response.");
			}
			return response;
		} catch (ApiException exception) {
			throw exception;
		} catch (org.springframework.web.client.RestClientException exception) {
			throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
					"The payment provider request failed.");
		}
	}
}
