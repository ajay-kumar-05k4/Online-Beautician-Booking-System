package com.glowbook.ai;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.glowbook.common.exception.ApiException;

@Service
public class BeautyAdviceService {
	private final BeautyAdviceProvider provider;

	public BeautyAdviceService(BeautyAdviceProvider provider) {
		this.provider = provider;
	}

	public BeautyAdviceResponse answer(BeautyAdviceRequest request) {
		if (!provider.isConfigured()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_PROVIDER_UNAVAILABLE",
					"AI advice is not configured.");
		}
		return new BeautyAdviceResponse(provider.answer(request.question().trim()));
	}
}
