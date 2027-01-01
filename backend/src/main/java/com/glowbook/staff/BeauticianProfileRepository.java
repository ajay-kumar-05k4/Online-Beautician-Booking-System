package com.glowbook.staff;

import java.util.Optional;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface BeauticianProfileRepository extends MongoRepository<BeauticianProfile, String> {
	Optional<BeauticianProfile> findBySalonIdAndUserId(String salonId, String userId);

	Page<BeauticianProfile> findBySalonIdAndActiveTrue(String salonId, Pageable pageable);

	List<BeauticianProfile> findAllBySalonIdAndActiveTrue(String salonId);

	List<BeauticianProfile> findByUserId(String userId);

	List<BeauticianProfile> findBySalonId(String salonId);
}
