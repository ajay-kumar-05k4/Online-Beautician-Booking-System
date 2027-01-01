package com.glowbook.schedule;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface ScheduleOverrideRepository extends MongoRepository<ScheduleOverride, String> {
	Optional<ScheduleOverride> findByProfileIdAndDate(String profileId, LocalDate date);

	List<ScheduleOverride> findByProfileIdAndDateGreaterThanEqualOrderByDateAsc(String profileId, LocalDate from);
}
