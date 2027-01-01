package com.glowbook.common.web;

import java.time.Instant;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.glowbook.common.response.ApiHealthResponse;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

	@GetMapping
	public ApiHealthResponse health() {
		return new ApiHealthResponse("UP", Instant.now());
	}
}
