package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AppointmentRequest(
		@NotBlank @Size(max = 100) String customerName,
		@NotBlank @Size(max = 24) String customerPhone,
		@NotNull UUID serviceId,
		@NotNull UUID stylistId,
		@NotNull @FutureOrPresent LocalDate date,
		@NotNull LocalTime time,
		@Size(max = 100) String branch,
		@Size(max = 50) String paymentMethod,
		@Size(max = 300) String notes) {
}
