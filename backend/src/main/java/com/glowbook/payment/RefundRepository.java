package com.glowbook.payment;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface RefundRepository extends MongoRepository<Refund, String> {
	List<Refund> findByBookingIdOrderByCreatedAtDesc(String bookingId);
}
