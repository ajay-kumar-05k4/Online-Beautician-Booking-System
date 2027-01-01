package com.glowbook.waitlist;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface WaitlistRepository extends MongoRepository<WaitlistEntry, String> {
	Page<WaitlistEntry> findByCustomerIdOrderByCreatedAtDesc(String customerId, Pageable pageable);

	List<WaitlistEntry> findByServiceIdAndDateAndStatus(
			String serviceId, LocalDate date, WaitlistStatus status);

	Optional<WaitlistEntry> findByCustomerIdAndServiceIdAndDateAndProfileId(
			String customerId, String serviceId, LocalDate date, String profileId);
}
