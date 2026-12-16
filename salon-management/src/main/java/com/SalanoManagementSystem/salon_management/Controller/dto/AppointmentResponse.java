package com.SalanoManagementSystem.salon_management.Controller.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import com.SalanoManagementSystem.salon_management.Model.Appointment;

public record AppointmentResponse(
		UUID id,
		UUID customerId,
		String customer,
		String phone,
		UUID serviceId,
		String serviceName,
		BigDecimal servicePrice,
		Integer serviceDuration,
		UUID stylistId,
		String stylist,
		LocalDate date,
		LocalTime time,
		String branch,
		String paymentMethod,
		String notes,
		String status,
		Instant createdAt,
		Instant updatedAt) {

	public static AppointmentResponse from(Appointment appointment) {
		return new AppointmentResponse(
				appointment.getId(),
				appointment.getCustomer() == null ? null : appointment.getCustomer().getId(),
				appointment.getCustomerName(),
				appointment.getCustomerPhone(),
				appointment.getService().getId(),
				appointment.getService().getName(),
				appointment.getServicePrice(),
				appointment.getServiceDuration(),
				appointment.getStylist() == null ? null : appointment.getStylist().getId(),
				appointment.getStylistName(),
				appointment.getDate(),
				appointment.getTime(),
				appointment.getBranch(),
				appointment.getPaymentMethod(),
				appointment.getNotes(),
				appointment.getStatus(),
				appointment.getCreatedAt(),
				appointment.getUpdatedAt());
	}
}
