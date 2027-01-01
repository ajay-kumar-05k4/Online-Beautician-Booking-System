package com.glowbook.common.response;

import java.time.Instant;

public record ApiHealthResponse(String status, Instant timestamp) {
}
