package com.glowbook.booking;

import jakarta.validation.constraints.NotNull;

public record UpdateAppointmentStatusRequest(@NotNull BookingStatus status) {
}
