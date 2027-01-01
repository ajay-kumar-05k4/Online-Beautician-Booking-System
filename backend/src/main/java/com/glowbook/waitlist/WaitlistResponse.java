package com.glowbook.waitlist;

import java.time.Instant;
import java.time.LocalDate;

public record WaitlistResponse(
		String id,
		String salonId,
		String serviceId,
		String beauticianProfileId,
		LocalDate date,
		WaitlistStatus status,
		Instant createdAt) {

	static WaitlistResponse from(WaitlistEntry entry) {
		return new WaitlistResponse(entry.getId(), entry.getSalonId(), entry.getServiceId(),
				entry.getProfileId(), entry.getDate(), entry.getStatus(), entry.getCreatedAt());
	}
}
