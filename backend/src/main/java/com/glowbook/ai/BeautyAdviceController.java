package com.glowbook.ai;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/ai")
@PreAuthorize("hasRole('CUSTOMER')")
public class BeautyAdviceController {
	private final BeautyAdviceService adviceService;

	public BeautyAdviceController(BeautyAdviceService adviceService) {
		this.adviceService = adviceService;
	}

	@PostMapping("/beauty-advice")
	@ResponseStatus(HttpStatus.OK)
	public BeautyAdviceResponse answer(@Valid @RequestBody BeautyAdviceRequest request) {
		return adviceService.answer(request);
	}
}
