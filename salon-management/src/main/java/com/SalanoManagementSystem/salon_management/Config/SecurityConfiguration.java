package com.SalanoManagementSystem.salon_management.Config;

import java.nio.charset.StandardCharsets;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfiguration {
	@Bean
	SecretKey jwtSigningKey(@Value("${security.jwt.secret:}") String secret) {
		if (secret == null || secret.getBytes(StandardCharsets.UTF_8).length < 32) {
			throw new IllegalStateException("Configure JWT_SECRET with at least 32 characters before starting the API.");
		}
		return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
	}

	@Bean
	JwtEncoder jwtEncoder(SecretKey signingKey) {
		return new NimbusJwtEncoder(new ImmutableSecret<>(signingKey));
	}

	@Bean
	JwtDecoder jwtDecoder(SecretKey signingKey) {
		return NimbusJwtDecoder.withSecretKey(signingKey).macAlgorithm(MacAlgorithm.HS256).build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder(12);
	}

	@Bean
	JwtAuthenticationConverter jwtAuthenticationConverter() {
		JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
		roles.setAuthoritiesClaimName("role");
		roles.setAuthorityPrefix("ROLE_");
		JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
		converter.setJwtGrantedAuthoritiesConverter(roles);
		return converter;
	}

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter converter) throws Exception {
		http
				.csrf(csrf -> csrf.disable())
				.cors(cors -> {})
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(authorize -> authorize
						.requestMatchers("/api/v1/auth/register", "/api/v1/auth/login").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/services/**", "/api/v1/stylists/**").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/appointments/availability").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/payments/mode").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/payments/{id}").permitAll()
						.requestMatchers(HttpMethod.GET, "/api/v1/payments").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/v1/payments").hasRole("CUSTOMER")
						.requestMatchers(HttpMethod.GET, "/api/v1/staff/me/services").hasRole("STYLIST")
						.requestMatchers("/api/v1/staff/**").hasRole("ADMIN")
						.requestMatchers("/api/v1/services/**", "/api/v1/stylists/**").hasRole("ADMIN")
						.requestMatchers("/api/v1/customers/me").hasAnyRole("CUSTOMER", "ADMIN")
						.requestMatchers("/api/v1/customers/**").hasRole("ADMIN")
						.requestMatchers(HttpMethod.POST, "/api/v1/appointments").hasAnyRole("CUSTOMER", "ADMIN")
						.requestMatchers(HttpMethod.GET, "/api/v1/appointments/**").hasAnyRole("ADMIN", "STYLIST")
						.requestMatchers("/api/v1/appointments/**").hasAnyRole("ADMIN", "STYLIST")
						.anyRequest().authenticated())
				.oauth2ResourceServer(resourceServer -> resourceServer
						.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)))
				.httpBasic(basic -> basic.disable())
				.formLogin(form -> form.disable())
				.logout(logout -> logout.disable());
		return http.build();
	}
}
