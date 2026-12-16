package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.time.Instant;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.UserAccount;

public record AuthResponse(
		UUID id,
		String email,
		String role,
		UUID customerId,
		UUID stylistId,
		String name,
		String phone,
		String accessToken,
		Instant expiresAt) {

	public static AuthResponse from(UserAccount account, String token, Instant expiresAt) {
		var customer = account.getCustomer();
		var stylist = account.getStylist();
		return new AuthResponse(
				account.getId(),
				account.getEmail(),
				account.getRole().name(),
				customer == null ? null : customer.getId(),
				stylist == null ? null : stylist.getId(),
				customer != null ? customer.getName() : stylist != null ? stylist.getName() : account.getEmail(),
				customer != null ? customer.getPhone() : stylist == null ? "" : stylist.getPhone(),
				token,
				expiresAt);
	}
}
