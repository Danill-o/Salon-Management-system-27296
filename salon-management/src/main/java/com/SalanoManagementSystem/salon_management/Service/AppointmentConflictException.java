package com.SalanoManagementSystem.salon_management.Service;

public class AppointmentConflictException extends IllegalStateException {
	private static final long serialVersionUID = 1L;

	public AppointmentConflictException(String message) {
		super(message);
	}
}
