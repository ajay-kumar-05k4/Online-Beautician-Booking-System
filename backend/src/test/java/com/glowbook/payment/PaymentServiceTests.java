package com.glowbook.payment;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.data.mongodb.core.FindAndModifyOptions;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.http.HttpStatus;

import tools.jackson.databind.ObjectMapper;

import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.SalonManagementService;
import com.glowbook.salon.SalonRepository;
import com.glowbook.servicecatalog.ServiceCatalogRepository;

class PaymentServiceTests {
	@Test
	void paymentOrderConvertsToCurrencyMinorUnits() {
		PaymentRepository paymentRepository = mock(PaymentRepository.class);
		BookingRepository bookingRepository = mock(BookingRepository.class);
		RazorpayOrderGateway gateway = mock(RazorpayOrderGateway.class);
		Booking booking = booking("booking-1");
		when(bookingRepository.findByBookingId("booking-1")).thenReturn(Optional.of(booking));
		when(gateway.isConfigured()).thenReturn(true);
		when(gateway.createOrder(2350, "INR", "booking-1"))
				.thenReturn(new RazorpayOrderGateway.RazorpayOrder("order-1"));

		MongoTemplate mongoTemplate = mock(MongoTemplate.class);
		Payment claimed = new Payment();
		claimed.setBookingId("booking-1");
		claimed.setAmountMinor(2350);
		claimed.setCurrency("INR");
		claimed.setStatus(PaymentStatus.CREATING);
		claimed.setCreatedAt(Instant.now());
		claimed.setUpdatedAt(Instant.now());
		when(mongoTemplate.findAndModify(
				any(Query.class), any(Update.class), any(FindAndModifyOptions.class), eq(Payment.class)))
				.thenReturn(claimed);
		when(paymentRepository.findById("booking-1")).thenReturn(Optional.empty());
		when(paymentRepository.save(any(Payment.class))).thenAnswer(invocation -> invocation.getArgument(0));

		PaymentService service = service(paymentRepository, bookingRepository, gateway, mongoTemplate);

		PaymentOrderResponse response = service.createOrder("booking-1", "customer-1");

		assertEquals(2350, response.amountMinor());
		assertEquals("order-1", response.providerOrderId());
		assertEquals(PaymentStatus.PENDING, response.status());
		verify(gateway).createOrder(2350, "INR", "booking-1");
	}

	@Test
	void checkoutRemainsUnavailableWithoutGatewayCredentials() {
		PaymentRepository paymentRepository = mock(PaymentRepository.class);
		BookingRepository bookingRepository = mock(BookingRepository.class);
		RazorpayOrderGateway gateway = mock(RazorpayOrderGateway.class);
		when(bookingRepository.findByBookingId("booking-1")).thenReturn(Optional.of(booking("booking-1")));
		when(gateway.isConfigured()).thenReturn(false);
		PaymentService service = service(
				paymentRepository, bookingRepository, gateway, mock(MongoTemplate.class));

		ApiException exception = assertThrows(ApiException.class,
				() -> service.createOrder("booking-1", "customer-1"));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
		assertEquals("PAYMENT_PROVIDER_UNAVAILABLE", exception.getCode());
		verify(gateway, never()).createOrder(anyLong(), anyString(), anyString());
	}

	private PaymentService service(
			PaymentRepository paymentRepository,
			BookingRepository bookingRepository,
			RazorpayOrderGateway gateway,
			MongoTemplate mongoTemplate) {
		return new PaymentService(
				paymentRepository, mock(RefundRepository.class), bookingRepository,
				mock(SalonManagementService.class), mock(SalonRepository.class),
				mock(ServiceCatalogRepository.class), gateway, mongoTemplate,
				new ObjectMapper(), "public-key");
	}

	private Booking booking(String bookingId) {
		Booking booking = new Booking();
		booking.setBookingId(bookingId);
		booking.setCustomerId("customer-1");
		booking.setSalonId("salon-1");
		booking.setStartAt(Instant.now().plusSeconds(3600));
		booking.setPrice(new BigDecimal("23.50"));
		booking.setCurrency("INR");
		booking.setStatus(BookingStatus.CONFIRMED);
		return booking;
	}
}
