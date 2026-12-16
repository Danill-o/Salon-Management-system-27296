package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.PaymentRecord;

public record PaymentResponse(
		UUID id,
		UUID appointmentId,
		UUID customerId,
		String customerName,
		String serviceName,
		String appointmentStatus,
		BigDecimal amount,
		String method,
		String reference,
		String status,
		LocalDate paymentDate,
		Instant createdAt,
		String accessToken,
		String message) {

	public static PaymentResponse from(PaymentRecord payment, String accessToken, String message) {
		var appointment = payment.getAppointment();
		return new PaymentResponse(
				payment.getId(),
				appointment.getId(),
				appointment.getCustomer() == null ? null : appointment.getCustomer().getId(),
				appointment.getCustomerName(),
				appointment.getService().getName(),
				appointment.getStatus(),
				payment.getAmount(),
				payment.getProvider() == PaymentRecord.Provider.MTN_MOMO ? "MTN Mobile Money" : "Airtel Money",
				payment.getProviderReference(),
				payment.getStatus().name(),
				payment.getCreatedAt().atZone(java.time.ZoneId.systemDefault()).toLocalDate(),
				payment.getCreatedAt(),
				accessToken,
				message);
	}
}
