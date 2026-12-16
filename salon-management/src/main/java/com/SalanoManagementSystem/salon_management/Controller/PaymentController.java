package com.SalanoManagementSystem.salon_management.Controller;

import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.PaymentRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.PaymentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.PaymentModeResponse;
import com.SalanoManagementSystem.salon_management.Service.PaymentService;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {
	private final PaymentService paymentService;

	public PaymentController(PaymentService paymentService) {
		this.paymentService = paymentService;
	}

	@GetMapping
	public List<PaymentResponse> getSuccessfulPayments() {
		return paymentService.getSuccessfulPayments();
	}

	@GetMapping("/mode")
	public PaymentModeResponse getMode() {
		return new PaymentModeResponse(paymentService.isDemoMode());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.ACCEPTED)
	public PaymentResponse initiate(Authentication authentication, @Valid @RequestBody PaymentRequest request) {
		return paymentService.initiate(request, authentication.getName());
	}

	@GetMapping("/{id}")
	public PaymentResponse getStatus(
			@PathVariable UUID id,
			@RequestHeader("X-Payment-Token") String accessToken) {
		return paymentService.getStatus(id, accessToken);
	}
}
