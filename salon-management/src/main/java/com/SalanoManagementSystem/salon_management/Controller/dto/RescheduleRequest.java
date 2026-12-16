package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;

public record RescheduleRequest(
		@NotNull @FutureOrPresent LocalDate date,
		@NotNull LocalTime time,
		@NotNull UUID stylistId) {
}
