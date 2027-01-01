package com.glowbook.ai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.glowbook.common.exception.ApiException;

class BeautyAdviceServiceTests {
	@Test
	void unavailableAiProviderReturnsExplicitServiceUnavailable() {
		BeautyAdviceProvider provider = mock(BeautyAdviceProvider.class);
		when(provider.isConfigured()).thenReturn(false);
		BeautyAdviceService service = new BeautyAdviceService(provider);

		ApiException exception = assertThrows(ApiException.class,
				() -> service.answer(new BeautyAdviceRequest("Suggest a general salon service.")));

		assertEquals(HttpStatus.SERVICE_UNAVAILABLE, exception.getStatus());
		assertEquals("AI_PROVIDER_UNAVAILABLE", exception.getCode());
		verify(provider, never()).answer(org.mockito.ArgumentMatchers.anyString());
	}
}
