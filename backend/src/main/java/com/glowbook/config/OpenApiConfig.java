package com.glowbook.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI glowBookOpenApi() {
		return new OpenAPI().info(new Info()
				.title("GlowBook Backend API")
				.version("v1")
				.description("REST API for salon discovery and appointment booking."));
	}
}
