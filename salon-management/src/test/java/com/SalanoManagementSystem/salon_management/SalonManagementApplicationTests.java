package com.SalanoManagementSystem.salon_management;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.JsonNode;

import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.AppointmentResponse;
import com.SalanoManagementSystem.salon_management.Controller.dto.ServiceRequest;
import com.SalanoManagementSystem.salon_management.Model.SalonService;
import com.SalanoManagementSystem.salon_management.Model.Stylist;
import com.SalanoManagementSystem.salon_management.Model.UserAccount;
import com.SalanoManagementSystem.salon_management.Service.AppointmentService;
import com.SalanoManagementSystem.salon_management.Service.CatalogService;
import com.SalanoManagementSystem.salon_management.Service.MobileMoneyGateway;
import com.SalanoManagementSystem.salon_management.Model.PaymentRecord;
import com.SalanoManagementSystem.salon_management.Repository.UserAccountRepository;

@SpringBootTest
@AutoConfigureMockMvc
class SalonManagementApplicationTests {
	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	private final ObjectMapper objectMapper = new ObjectMapper();

	@Autowired
	private UserAccountRepository accountRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private CatalogService catalogService;

	@Autowired
	private AppointmentService appointmentService;

	@MockitoBean
	private MobileMoneyGateway mobileMoneyGateway;

	@Test
	void contextLoadsAndConnectsToDatabase() {
		assertEquals(1, jdbcTemplate.queryForObject("select 1", Integer.class));
	}

	@Test
	void persistsServiceAndBooksAnAvailableAppointment() {
		SalonService service = catalogService.getServices().get(0);
		Stylist stylist = catalogService.getStylists().get(0);
		LocalDate date = LocalDate.now().plusDays(2);
		var times = appointmentService.getAvailableTimes(service.getId(), stylist.getId(), date);
		assertFalse(times.isEmpty());

		AppointmentRequest booking = new AppointmentRequest(
				"Test Customer", "+250788000001", service.getId(), stylist.getId(), date,
				LocalTime.parse(times.get(0)), "Kigali", "Cash", "Integration test booking");
		AppointmentResponse saved = appointmentService.createAppointment(booking);
		assertNotNull(saved.id());
		assertEquals("Test Customer", saved.customer());
		assertEquals("booked", saved.status());

		AppointmentResponse confirmed = appointmentService.updateStatus(saved.id(), "confirmed");
		assertEquals("confirmed", confirmed.status());
		assertEquals(saved.id(), appointmentService.getAppointment(saved.id()).id());
	}

	@Test
	void updatesPersistedServiceFields() {
		SalonService service = catalogService.getServices().get(0);
		ServiceRequest update = new ServiceRequest(service.getName(), service.getCategory(),
				service.getPrice().add(java.math.BigDecimal.ONE), service.getDuration(),
				service.getDescription(), service.getImage(), service.isAvailable());
		SalonService saved = catalogService.updateService(service.getId(), update);
		assertEquals(update.price(), saved.getPrice());
	}

	@Test
	void restCatalogIsAvailableAndRejectsInvalidInput() throws Exception {
		mockMvc.perform(get("/api/v1/services"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").exists())
				.andExpect(jsonPath("$[0].name").isString());

		mockMvc.perform(post("/api/v1/services")
				.header("Authorization", "Bearer " + createAdminToken())
				.contentType("application/json")
				.content("{\"name\":\"\",\"category\":\"Hair\",\"price\":-10,\"duration\":5}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Request validation failed."))
				.andExpect(jsonPath("$.details.name").exists());
	}

	@Test
	void restCatalogAndCustomerResourcesSupportFullCrud() throws Exception {
		String adminToken = createAdminToken();

		String serviceJson = mockMvc.perform(post("/api/v1/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Service","category":"Hair","price":12500.00,"duration":30,"description":"API CRUD test","image":"","available":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String serviceId = objectMapper.readTree(serviceJson).path("id").asText();
		assertTrue(collectionContainsId("/api/v1/services", adminToken, serviceId));
		mockMvc.perform(put("/api/v1/services/" + serviceId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Service Updated","category":"Hair","price":15000.00,"duration":45,"description":"Updated API CRUD test","image":"","available":true}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("CRUD Test Service Updated"));
		mockMvc.perform(delete("/api/v1/services/" + serviceId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());
		assertFalse(collectionContainsId("/api/v1/services", adminToken, serviceId));

		String stylistJson = mockMvc.perform(post("/api/v1/stylists")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Stylist","specialty":"Hair","phone":"+250788001001","bio":"API CRUD test","avatar":"","rating":4.5,"active":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String stylistId = objectMapper.readTree(stylistJson).path("id").asText();
		assertTrue(collectionContainsId("/api/v1/stylists", adminToken, stylistId));
		mockMvc.perform(put("/api/v1/stylists/" + stylistId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Stylist Updated","specialty":"Color","phone":"+250788001001","bio":"Updated API CRUD test","avatar":"","rating":4.7,"active":true}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("CRUD Test Stylist Updated"));
		mockMvc.perform(delete("/api/v1/stylists/" + stylistId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());
		assertFalse(collectionContainsId("/api/v1/stylists", adminToken, stylistId));

		String phone = "+2507" + String.format("%07d", Math.floorMod(System.nanoTime(), 10_000_000L));
		String email = "crud-" + UUID.randomUUID() + "@example.com";
		String customerJson = mockMvc.perform(post("/api/v1/customers")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Customer","phone":"%s","email":"%s"}
						""".formatted(phone, email)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String customerId = objectMapper.readTree(customerJson).path("id").asText();
		assertTrue(collectionContainsId("/api/v1/customers", adminToken, customerId));
		mockMvc.perform(put("/api/v1/customers/" + customerId)
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"CRUD Test Customer Updated","phone":"%s","email":"%s"}
						""".formatted(phone, email)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("CRUD Test Customer Updated"));
		mockMvc.perform(delete("/api/v1/customers/" + customerId)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isNoContent());
		assertFalse(collectionContainsId("/api/v1/customers", adminToken, customerId));
	}

	@Test
	void restBookingChecksAvailabilityAndPersistsTheSubmittedAppointment() throws Exception {
		SalonService service = catalogService.getServices().get(0);
		Stylist stylist = catalogService.getStylists().get(0);
		LocalDate date = LocalDate.now().plusDays(3);

		mockMvc.perform(get("/api/v1/appointments/availability")
				.param("serviceId", service.getId().toString())
				.param("stylistId", stylist.getId().toString())
				.param("date", date.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.times[0]").value("09:00"));

		String payload = """
				{
				  "customerName": "REST Customer",
				  "customerPhone": "+250788000002",
				  "serviceId": "%s",
				  "stylistId": "%s",
				  "date": "%s",
				  "time": "09:00",
				  "branch": "Kigali",
				  "paymentMethod": "Cash",
				  "notes": "API integration test"
				}
				""".formatted(service.getId(), stylist.getId(), date);
		String token = registerCustomer("booking-" + UUID.randomUUID() + "@example.com", "+250788000002");
		mockMvc.perform(post("/api/v1/appointments")
				.header("Authorization", "Bearer " + token)
				.contentType("application/json")
				.content(payload))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.customer").value("API Customer"))
				.andExpect(jsonPath("$.phone").value("+250788000002"))
				.andExpect(jsonPath("$.status").value("booked"))
				.andExpect(jsonPath("$.serviceId").value(service.getId().toString()));

		mockMvc.perform(post("/api/v1/appointments")
				.header("Authorization", "Bearer " + token)
				.contentType("application/json")
				.content(payload))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("That appointment time is no longer available."));
	}

	@Test
	void providerConfirmationRecordsPaymentAndConfirmsAppointmentAutomatically() throws Exception {
		SalonService service = catalogService.getServices().get(0);
		Stylist stylist = catalogService.getStylists().get(0);
		String customerToken = registerCustomer("payment-" + UUID.randomUUID() + "@example.com", "+250788000010");
		String adminToken = createAdminToken();
		LocalDate date = LocalDate.now().plusDays(10);
		var times = appointmentService.getAvailableTimes(service.getId(), stylist.getId(), date);
		assertFalse(times.isEmpty());
		AppointmentResponse appointment = appointmentService.createAppointment(new AppointmentRequest(
				"Mobile Payment Customer", "+250788000010", service.getId(), stylist.getId(), date,
				LocalTime.parse(times.get(0)), "Kigali", "MTN Mobile Money", ""));
		String unrelatedCustomerToken = registerCustomer(
				"unrelated-" + UUID.randomUUID() + "@example.com", "+250788000011");

		doNothing().when(mobileMoneyGateway).requestPayment(any());
		when(mobileMoneyGateway.checkStatus(any())).thenReturn(PaymentRecord.Status.SUCCESSFUL);
		mockMvc.perform(post("/api/v1/payments")
				.header("Authorization", "Bearer " + unrelatedCustomerToken)
				.contentType("application/json")
				.content("""
						{"appointmentId":"%s","method":"MTN Mobile Money","phone":"+250 788 000 010"}
						""".formatted(appointment.id())))
				.andExpect(status().isNotFound());
		String paymentJson = mockMvc.perform(post("/api/v1/payments")
				.header("Authorization", "Bearer " + customerToken)
				.contentType("application/json")
				.content("""
						{"appointmentId":"%s","method":"MTN Mobile Money","phone":"+250 788 000 010"}
						""".formatted(appointment.id())))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andReturn().getResponse().getContentAsString();
		var payment = new com.fasterxml.jackson.databind.ObjectMapper().readTree(paymentJson);
		mockMvc.perform(get("/api/v1/payments")
				.header("Authorization", "Bearer " + customerToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/payments")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get("/api/v1/payments/" + payment.path("id").asText())
				.header("X-Payment-Token", "invalid"))
				.andExpect(status().isNotFound());
		mockMvc.perform(get("/api/v1/payments/" + payment.path("id").asText())
				.header("X-Payment-Token", payment.path("accessToken").asText()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("SUCCESSFUL"));
		mockMvc.perform(get("/api/v1/payments")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].status").value("SUCCESSFUL"))
				.andExpect(jsonPath("$[0].appointmentId").value(appointment.id().toString()));
		assertEquals("confirmed", appointmentService.getAppointment(appointment.id()).status());
		verify(mobileMoneyGateway).requestPayment(any());
	}

	@Test
	void demoPaymentIsClearlySimulatedAndCompletedAppointmentsRemainPayable() throws Exception {
		SalonService service = catalogService.getServices().get(0);
		Stylist stylist = catalogService.getStylists().get(0);
		String phone = "+250788000030";
		String customerToken = registerCustomer("demo-payment-" + UUID.randomUUID() + "@example.com", phone);
		String adminToken = createAdminToken();
		LocalDate date = LocalDate.now().plusDays(14);
		var times = appointmentService.getAvailableTimes(service.getId(), stylist.getId(), date);
		assertFalse(times.isEmpty());
		AppointmentResponse completedAppointment = appointmentService.createAppointment(new AppointmentRequest(
				"Demo Payment Customer", phone, service.getId(), stylist.getId(), date,
				LocalTime.parse(times.get(0)), "Kigali", "MTN Mobile Money", ""));
		appointmentService.updateStatus(completedAppointment.id(), "completed");
		when(mobileMoneyGateway.isDemoMode()).thenReturn(true);
		mockMvc.perform(get("/api/v1/payments/mode"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.demo").value(true));

		String demoPaymentJson = mockMvc.perform(post("/api/v1/payments")
				.header("Authorization", "Bearer " + customerToken)
				.contentType("application/json")
				.content("""
						{"appointmentId":"%s","method":"MTN Mobile Money","phone":"%s"}
						""".formatted(completedAppointment.id(), phone)))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.status").value("DEMO_SUCCESSFUL"))
				.andExpect(jsonPath("$.message").value(
						"Demo payment completed. No real money was charged; this transaction does not confirm the appointment or count as revenue."))
				.andExpect(jsonPath("$.appointmentStatus").value("completed"))
				.andReturn().getResponse().getContentAsString();
		String demoPaymentId = objectMapper.readTree(demoPaymentJson).path("id").asText();
		mockMvc.perform(get("/api/v1/payments")
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(result -> assertFalse(objectMapper.readTree(result.getResponse().getContentAsString())
						.findValuesAsText("id").contains(demoPaymentId)));
		verify(mobileMoneyGateway, never()).requestPayment(any());
		assertEquals("completed", appointmentService.getAppointment(completedAppointment.id()).status());

		LocalDate cancelledDate = date.plusDays(1);
		var cancelledTimes = appointmentService.getAvailableTimes(service.getId(), stylist.getId(), cancelledDate);
		AppointmentResponse cancelledAppointment = appointmentService.createAppointment(new AppointmentRequest(
				"Demo Payment Customer", phone, service.getId(), stylist.getId(), cancelledDate,
				LocalTime.parse(cancelledTimes.get(0)), "Kigali", "MTN Mobile Money", ""));
		appointmentService.updateStatus(cancelledAppointment.id(), "cancelled");
		mockMvc.perform(post("/api/v1/payments")
				.header("Authorization", "Bearer " + customerToken)
				.contentType("application/json")
				.content("""
						{"appointmentId":"%s","method":"MTN Mobile Money","phone":"%s"}
						""".formatted(cancelledAppointment.id(), phone)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Payment is not available for cancelled appointments."));
	}

	@Test
	void privateEndpointsRequireAuthenticationAndCustomerRegistrationIssuesJwt() throws Exception {
		mockMvc.perform(get("/api/v1/appointments")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/customers")).andExpect(status().isUnauthorized());
		String token = registerCustomer("auth-" + UUID.randomUUID() + "@example.com", "+250788000020");
		mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.role").value("CUSTOMER"))
				.andExpect(jsonPath("$.email").exists());
		mockMvc.perform(get("/api/v1/appointments").header("Authorization", "Bearer " + token))
				.andExpect(status().isForbidden());

		SalonService service = catalogService.getServices().get(0);
		Stylist stylist = catalogService.getStylists().get(0);
		LocalDate date = LocalDate.now().plusDays(11);
		var times = appointmentService.getAvailableTimes(service.getId(), stylist.getId(), date);
		appointmentService.createAppointment(new AppointmentRequest(
				"Existing Customer", "+250788000021", service.getId(), stylist.getId(), date,
				LocalTime.parse(times.get(0)), "Kigali", "Cash", ""));
		mockMvc.perform(post("/api/v1/auth/register")
				.contentType("application/json")
				.content("""
						{"name":"Claim Attempt","phone":"+250788000021","email":"claim-%s@example.com","password":"SecurePassword123!"}
						""".formatted(UUID.randomUUID())))
				.andExpect(status().isConflict());
	}

	@Test
	void staffServiceAssignmentsEnforceRoleAuthMultiAssignAndBookingValidation() throws Exception {
		String adminToken = createAdminToken();
		String customerToken = registerCustomer("assign-cust-" + UUID.randomUUID() + "@example.com", "+250788000040");

		String s1Json = mockMvc.perform(post("/api/v1/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"Assignment Cut","category":"Hair","price":6000.00,"duration":30,"description":"Test","image":"","available":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String s2Json = mockMvc.perform(post("/api/v1/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"Assignment Color","category":"Hair","price":14000.00,"duration":60,"description":"Test","image":"","available":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String s3Json = mockMvc.perform(post("/api/v1/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"Assignment Spa","category":"Skin","price":18000.00,"duration":60,"description":"Test","image":"","available":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();

		String service1Id = objectMapper.readTree(s1Json).path("id").asText();
		String service2Id = objectMapper.readTree(s2Json).path("id").asText();
		String service3Id = objectMapper.readTree(s3Json).path("id").asText();

		String stylistAJson = mockMvc.perform(post("/api/v1/stylists")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"Eric Niyonsenga","specialty":"Hair","phone":"+250788001100","bio":"","avatar":"","rating":4.9,"active":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		String stylistBJson = mockMvc.perform(post("/api/v1/stylists")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"name":"Aline Mukeshimana","specialty":"Color","phone":"+250788001101","bio":"","avatar":"","rating":4.8,"active":true}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();

		String stylistAId = objectMapper.readTree(stylistAJson).path("id").asText();
		String stylistBId = objectMapper.readTree(stylistBJson).path("id").asText();

		String staffAEmail = "eric-" + UUID.randomUUID() + "@salon.rw";
		mockMvc.perform(put("/api/v1/stylists/" + stylistAId + "/account")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("""
						{"email":"%s","password":"StaffPassword123!"}
						""".formatted(staffAEmail)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accountEmail").value(staffAEmail));

		String staffAToken = loginUser(staffAEmail, "StaffPassword123!");

		// Non-admins cannot manage assignments
		mockMvc.perform(get("/api/v1/staff/assignments")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/v1/staff/assignments").header("Authorization", "Bearer " + customerToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(post("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + staffAToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + service1Id + "\"]}"))
				.andExpect(status().isForbidden());

		// Validation errors: empty list and invalid service ID
		mockMvc.perform(post("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[]}"))
				.andExpect(status().isBadRequest());
		mockMvc.perform(post("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + UUID.randomUUID() + "\"]}"))
				.andExpect(status().isNotFound());

		// Assign single service to Stylist A, multiple services to Stylist B
		mockMvc.perform(post("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + service1Id + "\"]}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.services.length()").value(1))
				.andExpect(jsonPath("$.services[0].id").value(service1Id));

		// Duplicate assignment returns 409 Conflict
		mockMvc.perform(post("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + service1Id + "\"]}"))
				.andExpect(status().isConflict());

		// Assign multiple services to Stylist B
		mockMvc.perform(post("/api/v1/staff/" + stylistBId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + service2Id + "\",\"" + service3Id + "\"]}"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.services.length()").value(2));

		// Staff Dashboard endpoint uses authenticated JWT identity only
		mockMvc.perform(get("/api/v1/staff/me/services").header("Authorization", "Bearer " + customerToken))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/v1/staff/me/services").header("Authorization", "Bearer " + staffAToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.staffId").value(stylistAId))
				.andExpect(jsonPath("$.services.length()").value(1))
				.andExpect(jsonPath("$.services[0].id").value(service1Id));

		// Customer booking: service1 lists only Stylist A; unassigned Stylist A cannot be booked for service2
		mockMvc.perform(get("/api/v1/services/" + service1Id + "/stylists"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].id").value(stylistAId));

		LocalDate bookingDate = LocalDate.now().plusDays(4);
		mockMvc.perform(get("/api/v1/appointments/availability")
				.param("serviceId", service2Id)
				.param("stylistId", stylistAId)
				.param("date", bookingDate.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.times.length()").value(0));

		mockMvc.perform(post("/api/v1/appointments")
				.header("Authorization", "Bearer " + customerToken)
				.contentType("application/json")
				.content("""
						{"customerName":"Guest","customerPhone":"+250788000040","serviceId":"%s","stylistId":"%s","date":"%s","time":"10:00","branch":"Kigali","paymentMethod":"Cash","notes":""}
						""".formatted(service2Id, stylistAId, bookingDate)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Selected stylist is not assigned to perform this service."));

		// Replace Stylist A's services to include service1 and service2, then book and remove service2
		mockMvc.perform(put("/api/v1/staff/" + stylistAId + "/services")
				.header("Authorization", "Bearer " + adminToken)
				.contentType("application/json")
				.content("{\"serviceIds\":[\"" + service1Id + "\",\"" + service2Id + "\"]}"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.services.length()").value(2));

		mockMvc.perform(post("/api/v1/appointments")
				.header("Authorization", "Bearer " + customerToken)
				.contentType("application/json")
				.content("""
						{"customerName":"Guest","customerPhone":"+250788000040","serviceId":"%s","stylistId":"%s","date":"%s","time":"10:00","branch":"Kigali","paymentMethod":"Cash","notes":""}
						""".formatted(service2Id, stylistAId, bookingDate)))
				.andExpect(status().isCreated());

		mockMvc.perform(delete("/api/v1/staff/" + stylistAId + "/services/" + service2Id)
				.header("Authorization", "Bearer " + adminToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.services.length()").value(1));
	}

	private String loginUser(String email, String password) throws Exception {
		String json = mockMvc.perform(post("/api/v1/auth/login")
				.contentType("application/json")
				.content("""
						{"email":"%s","password":"%s"}
						""".formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(json).path("accessToken").asText();
	}

	private String registerCustomer(String email, String phone) throws Exception {
		String json = mockMvc.perform(post("/api/v1/auth/register")
				.contentType("application/json")
				.content("""
						{"name":"API Customer","phone":"%s","email":"%s","password":"SecurePassword123!"}
						""".formatted(phone, email)))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(json).path("accessToken").asText();
	}

	private String createAdminToken() throws Exception {
		String email = "admin-" + UUID.randomUUID() + "@example.com";
		String password = "SecureAdminPassword123!";
		accountRepository.save(new UserAccount(email, passwordEncoder.encode(password), UserAccount.Role.ADMIN, null, null));
		String json = mockMvc.perform(post("/api/v1/auth/login")
				.contentType("application/json")
				.content("""
						{"email":"%s","password":"%s"}
						""".formatted(email, password)))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		return objectMapper.readTree(json).path("accessToken").asText();
	}

	private boolean collectionContainsId(String endpoint, String token, String id) throws Exception {
		String json = mockMvc.perform(get(endpoint)
				.header("Authorization", "Bearer " + token))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		JsonNode collection = objectMapper.readTree(json);
		return collection.findValuesAsText("id").contains(id);
	}

}
