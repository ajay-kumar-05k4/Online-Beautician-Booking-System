package com.glowbook.salon;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface SalonRepository extends MongoRepository<Salon, String> {
	Page<Salon> findByStatus(SalonStatus status, Pageable pageable);

	Page<Salon> findByStatusAndNameContainingIgnoreCase(
			SalonStatus status,
			String name,
			Pageable pageable);

	List<Salon> findByOwnerUserId(String ownerUserId);
}
