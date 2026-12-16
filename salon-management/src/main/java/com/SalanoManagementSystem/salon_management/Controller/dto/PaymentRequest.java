package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.UUID;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PaymentRequest(
		@NotNull UUID appointmentId,
		@NotBlank @Pattern(regexp = "MTN Mobile Money|Airtel Money") String method,
		@NotBlank @Size(max = 24) String phone) {
}
