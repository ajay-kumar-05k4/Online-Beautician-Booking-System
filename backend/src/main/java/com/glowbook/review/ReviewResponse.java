package com.glowbook.review;

import java.time.Instant;

public record ReviewResponse(
		String bookingId,
		String salonId,
		String beauticianProfileId,
		int rating,
		String comment,
		Instant createdAt) {

	public static ReviewResponse from(Review review) {
		return new ReviewResponse(review.getBookingId(), review.getSalonId(),
				review.getBeauticianProfileId(), review.getRating(), review.getComment(),
				review.getCreatedAt());
	}
}
