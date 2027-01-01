package com.glowbook.servicecatalog;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PatchServiceRequest(
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(min = 2, max = 120) String name,
		@Size(max = 2000) String description,
		@Pattern(regexp = ".*\\S.*", message = "must not be blank")
		@Size(max = 80) String category,
		@Min(1) @Max(1440) Integer durationMinutes,
		@Min(0) @Max(240) Integer bufferMinutes,
		@DecimalMin("0.0") @Digits(integer = 10, fraction = 4) BigDecimal price,
		@Pattern(regexp = "[A-Z]{3}") String currency,
		Boolean active) {
}
