package com.glowbook.servicecatalog;

import java.util.Collection;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface ServiceCatalogRepository extends MongoRepository<SalonServiceItem, String> {
	Page<SalonServiceItem> findBySalonIdAndActiveTrue(String salonId, Pageable pageable);

	List<SalonServiceItem> findByIdIn(Collection<String> ids);

	List<SalonServiceItem> findBySalonId(String salonId);

	List<SalonServiceItem> findAllBySalonIdAndActiveTrue(String salonId);
}
