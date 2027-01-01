package com.glowbook.review;

import java.time.Instant;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.booking.Booking;
import com.glowbook.booking.BookingRepository;
import com.glowbook.booking.BookingStatus;
import com.glowbook.common.exception.ApiException;
import com.glowbook.salon.SalonManagementService;

@Service
public class ReviewService {
	private final ReviewRepository reviewRepository;
	private final BookingRepository bookingRepository;
	private final SalonManagementService salonService;

	public ReviewService(
			ReviewRepository reviewRepository,
			BookingRepository bookingRepository,
			SalonManagementService salonService) {
		this.reviewRepository = reviewRepository;
		this.bookingRepository = bookingRepository;
		this.salonService = salonService;
	}

	public Page<ReviewResponse> listVisible(String salonId, Pageable pageable) {
		salonService.requireActive(salonId);
		return reviewRepository.findBySalonIdAndVisibleTrue(salonId, pageable)
				.map(ReviewResponse::from);
	}

	public ReviewResponse create(String bookingId, String customerId, CreateReviewRequest request) {
		Booking booking = bookingRepository.findByBookingId(bookingId)
				.orElseThrow(this::bookingNotFound);
		if (!booking.getCustomerId().equals(customerId)
				|| booking.getStatus() != BookingStatus.COMPLETED) {
			throw new ApiException(HttpStatus.FORBIDDEN, "REVIEW_NOT_ALLOWED",
					"Only the customer of a completed appointment can review it.");
		}
		Review review = new Review();
		review.setBookingId(bookingId);
		review.setCustomerId(customerId);
		review.setSalonId(booking.getSalonId());
		review.setBeauticianProfileId(booking.getProfileId());
		review.setRating(request.rating());
		review.setComment(request.comment() == null || request.comment().isBlank()
				? null : request.comment().trim());
		review.setVisible(true);
		review.setCreatedAt(Instant.now());
		review.setUpdatedAt(Instant.now());
		try {
			return ReviewResponse.from(reviewRepository.save(review));
		} catch (DuplicateKeyException exception) {
			throw new ApiException(HttpStatus.CONFLICT, "REVIEW_ALREADY_EXISTS",
					"A review has already been submitted for this appointment.");
		}
	}

	public ReviewResponse moderate(
			String bookingId,
			String actorId,
			boolean platformAdmin,
			ReviewModerationRequest request) {
		Review review = reviewRepository.findById(bookingId)
				.orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REVIEW_NOT_FOUND",
						"The review was not found."));
		salonService.requireManagementAccess(review.getSalonId(), actorId, platformAdmin);
		review.setVisible(request.visible());
		review.setUpdatedAt(Instant.now());
		return ReviewResponse.from(reviewRepository.save(review));
	}

	private ApiException bookingNotFound() {
		return new ApiException(HttpStatus.NOT_FOUND, "BOOKING_NOT_FOUND",
				"The booking was not found.");
	}
}
