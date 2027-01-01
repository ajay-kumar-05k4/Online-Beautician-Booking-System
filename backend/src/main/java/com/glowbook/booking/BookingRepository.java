package com.glowbook.booking;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BookingRepository extends MongoRepository<Booking, String> {
	Optional<Booking> findByBookingId(String bookingId);

	Page<Booking> findByCustomerIdOrderByStartAtDesc(String customerId, Pageable pageable);

	Page<Booking> findBySalonIdOrderByStartAtDesc(String salonId, Pageable pageable);

	Page<Booking> findByProfileIdIn(Collection<String> profileIds, Pageable pageable);

	List<Booking> findByProfileIdAndStatusAndStartAtLessThanAndEndAtGreaterThan(
			String profileId,
			BookingStatus status,
			Instant dayEnd,
			Instant dayStart);

	long countBySalonIdAndStartAtGreaterThanEqualAndStartAtLessThan(
			String salonId, Instant startAt, Instant endAt);

	long countBySalonIdAndStatusAndStartAtGreaterThanEqualAndStartAtLessThan(
			String salonId, BookingStatus status, Instant startAt, Instant endAt);
}
