package com.SalanoManagementSystem.salon_management.Controller;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.SalanoManagementSystem.salon_management.Controller.dto.AuthResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.LoginRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.RegisterRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.CustomerRequest;
import com.SalanoManagementSystem.salon_management.Service.AuthenticationService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthenticationController {
	private final AuthenticationService authenticationService;

	public AuthenticationController(AuthenticationService authenticationService) {
		this.authenticationService = authenticationService;
	}

	@PostMapping("/register")
	@ResponseStatus(HttpStatus.CREATED)
	public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
		return authenticationService.registerCustomer(request);
	}

	@PostMapping("/login")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return authenticationService.login(request);
	}

	@GetMapping("/me")
	public AuthResponse currentUser(Authentication authentication) {
		return authenticationService.currentUser(authentication.getName());
	}

	@PutMapping("/me")
	public AuthResponse updateCustomer(Authentication authentication, @Valid @RequestBody CustomerRequest request) {
		return authenticationService.updateCustomerProfile(authentication.getName(), request);
	}
}
