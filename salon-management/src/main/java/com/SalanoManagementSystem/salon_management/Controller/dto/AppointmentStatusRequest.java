package com.SalanoManagementSystem.salon_management.Controller.dto;

import jakarta.validation.constraints.NotBlank;

public record AppointmentStatusRequest(@NotBlank String status) {
}
