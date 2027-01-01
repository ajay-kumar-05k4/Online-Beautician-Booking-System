package com.glowbook.review;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.SalonManagementService;

class ReviewServiceTests {
	@Test
	void onlyCustomerOfCompletedBookingCanReview() {
		ReviewRepository reviewRepository = mock(ReviewRepository.class);
		BookingRepository bookingRepository = mock(BookingRepository.class);
		Booking booking = new Booking();
		booking.setBookingId("booking-1");
		booking.setCustomerId("customer-1");
		booking.setSalonId("salon-1");
		booking.setProfileId("profile-1");
		booking.setStatus(BookingStatus.COMPLETED);
		when(bookingRepository.findByBookingId("booking-1")).thenReturn(Optional.of(booking));
		when(reviewRepository.save(any(Review.class))).thenAnswer(invocation -> invocation.getArgument(0));
		ReviewService service = new ReviewService(
				reviewRepository, bookingRepository, mock(SalonManagementService.class));

		ReviewResponse response = service.create(
				"booking-1", "customer-1", new CreateReviewRequest(5, "  Great service  "));

		assertEquals(5, response.rating());
		assertEquals("Great service", response.comment());
		verify(reviewRepository).save(any(Review.class));
	}

	@Test
	void rejectsReviewsForIncompleteOrOtherCustomersBookings() {
		BookingRepository bookingRepository = mock(BookingRepository.class);
		Booking booking = new Booking();
		booking.setBookingId("booking-1");
		booking.setCustomerId("customer-1");
		booking.setStatus(BookingStatus.CONFIRMED);
		when(bookingRepository.findByBookingId("booking-1")).thenReturn(Optional.of(booking));
		ReviewService service = new ReviewService(
				mock(ReviewRepository.class), bookingRepository, mock(SalonManagementService.class));

		ApiException exception = assertThrows(ApiException.class,
				() -> service.create("booking-1", "someone-else", new CreateReviewRequest(5, null)));

		assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
		assertEquals("REVIEW_NOT_ALLOWED", exception.getCode());
	}
}
