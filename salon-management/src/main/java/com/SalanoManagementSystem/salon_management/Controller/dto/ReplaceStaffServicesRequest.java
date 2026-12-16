package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotNull;

public record ReplaceStaffServicesRequest(
		@NotNull(message = "serviceIds list is required.") List<@NotNull(message = "Service ID cannot be null.") UUID> serviceIds) {
}
