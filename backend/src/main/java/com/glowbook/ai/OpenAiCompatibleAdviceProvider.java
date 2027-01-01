package com.glowbook.ai;

import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import tools.jackson.databind.JsonNode;

import com.glowbook.common.exception.ApiException;

@Component
public class OpenAiCompatibleAdviceProvider implements BeautyAdviceProvider {
	private final RestClient restClient;
	private final String apiKey;
	private final String model;

	public OpenAiCompatibleAdviceProvider(
			@Value("${glowbook.ai.endpoint:https://api.openai.com/v1}") String endpoint,
			@Value("${glowbook.ai.api-key:}") String apiKey,
			@Value("${glowbook.ai.model:}") String model) {
		this.restClient = RestClient.builder().baseUrl(endpoint).build();
		this.apiKey = apiKey;
		this.model = model;
	}

	@Override
	public boolean isConfigured() {
		return StringUtils.hasText(apiKey) && StringUtils.hasText(model);
	}

	@Override
	public String answer(String question) {
		if (!isConfigured()) {
			throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "AI_PROVIDER_UNAVAILABLE",
					"AI advice is not configured.");
		}
		try {
			JsonNode response = restClient.post().uri("/chat/completions")
					.headers(headers -> headers.setBearerAuth(apiKey))
					.body(Map.of(
							"model", model,
							"temperature", 0.3,
							"max_tokens", 300,
							"messages", List.of(
									Map.of("role", "system", "content",
											"Give concise, general beauty and salon-service information. "
													+ "Do not diagnose or treat medical conditions; advise consulting a qualified professional "
													+ "for medical concerns."),
									Map.of("role", "user", "content", question))))
					.retrieve().body(JsonNode.class);
			String answer = response == null ? "" : response.path("choices").path(0)
					.path("message").path("content").asString("");
			if (!StringUtils.hasText(answer)) {
				throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_PROVIDER_ERROR",
						"The AI provider returned an empty response.");
			}
			return answer.trim();
		} catch (RestClientException exception) {
			throw new ApiException(HttpStatus.BAD_GATEWAY, "AI_PROVIDER_ERROR",
					"The AI provider request failed.");
		}
	}
}
