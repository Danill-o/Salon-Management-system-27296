package com.SalanoManagementSystem.salon_management.Config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.SalanoManagementSystem.salon_management.Service.AuthenticationService;

@Configuration
public class InitialAdminInitializer {
	@Bean
	ApplicationRunner initializeAdmin(
			AuthenticationService authenticationService,
			PasswordEncoder passwordEncoder,
			@Value("${app.initial-admin.email:}") String email,
			@Value("${app.initial-admin.password:}") String password) {
		return args -> authenticationService.createAdminIfConfigured(email, password, passwordEncoder);
	}
}
