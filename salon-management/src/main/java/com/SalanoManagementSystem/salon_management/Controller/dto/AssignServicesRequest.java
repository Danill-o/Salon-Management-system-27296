package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

public record AssignServicesRequest(
		@NotEmpty(message = "Select at least one service.") List<@NotNull(message = "Service ID cannot be null.") UUID> serviceIds) {
}
