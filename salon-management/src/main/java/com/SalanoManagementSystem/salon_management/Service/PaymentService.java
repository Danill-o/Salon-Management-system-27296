package com.SalanoManagementSystem.salon_management.Service;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

import jakarta.persistence.EntityNotFoundException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.SalanoManagementSystem.salon_management.Controller.dto.PaymentRequest;
import com.SalanoManagementSystem.salon_management.Controller.dto.PaymentResponse;
import com.SalanoManagementSystem.salon_management.Model.Appointment;
import com.SalanoManagementSystem.salon_management.Model.PaymentRecord;
import com.SalanoManagementSystem.salon_management.Repository.AppointmentRepository;
import com.SalanoManagementSystem.salon_management.Repository.PaymentRepository;
import com.SalanoManagementSystem.salon_management.Repository.UserAccountRepository;
import com.SalanoManagementSystem.salon_management.Model.UserAccount;

@Service
public class PaymentService {
	private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);
	private static final SecureRandom secureRandom = new SecureRandom();

	private final PaymentRepository paymentRepository;
	private final AppointmentRepository appointmentRepository;
	private final MobileMoneyGateway gateway;
	private final UserAccountRepository accountRepository;

	public PaymentService(PaymentRepository paymentRepository, AppointmentRepository appointmentRepository,
			MobileMoneyGateway gateway, UserAccountRepository accountRepository) {
		this.paymentRepository = paymentRepository;
		this.appointmentRepository = appointmentRepository;
		this.gateway = gateway;
		this.accountRepository = accountRepository;
	}

	@Transactional
	public PaymentResponse initiate(PaymentRequest request, String accountId) {
		UserAccount account = accountRepository.findById(UUID.fromString(accountId))
				.orElseThrow(() -> new EntityNotFoundException("Customer account was not found."));
		if (account.getRole() != UserAccount.Role.CUSTOMER || account.getCustomer() == null) {
			throw new EntityNotFoundException("Customer account was not found.");
		}
		Appointment appointment = appointmentRepository.findByIdForPayment(request.appointmentId())
				.orElseThrow(() -> new EntityNotFoundException("Appointment was not found."));
		if (appointment.getCustomer() == null || !appointment.getCustomer().getId().equals(account.getCustomer().getId())) {
			throw new EntityNotFoundException("Appointment was not found.");
		}
		if ("cancelled".equals(appointment.getStatus())) {
			throw new IllegalStateException("Payment is not available for cancelled appointments.");
		}

		List<PaymentRecord> existing = paymentRepository.findAllByAppointment_IdAndStatus(
				appointment.getId(), PaymentRecord.Status.SUCCESSFUL);
		BigDecimal paid = existing.stream().map(PaymentRecord::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
		BigDecimal due = appointment.getServicePrice().subtract(paid);
		if (due.signum() <= 0) throw new IllegalStateException("This appointment is already fully paid.");
		if (!paymentRepository.findAllByAppointment_IdAndStatus(appointment.getId(), PaymentRecord.Status.PENDING).isEmpty()) {
			throw new IllegalStateException("A payment request is already in progress for this appointment.");
		}
		String payerPhone = normalizeRwandaPhone(request.phone());
		if (!payerPhone.equals(normalizeRwandaPhone(appointment.getCustomerPhone()))) {
			throw new IllegalArgumentException("Use the mobile-money number registered with this appointment.");
		}

		PaymentRecord payment = new PaymentRecord();
		payment.setAppointment(appointment);
		payment.setProvider("MTN Mobile Money".equals(request.method())
				? PaymentRecord.Provider.MTN_MOMO : PaymentRecord.Provider.AIRTEL_MONEY);
		payment.setAmount(due);
		payment.setPayerPhone(payerPhone);
		payment.setProviderReference(UUID.randomUUID().toString());
		String accessToken = newAccessToken();
		payment.setAccessTokenHash(sha256(accessToken));
		payment = paymentRepository.save(payment);

		String message;
		if (gateway.isDemoMode()) {
			payment.setStatus(PaymentRecord.Status.DEMO_SUCCESSFUL);
			payment = paymentRepository.save(payment);
			message = "Demo payment completed. No real money was charged; this transaction does not confirm the appointment or count as revenue.";
		} else {
			try {
				gateway.requestPayment(payment);
				message = "Approve the payment request on your phone. The payment will update automatically when the provider confirms it.";
			} catch (IllegalStateException error) {
				payment.setStatus(PaymentRecord.Status.FAILED);
				payment.setFailureReason(error.getMessage());
				payment = paymentRepository.save(payment);
				message = error.getMessage();
			} catch (RuntimeException error) {
				logger.warn("Payment request status is uncertain for reference {}.", payment.getProviderReference());
				message = "The provider response is pending. Check your phone and wait while the system verifies the transaction.";
			}
		}
		return PaymentResponse.from(payment, accessToken, message);
	}

	public boolean isDemoMode() {
		return gateway.isDemoMode();
	}

	@Transactional
	public PaymentResponse getStatus(UUID paymentId, String accessToken) {
		PaymentRecord payment = paymentRepository.findById(paymentId)
				.orElseThrow(() -> new EntityNotFoundException("Payment was not found."));
		if (accessToken == null || !MessageDigest.isEqual(
				sha256(accessToken).getBytes(StandardCharsets.US_ASCII),
				payment.getAccessTokenHash().getBytes(StandardCharsets.US_ASCII))) {
			throw new EntityNotFoundException("Payment was not found.");
		}
		payment = refreshStatus(payment);
		return PaymentResponse.from(payment, null, statusMessage(payment.getStatus()));
	}

	@Transactional(readOnly = true)
	public List<PaymentResponse> getSuccessfulPayments() {
		return paymentRepository.findAllByStatusOrderByCreatedAtDesc(PaymentRecord.Status.SUCCESSFUL)
				.stream()
				.map(payment -> PaymentResponse.from(payment, null, "Payment verified by the provider."))
				.toList();
	}

	@Scheduled(fixedDelayString = "${payment.reconcile-interval-ms:15000}")
	@Transactional
	public void reconcilePendingPayments() {
		if (gateway.isDemoMode()) return;
		for (PaymentRecord payment : paymentRepository.findAllByStatus(PaymentRecord.Status.PENDING)) {
			try {
				refreshStatus(payment);
			} catch (RuntimeException error) {
				logger.warn("Could not verify pending payment {} with its provider.", payment.getProviderReference());
			}
		}
	}

	private PaymentRecord refreshStatus(PaymentRecord payment) {
		if (payment.getStatus() != PaymentRecord.Status.PENDING || gateway.isDemoMode()) return payment;
		PaymentRecord.Status status = gateway.checkStatus(payment);
		if (status != PaymentRecord.Status.PENDING) {
			payment.setStatus(status);
			if (status == PaymentRecord.Status.FAILED) {
				payment.setFailureReason("The mobile-money provider reported that the transaction failed.");
			}
			payment = paymentRepository.save(payment);
			if (status == PaymentRecord.Status.SUCCESSFUL) {
				Appointment appointment = payment.getAppointment();
				if ("booked".equals(appointment.getStatus())) {
					appointment.setStatus("confirmed");
					appointmentRepository.save(appointment);
				}
			}
		}
		return payment;
	}

	private String normalizeRwandaPhone(String value) {
		String digits = value.replaceAll("\\D", "");
		if (digits.startsWith("0") && digits.length() == 10) digits = "250" + digits.substring(1);
		else if (digits.length() == 9) digits = "250" + digits;
		if (!digits.matches("2507[2389]\\d{7}")) {
			throw new IllegalArgumentException("Use a valid Rwanda mobile-money phone number.");
		}
		return digits;
	}

	private String newAccessToken() {
		byte[] bytes = new byte[32];
		secureRandom.nextBytes(bytes);
		return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
	}

	private String sha256(String value) {
		try {
			return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8)));
		} catch (NoSuchAlgorithmException error) {
			throw new IllegalStateException("SHA-256 is not available.", error);
		}
	}

	private String statusMessage(PaymentRecord.Status status) {
		return switch (status) {
			case SUCCESSFUL -> "Payment received and verified.";
			case DEMO_SUCCESSFUL -> "Demo payment completed. No real money was charged.";
			case FAILED -> "The provider did not complete this payment. You can try again.";
			case PENDING -> "Waiting for mobile-money confirmation. The status updates automatically.";
		};
	}
}
