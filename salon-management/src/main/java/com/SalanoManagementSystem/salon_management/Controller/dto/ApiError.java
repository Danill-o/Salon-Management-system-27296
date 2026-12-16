package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.util.Map;

public record ApiError(String message, Map<String, String> details) {
}
