package com.glowbook.ai;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record BeautyAdviceRequest(@NotBlank @Size(max = 1000) String question) {}
