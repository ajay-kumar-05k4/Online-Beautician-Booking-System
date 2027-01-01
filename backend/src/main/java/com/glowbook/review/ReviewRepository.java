package com.glowbook.review;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ReviewRepository extends MongoRepository<Review, String> {
	Page<Review> findBySalonIdAndVisibleTrue(String salonId, Pageable pageable);

	List<Review> findBySalonIdAndVisibleTrue(String salonId);
}
