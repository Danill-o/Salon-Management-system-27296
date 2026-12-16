package com.SalanoManagementSystem.salon_management.Controller.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record StaffAccountRequest(
		@NotBlank @Email @Size(max = 160) String email,
		@NotBlank @Size(min = 10, max = 72) String password) {
}
