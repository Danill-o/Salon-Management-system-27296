package com.SalanoManagementSystem.salon_management.Service;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import jakarta.persistence.EntityNotFoundException;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.AuthResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.LoginRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.RegisterRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.CustomerRequest;
import com.SalanoManagementSystem.salon_management.Model.Customer;
import com.SalanoManagementSystem.salon_management.Model.UserAccount;
import com.SalanoManagementSystem.salon_management.Model.UserAccount.Role;
import com.SalanoManagementSystem.salon_management.Repository.UserAccountRepository;

@Service
public class AuthenticationService {
	private final UserAccountRepository accountRepository;
	private final CustomerService customerService;
	private final PasswordEncoder passwordEncoder;
	private final JwtEncoder jwtEncoder;
	private final long tokenLifetimeSeconds;

	public AuthenticationService(
			UserAccountRepository accountRepository,
			CustomerService customerService,
			PasswordEncoder passwordEncoder,
			JwtEncoder jwtEncoder,
			@Value("${security.jwt.lifetime-seconds:3600}") long tokenLifetimeSeconds) {
		this.accountRepository = accountRepository;
		this.customerService = customerService;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
		this.tokenLifetimeSeconds = tokenLifetimeSeconds;
	}

	@Transactional
	public AuthResponse registerCustomer(RegisterRequest request) {
		validateBcryptPasswordLength(request.password());
		String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
		if (accountRepository.existsByEmailIgnoreCase(email)) {
			throw new IllegalStateException("An account with this email already exists.");
		}
		String phone = normalizePhone(request.phone());
		var existingCustomer = customerService.findByPhone(phone);
		if (existingCustomer.isPresent()) {
			throw new IllegalStateException("This phone is already linked to a salon record. Contact salon staff to verify and connect your account.");
		}
		var customer = customerService.createCustomer(new CustomerRequest(request.name().trim(), phone, email));
		UserAccount account = accountRepository.save(new UserAccount(
				email, passwordEncoder.encode(request.password()), Role.CUSTOMER, customer, null));
		return authenticate(account);
	}

	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		validateBcryptPasswordLength(request.password());
		UserAccount account = accountRepository.findByEmailIgnoreCase(request.email().trim())
				.orElseThrow(() -> new IllegalArgumentException("Email or password is incorrect."));
		if (!passwordEncoder.matches(request.password(), account.getPasswordHash())) {
			throw new IllegalArgumentException("Email or password is incorrect.");
		}
		return authenticate(account);
	}

	@Transactional(readOnly = true)
	public AuthResponse currentUser(String accountId) {
		UserAccount account = accountRepository.findById(java.util.UUID.fromString(accountId))
				.orElseThrow(() -> new EntityNotFoundException("Account was not found."));
		return AuthResponse.from(account, null, null);
	}

	@Transactional
	public AuthResponse updateCustomerProfile(String accountId, CustomerRequest request) {
		UserAccount account = accountRepository.findById(java.util.UUID.fromString(accountId))
				.orElseThrow(() -> new EntityNotFoundException("Account was not found."));
		if (account.getRole() != Role.CUSTOMER || account.getCustomer() == null) {
			throw new EntityNotFoundException("Customer account was not found.");
		}
		String email = request.email().trim().toLowerCase(java.util.Locale.ROOT);
		UserAccount existing = accountRepository.findByEmailIgnoreCase(email).orElse(null);
		if (existing != null && !existing.getId().equals(account.getId())) {
			throw new IllegalStateException("An account with this email already exists.");
		}
		Customer customer = account.getCustomer();
		String phone = normalizePhone(request.phone());
		var existingCustomer = customerService.findByPhone(phone);
		if (existingCustomer.isPresent() && !existingCustomer.get().getId().equals(customer.getId())) {
			throw new IllegalStateException("This phone number is already linked to another salon record.");
		}
		customer.setName(request.name().trim());
		customer.setPhone(phone);
		customer.setEmail(email);
		account.setEmail(email);
		return AuthResponse.from(accountRepository.save(account), null, null);
	}

	@Transactional
	public UserAccount createAdminIfConfigured(String email, String password, PasswordEncoder encoder) {
		boolean emailProvided = email != null && !email.isBlank();
		boolean passwordProvided = password != null && !password.isBlank();
		if (!emailProvided && !passwordProvided) return null;
		if (!emailProvided || !passwordProvided || password.length() < 12 || password.length() > 72
				|| password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalStateException("Configure both INITIAL_ADMIN_EMAIL and a 12-72 character INITIAL_ADMIN_PASSWORD.");
		}
		String normalizedEmail = email.trim().toLowerCase(java.util.Locale.ROOT);
		return accountRepository.findByEmailIgnoreCase(normalizedEmail).orElseGet(() ->
				accountRepository.save(new UserAccount(normalizedEmail, encoder.encode(password), Role.ADMIN, null, null)));
	}

	private AuthResponse authenticate(UserAccount account) {
		Instant issuedAt = Instant.now();
		Instant expiresAt = issuedAt.plusSeconds(tokenLifetimeSeconds);
		Map<String, Object> claims = new HashMap<>();
		claims.put("role", account.getRole().name());
		claims.put("userId", account.getId().toString());
		if (account.getCustomer() != null) claims.put("customerId", account.getCustomer().getId().toString());
		if (account.getStylist() != null) claims.put("stylistId", account.getStylist().getId().toString());
		JwtClaimsSet jwt = JwtClaimsSet.builder()
				.issuer("salon-management")
				.subject(account.getId().toString())
				.issuedAt(issuedAt)
				.expiresAt(expiresAt)
				.claims(existing -> existing.putAll(claims))
				.build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(
				JwsHeader.with(MacAlgorithm.HS256).build(), jwt)).getTokenValue();
		return AuthResponse.from(account, token, expiresAt);
	}

	private String normalizePhone(String value) {
		String digits = value.replaceAll("\\D", "");
		if (digits.startsWith("0") && digits.length() == 10) digits = "250" + digits.substring(1);
		else if (digits.length() == 9) digits = "250" + digits;
		if (!digits.matches("2507[2389]\\d{7}")) {
			throw new IllegalArgumentException("Enter a valid Rwanda phone number.");
		}
		return "+" + digits;
	}

	private void validateBcryptPasswordLength(String password) {
		if (password.getBytes(StandardCharsets.UTF_8).length > 72) {
			throw new IllegalArgumentException("Password must not exceed 72 UTF-8 bytes.");
		}
	}
}
