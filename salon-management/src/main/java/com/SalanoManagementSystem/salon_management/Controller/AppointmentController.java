package com.SalanoManagementSystem.salon_management.Controller;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentStatusRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.AuthResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.AvailabilityResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.RescheduleRequest;
import com.SalanoManagementSystem.salon_management.Service.AppointmentService;
import com.SalanoManagementSystem.salon_management.Service.AuthenticationService;

@RestController
@RequestMapping("/api/v1/appointments")
public class AppointmentController {
	private final AppointmentService appointmentService;
	private final AuthenticationService authenticationService;

	public AppointmentController(AppointmentService appointmentService, AuthenticationService authenticationService) {
		this.appointmentService = appointmentService;
		this.authenticationService = authenticationService;
	}

	@GetMapping
	public List<AppointmentResponse> getAppointments() {
		return appointmentService.getAppointments();
	}

	@GetMapping("/availability")
	public AvailabilityResponse getAvailability(
			@RequestParam UUID serviceId,
			@RequestParam UUID stylistId,
			@RequestParam LocalDate date) {
		return new AvailabilityResponse(appointmentService.getAvailableTimes(serviceId, stylistId, date));
	}

	@GetMapping("/{id}")
	public AppointmentResponse getAppointment(@PathVariable UUID id) {
		return appointmentService.getAppointment(id);
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AppointmentResponse createAppointment(@Valid @RequestBody AppointmentRequest request, Authentication authentication) {
		if (authentication.getAuthorities().stream().anyMatch(authority -> authority.getAuthority().equals("ROLE_CUSTOMER"))) {
			AuthResponse customer = authenticationService.currentUser(authentication.getName());
			request = new AppointmentRequest(
					customer.name(), customer.phone(), request.serviceId(), request.stylistId(),
					request.date(), request.time(), request.branch(), request.paymentMethod(), request.notes());
		}
		return appointmentService.createAppointment(request);
	}

	@PatchMapping("/{id}/status")
	public AppointmentResponse updateStatus(
			@PathVariable UUID id,
			@Valid @RequestBody AppointmentStatusRequest request) {
		return appointmentService.updateStatus(id, request.status());
	}

	@PutMapping("/{id}/reschedule")
	public AppointmentResponse reschedule(
			@PathVariable UUID id,
			@Valid @RequestBody RescheduleRequest request) {
		return appointmentService.reschedule(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void deleteAppointment(@PathVariable UUID id) {
		appointmentService.deleteAppointment(id);
	}
}
