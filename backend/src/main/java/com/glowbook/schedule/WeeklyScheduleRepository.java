package com.glowbook.schedule;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface WeeklyScheduleRepository extends MongoRepository<WeeklySchedule, String> {
}
