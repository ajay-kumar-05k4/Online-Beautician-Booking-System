package com.glowbook.payment;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Currency;
import java.util.HexFormat;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.Salon;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonRepository;
import com.glowbook.servicecatalog.ServiceCatalogRepository;

@Service
public class PaymentService {
	private final PaymentRepository paymentRepository;
	private final RefundRepository refundRepository;
	private final BookingRepository bookingRepository;
	private final SalonManagementService salonService;
	private final SalonRepository salonRepository;
	private final ServiceCatalogRepository serviceRepository;
	private final RazorpayOrderGateway gateway;
	private final MongoTemplate mongoTemplate;
	private final ObjectMapper objectMapper;
	private final String razorpayKeyId;

	public PaymentService(
			PaymentRepository paymentRepository,
			RefundRepository refundRepository,
			BookingRepository bookingRepository,
			SalonManagementService salonService,
			SalonRepository salonRepository,
			ServiceCatalogRepository serviceRepository,
			RazorpayOrderGateway gateway,
			MongoTemplate mongoTemplate,
			ObjectMapper objectMapper,
			@Value("${glowbook.payment.razorpay.key-id:}") String razorpayKeyId) {
		this.paymentRepository = paymentRepository;
		this.refundRepository = refundRepository;
		this.bookingRepository = bookingRepository;
		this.salonService = salonService;
		this.salonRepository = salonRepository;
		this.serviceRepository = serviceRepository;
		this.gateway = gateway;
		this.mongoTemplate = mongoTemplate;
		this.objectMapper = objectMapper;
		this.razorpayKeyId = razorpayKeyId;
	}

	public PaymentOrderResponse createOrder(String bookingId, String customerId) {
		Booking booking = requireBooking(bookingId);
		if (!booking.getCustomerId().equals(customerId)) {
			throw forbidden();
		}
		if (booking.getStatus() != BookingStatus.CONFIRMED || !booking.getStartAt().isAfter(Instant.now())) {
			throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_NOT_ALLOWED",
					"Only future confirmed bookings can be paid.");
		}
		requireProviderConfigured();

		Payment existing = paymentRepository.findById(bookingId).orElse(null);
		if (existing != null && existing.getProviderOrderId() != null) {
			return toOrderResponse(existing);
		}
		Payment payment = claimPaymentOrder(booking);
		if (payment.getProviderOrderId() != null) {
			return toOrderResponse(payment);
		}

		try {
			RazorpayOrderGateway.RazorpayOrder order = gateway.createOrder(
					payment.getAmountMinor(), payment.getCurrency(), bookingId);
			if (!StringUtils.hasText(order.id())) {
				throw new ApiException(HttpStatus.BAD_GATEWAY, "PAYMENT_PROVIDER_ERROR",
						"The payment provider returned an invalid order.");
			}
			payment.setProviderOrderId(order.id());
			payment.setStatus(PaymentStatus.PENDING);
			payment.setUpdatedAt(Instant.now());
			return toOrderResponse(paymentRepository.save(payment));
		} catch (RuntimeException exception) {
			payment.setStatus(PaymentStatus.FAILED);
			payment.setUpdatedAt(Instant.now());
			paymentRepository.save(payment);
			throw exception;
		}
	}

	public PaymentOrderResponse verifyPayment(
			String bookingId,
			String customerId,
			VerifyPaymentRequest request) {
		Booking booking = requireBooking(bookingId);
		if (!booking.getCustomerId().equals(customerId)) {
			throw forbidden();
		}
		Payment payment = paymentRepository.findById(bookingId).orElseThrow(this::paymentNotFound);
		if (!payment.getProviderOrderId().equals(request.providerOrderId())
				|| !gateway.verifyClientSignature(
						request.providerOrderId(), request.providerPaymentId(), request.signature())) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_SIGNATURE",
					"The payment signature could not be verified.");
		}
		applyProviderPayment(payment, gateway.fetchPayment(request.providerPaymentId()));
		return toOrderResponse(paymentRepository.save(payment));
	}

	public void handleWebhook(String payload, String signature) {
		if (!gateway.isWebhookConfigured()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_PROVIDER_UNAVAILABLE",
					"Payment webhook verification is not configured.");
		}

		if (!gateway.verifyWebhookSignature(payload, signature)) {
			throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_WEBHOOK_SIGNATURE",
					"The payment webhook signature is invalid.");
		}
		try {
			JsonNode root = objectMapper.readTree(payload);
			String event = root.path("event").asString();
			if (!"payment.captured".equals(event) && !"payment.failed".equals(event)) {
				return;
			}
			JsonNode entity = root.path("payload").path("payment").path("entity");
			String orderId = entity.path("order_id").asString();
			if (!StringUtils.hasText(orderId)) {
				throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_WEBHOOK",
						"The payment webhook payload is missing its order identifier.");
			}
			Payment payment = paymentRepository.findByProviderOrderId(orderId)
					.orElseThrow(this::paymentNotFound);
			if ("payment.captured".equals(event)) {
				applyProviderPayment(payment, new RazorpayOrderGateway.RazorpayPayment(
						entity.path("id").asString(), orderId, entity.path("amount").asLong(),
						entity.path("currency").asString(), entity.path("status").asString()));
			} else if ("payment.failed".equals(event) && payment.getStatus() == PaymentStatus.PENDING) {
				payment.setStatus(PaymentStatus.FAILED);
				payment.setUpdatedAt(Instant.now());
			} else {
				return;
			}
			paymentRepository.save(payment);
		} catch (JacksonException exception) {
			throw new ApiException(HttpStatus.BAD_REQUEST, "INVALID_PAYMENT_WEBHOOK",
					"The payment webhook payload is invalid.");
		}
	}

	public RefundResponse refund(
			String bookingId,
			String actorId,
			boolean platformAdmin,
			String idempotencyKey,
			CreateRefundRequest request) {
		Booking booking = requireBooking(bookingId);
		salonService.requireManagementAccess(booking.getSalonId(), actorId, platformAdmin);
		Payment payment = paymentRepository.findById(bookingId).orElseThrow(this::paymentNotFound);
		if (payment.getStatus() != PaymentStatus.CAPTURED
				&& payment.getStatus() != PaymentStatus.PARTIALLY_REFUNDED) {
			throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_NOT_REFUNDABLE",
					"Only captured payments can be refunded.");
		}
		long amountMinor = toMinorUnits(request.amount(), payment.getCurrency());
		String refundId = sha256(bookingId + ":" + idempotencyKey);
		Refund existing = refundRepository.findById(refundId).orElse(null);
		if (existing != null) {
			if (existing.getAmountMinor() != amountMinor
					|| !existing.getReason().equals(request.reason().trim())) {
				throw new ApiException(HttpStatus.CONFLICT, "IDEMPOTENCY_KEY_REUSED",
						"The idempotency key was already used for a different refund.");
			}
			if (existing.getStatus() == RefundStatus.PROCESSING
					|| existing.getStatus() == RefundStatus.RECONCILIATION_REQUIRED) {
				throw new ApiException(HttpStatus.CONFLICT, "REFUND_REQUIRES_RECONCILIATION",
						"This refund will not be resubmitted until its provider result is reconciled.");
			}
			return RefundResponse.from(existing);
		}
		requireProviderConfigured();

		Instant now = Instant.now();
		Refund refund = new Refund();
		refund.setId(refundId);
		refund.setBookingId(bookingId);
		refund.setReason(request.reason().trim());
		refund.setAmountMinor(amountMinor);
		refund.setCurrency(payment.getCurrency());
		refund.setStatus(RefundStatus.PROCESSING);
		refund.setCreatedAt(now);
		refund.setUpdatedAt(now);
		try {
			refundRepository.save(refund);
		} catch (DuplicateKeyException exception) {
			Refund concurrent = refundRepository.findById(refundId).orElseThrow(() ->
					new ApiException(HttpStatus.CONFLICT, "REFUND_IN_PROGRESS",
							"A refund with this idempotency key is already being processed."));
			return RefundResponse.from(concurrent);
		}

		var reservation = mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(bookingId)
						.and("status").in(PaymentStatus.CAPTURED, PaymentStatus.PARTIALLY_REFUNDED)
						.and("refundedAmountMinor").lte(payment.getAmountMinor() - amountMinor)),
				new Update().inc("refundedAmountMinor", amountMinor)
						.set("status", PaymentStatus.PARTIALLY_REFUNDED)
						.set("updatedAt", Instant.now()),
				Payment.class);
		if (reservation.getMatchedCount() == 0) {
			refund.setStatus(RefundStatus.FAILED);
			refund.setUpdatedAt(Instant.now());
			refundRepository.save(refund);
			throw new ApiException(HttpStatus.CONFLICT, "REFUND_AMOUNT_EXCEEDS_BALANCE",
					"The refund amount exceeds the remaining refundable balance.");
		}
		try {
			RazorpayOrderGateway.RazorpayRefund providerRefund = gateway.refund(
					payment.getProviderPaymentId(), amountMinor, refundId);
			if (!StringUtils.hasText(providerRefund.id()) || "failed".equals(providerRefund.status())) {
				refund.setStatus(RefundStatus.FAILED);
				refund.setUpdatedAt(Instant.now());
				refundRepository.save(refund);
				releaseRefundReservation(bookingId, amountMinor);
				throw new ApiException(HttpStatus.BAD_GATEWAY, "REFUND_FAILED",
						"The payment provider did not accept the refund.");
			}
			refund.setProviderRefundId(providerRefund.id());
			refund.setStatus(RefundStatus.SUBMITTED);
			refund.setUpdatedAt(Instant.now());
			refundRepository.save(refund);
			updatePaymentRefundStatus(bookingId);
			return RefundResponse.from(refund);
		} catch (RuntimeException exception) {
			if (refund.getStatus() != RefundStatus.FAILED) {
				refund.setStatus(RefundStatus.RECONCILIATION_REQUIRED);
				refund.setUpdatedAt(Instant.now());
				refundRepository.save(refund);
			}
			throw exception;
		}
	}

	public java.util.List<RefundResponse> listRefunds(
			String bookingId, String actorId, boolean platformAdmin) {
		Booking booking = requireBooking(bookingId);
		if (!platformAdmin && !booking.getCustomerId().equals(actorId)) {
			salonService.requireManagementAccess(booking.getSalonId(), actorId, false);
		}
		return refundRepository.findByBookingIdOrderByCreatedAtDesc(bookingId).stream()
				.map(RefundResponse::from)
				.toList();
	}

	public InvoiceResponse invoice(String bookingId, String actorId, boolean platformAdmin) {
		Booking booking = requireBooking(bookingId);
		if (!platformAdmin && !booking.getCustomerId().equals(actorId)) {
			salonService.requireManagementAccess(booking.getSalonId(), actorId, false);
		}
		Salon salon;
		if (booking.getCustomerId().equals(actorId) || platformAdmin) {
			salon = salonRepository.findById(booking.getSalonId()).orElseThrow(() ->
					new ApiException(HttpStatus.NOT_FOUND, "SALON_NOT_FOUND", "The salon was not found."));
		} else {
			salon = salonService.requireManagementAccess(booking.getSalonId(), actorId, false);
		}
		var service = serviceRepository.findById(booking.getServiceId()).orElseThrow(() ->
				new ApiException(HttpStatus.NOT_FOUND, "SERVICE_NOT_FOUND", "The service was not found."));
		Payment payment = paymentRepository.findById(bookingId).orElse(null);
		return new InvoiceResponse(
				booking.getBookingId(), salon.getName(), service.getName(),
				booking.getStartAt(), booking.getEndAt(), booking.getPrice(),
				booking.getCurrency(), booking.getStatus(),
				payment == null ? null : payment.getStatus(),
				payment == null ? 0 : payment.getRefundedAmountMinor());
	}

	private void applyProviderPayment(Payment payment, RazorpayOrderGateway.RazorpayPayment providerPayment) {
		if (!payment.getProviderOrderId().equals(providerPayment.orderId())
				|| payment.getAmountMinor() != providerPayment.amount()
				|| !payment.getCurrency().equalsIgnoreCase(providerPayment.currency())) {
			throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_DETAILS_MISMATCH",
					"The provider payment does not match the booking amount.");
		}
		if (!"captured".equals(providerPayment.status())) {
			throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_NOT_CAPTURED",
					"The payment has not been captured.");
		}
		payment.setProviderPaymentId(providerPayment.id());
		payment.setStatus(PaymentStatus.CAPTURED);
		payment.setUpdatedAt(Instant.now());
	}

	private long toMinorUnits(BigDecimal amount, String currencyCode) {
		int fractionDigits = Currency.getInstance(currencyCode).getDefaultFractionDigits();
		return amount.movePointRight(fractionDigits).setScale(0, RoundingMode.UNNECESSARY).longValueExact();
	}

	private Payment claimPaymentOrder(Booking booking) {
		Instant now = Instant.now();
		Instant staleBefore = now.minusSeconds(120);
		long amountMinor = toMinorUnits(booking.getPrice(), booking.getCurrency());
		Query claimable = Query.query(new Criteria().andOperator(
				Criteria.where("_id").is(booking.getBookingId()),
				new Criteria().orOperator(
						Criteria.where("status").is(PaymentStatus.FAILED),
						Criteria.where("status").is(PaymentStatus.CREATING)
								.and("updatedAt").lt(staleBefore))));
		Update claim = new Update()
				.setOnInsert("bookingId", booking.getBookingId())
				.setOnInsert("amountMinor", amountMinor)
				.setOnInsert("refundedAmountMinor", 0L)
				.setOnInsert("currency", booking.getCurrency())
				.setOnInsert("createdAt", now)
				.set("status", PaymentStatus.CREATING)
				.set("updatedAt", now);
		try {
			Payment claimed = mongoTemplate.findAndModify(claimable, claim,
					FindAndModifyOptions.options().upsert(true).returnNew(true), Payment.class);
			if (claimed != null) {
				return claimed;
			}
		} catch (DuplicateKeyException concurrentClaim) {
			Payment current = paymentRepository.findById(booking.getBookingId()).orElse(null);
			if (current != null && current.getProviderOrderId() != null) {
				return current;
			}
			if (current != null && current.getStatus() == PaymentStatus.CREATING
					&& current.getUpdatedAt().isAfter(Instant.now().minusSeconds(120))) {
				throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_ORDER_IN_PROGRESS",
						"A payment order is already being created for this booking.");
			}
		}
		throw new ApiException(HttpStatus.CONFLICT, "PAYMENT_ORDER_IN_PROGRESS",
				"A payment order is already being created for this booking.");
	}

	private void releaseRefundReservation(String bookingId, long amountMinor) {
		mongoTemplate.updateFirst(
				Query.query(Criteria.where("_id").is(bookingId)),
				new Update().inc("refundedAmountMinor", -amountMinor)
						.set("updatedAt", Instant.now()),
				Payment.class);
		updatePaymentRefundStatus(bookingId);
	}

	private void updatePaymentRefundStatus(String bookingId) {
		Payment payment = paymentRepository.findById(bookingId).orElseThrow(this::paymentNotFound);
		PaymentStatus status = payment.getRefundedAmountMinor() >= payment.getAmountMinor()
				? PaymentStatus.REFUNDED
				: payment.getRefundedAmountMinor() > 0
						? PaymentStatus.PARTIALLY_REFUNDED : PaymentStatus.CAPTURED;
		payment.setStatus(status);
		payment.setUpdatedAt(Instant.now());
		paymentRepository.save(payment);
	}

	private String sha256(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}

	private PaymentOrderResponse toOrderResponse(Payment payment) {
		return new PaymentOrderResponse(
				payment.getBookingId(), payment.getProviderOrderId(), razorpayKeyId,
				payment.getAmountMinor(), payment.getCurrency(), payment.getStatus());
	}

	private void requireProviderConfigured() {
		if (!gateway.isConfigured()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "PAYMENT_PROVIDER_UNAVAILABLE",
					"Payment processing is not configured.");
		}
	}

	private Booking requireBooking(String bookingId) {
		return bookingRepository.findByBookingId(bookingId).orElseThrow(() ->
				new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND", "The booking was not found."));
	}

	private ApiException forbidden() {
		return new ApiException(HttpStatus.FORBIDDEN, "PAYMENT_ACCESS_DENIED",
				"You are not allowed to manage this booking's payment.");
	}

	private ApiException paymentNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "PAYMENT_NOT_FOUND", "The payment was not found.");
	}
}
