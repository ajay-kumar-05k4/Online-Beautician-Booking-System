package com.glowbook.payment;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

@RestController
@Validated
@RequestMapping("/api/v1")
public class PaymentController {
	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@PostMapping("/bookings/{bookingId}/payments/order")
	@PreAuthorize("hasRole('CUSTOMER')")
	@ResponseStatus(HttpStatus.CREATED)
	public PaymentOrderResponse createOrder(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt) {
		return paymentService.createOrder(bookingId, jwt.getSubject());
	}

	@PostMapping("/bookings/{bookingId}/payments/verify")
	@PreAuthorize("hasRole('CUSTOMER')")
	public PaymentOrderResponse verifyPayment(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@Valid @RequestBody VerifyPaymentRequest request) {
		return paymentService.verifyPayment(bookingId, jwt.getSubject(), request);
	}

	@PostMapping("/payments/razorpay/webhook")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void webhook(
			@RequestBody String payload,
			@RequestHeader("X-Razorpay-Signature") @NotBlank @Size(max = 256) String signature) {
		paymentService.handleWebhook(payload, signature);
	}

	@PostMapping("/bookings/{bookingId}/refunds")
	@PreAuthorize("hasAnyRole('SALON_ADMIN', 'PLATFORM_ADMIN')")
	public RefundResponse refund(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt,
			@RequestHeader("Idempotency-Key") @NotBlank @Size(max = 128) String idempotencyKey,
			@Valid @RequestBody CreateRefundRequest request) {
		return paymentService.refund(
				bookingId, jwt.getSubject(), isPlatformAdmin(jwt), idempotencyKey, request);
	}

	@GetMapping("/bookings/{bookingId}/refunds")
	@PreAuthorize("hasAnyRole('CUSTOMER', 'SALON_ADMIN', 'PLATFORM_ADMIN')")
	public List<RefundResponse> listRefunds(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt) {
		return paymentService.listRefunds(
				bookingId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	@GetMapping("/bookings/{bookingId}/invoice")
	public InvoiceResponse invoice(
			@PathVariable String bookingId,
			@AuthenticationPrincipal Jwt jwt) {
		return paymentService.invoice(
				bookingId, jwt.getSubject(), isPlatformAdmin(jwt));
	}

	private boolean isPlatformAdmin(Jwt jwt) {
		List<String> roles = jwt.getClaimAsStringList("roles");
		return roles != null && roles.contains("PLATFORM_ADMIN");
	}
}
