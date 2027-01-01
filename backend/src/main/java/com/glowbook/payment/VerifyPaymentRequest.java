package com.glowbook.payment;

import jakarta.validation.constraints.NotBlank;

public record VerifyPaymentRequest(
		@NotBlank String providerOrderId,
		@NotBlank String providerPaymentId,
		@NotBlank String signature) {}
