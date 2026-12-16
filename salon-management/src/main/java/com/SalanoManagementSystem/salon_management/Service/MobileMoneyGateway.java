package com.SalanoManagementSystem.salon_management.Service;

import java.math.BigDecimal;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import com.SalanoManagementSystem.salon_management.Model.PaymentRecord;

@Service
public class MobileMoneyGateway {
	private final RestClient restClient = createRestClient();

	@Value("${payment.mode:live}")
	private String paymentMode;

	@Value("${payment.mtn.base-url:https://sandbox.momodeveloper.mtn.com}")
	private String mtnBaseUrl;

	@Value("${payment.mtn.target-environment:sandbox}")
	private String mtnTargetEnvironment;

	@Value("${payment.mtn.subscription-key:}")
	private String mtnSubscriptionKey;

	@Value("${payment.mtn.api-user:}")
	private String mtnApiUser;

	@Value("${payment.mtn.api-key:}")
	private String mtnApiKey;

	@Value("${payment.airtel.base-url:https://openapiuat.airtel.africa}")
	private String airtelBaseUrl;

	@Value("${payment.airtel.client-id:}")
	private String airtelClientId;

	@Value("${payment.airtel.client-secret:}")
	private String airtelClientSecret;

	public void requestPayment(PaymentRecord payment) {
		if (isDemoMode()) return;
		if (payment.getProvider() == PaymentRecord.Provider.MTN_MOMO) {
			requestMtnPayment(payment);
		} else {
			requestAirtelPayment(payment);
		}
	}

	public boolean isDemoMode() {
		return "demo".equalsIgnoreCase(paymentMode);
	}

	public PaymentRecord.Status checkStatus(PaymentRecord payment) {
		if (isDemoMode()) return PaymentRecord.Status.PENDING;
		if (payment.getProvider() == PaymentRecord.Provider.MTN_MOMO) {
			return checkMtnStatus(payment);
		}
		return checkAirtelStatus(payment);
	}

	private void requestMtnPayment(PaymentRecord payment) {
		requireConfigured(mtnSubscriptionKey, "MTN_MOMO_SUBSCRIPTION_KEY");
		requireConfigured(mtnApiUser, "MTN_MOMO_API_USER");
		requireConfigured(mtnApiKey, "MTN_MOMO_API_KEY");

		String token = mtnToken();
		restClient.post()
				.uri(mtnBaseUrl + "/collection/v1_0/requesttopay")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.header("X-Reference-Id", payment.getProviderReference())
				.header("X-Target-Environment", mtnTargetEnvironment)
				.header("Ocp-Apim-Subscription-Key", mtnSubscriptionKey)
				.body(Map.of(
						"amount", payment.getAmount().setScale(0, java.math.RoundingMode.UNNECESSARY).toPlainString(),
						"currency", "RWF",
						"externalId", payment.getProviderReference(),
						"payer", Map.of(
								"partyIdType", "MSISDN",
								"partyId", payment.getPayerPhone()),
						"payerMessage", "Salon appointment payment",
						"payeeNote", "Salon appointment " + payment.getAppointment().getId()))
				.retrieve()
				.toBodilessEntity();
	}

	private PaymentRecord.Status checkMtnStatus(PaymentRecord payment) {
		requireConfigured(mtnSubscriptionKey, "MTN_MOMO_SUBSCRIPTION_KEY");
		requireConfigured(mtnApiUser, "MTN_MOMO_API_USER");
		requireConfigured(mtnApiKey, "MTN_MOMO_API_KEY");

		JsonNode response = restClient.get()
				.uri(mtnBaseUrl + "/collection/v1_0/requesttopay/" + payment.getProviderReference())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + mtnToken())
				.header("X-Target-Environment", mtnTargetEnvironment)
				.header("Ocp-Apim-Subscription-Key", mtnSubscriptionKey)
				.retrieve()
				.body(JsonNode.class);
		String status = response == null ? "" : response.path("status").asText("");
		if ("SUCCESSFUL".equalsIgnoreCase(status)) return PaymentRecord.Status.SUCCESSFUL;
		if ("FAILED".equalsIgnoreCase(status)) return PaymentRecord.Status.FAILED;
		return PaymentRecord.Status.PENDING;
	}

	private String mtnToken() {
		String credentials = Base64.getEncoder().encodeToString((mtnApiUser + ":" + mtnApiKey).getBytes(java.nio.charset.StandardCharsets.UTF_8));
		JsonNode response = restClient.post()
				.uri(mtnBaseUrl + "/collection/token/")
				.header(HttpHeaders.AUTHORIZATION, "Basic " + credentials)
				.header("Ocp-Apim-Subscription-Key", mtnSubscriptionKey)
				.retrieve()
				.body(JsonNode.class);
		return requireToken(response, "MTN");
	}

	private void requestAirtelPayment(PaymentRecord payment) {
		requireConfigured(airtelClientId, "AIRTEL_CLIENT_ID");
		requireConfigured(airtelClientSecret, "AIRTEL_CLIENT_SECRET");

		restClient.post()
				.uri(airtelBaseUrl + "/merchant/v1/payments/")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + airtelToken())
				.header("X-Country", "RW")
				.header("X-Currency", "RWF")
				.body(Map.of(
						"reference", payment.getProviderReference(),
						"subscriber", Map.of(
								"country", "RW",
								"currency", "RWF",
								"msisdn", payment.getPayerPhone()),
						"transaction", Map.of(
								"amount", integerAmount(payment.getAmount()),
								"country", "RW",
								"currency", "RWF",
								"id", payment.getProviderReference())))
				.retrieve()
				.toBodilessEntity();
	}

	private PaymentRecord.Status checkAirtelStatus(PaymentRecord payment) {
		requireConfigured(airtelClientId, "AIRTEL_CLIENT_ID");
		requireConfigured(airtelClientSecret, "AIRTEL_CLIENT_SECRET");

		JsonNode response = restClient.get()
				.uri(airtelBaseUrl + "/standard/v1/payments/" + payment.getProviderReference())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + airtelToken())
				.header("X-Country", "RW")
				.header("X-Currency", "RWF")
				.retrieve()
				.body(JsonNode.class);
		String status = response == null ? "" : response.path("data").path("transaction").path("status").asText("");
		if ("TS".equalsIgnoreCase(status) || "SUCCESSFUL".equalsIgnoreCase(status)) {
			return PaymentRecord.Status.SUCCESSFUL;
		}
		if ("TF".equalsIgnoreCase(status) || "FAILED".equalsIgnoreCase(status)) {
			return PaymentRecord.Status.FAILED;
		}
		return PaymentRecord.Status.PENDING;
	}

	private String airtelToken() {
		JsonNode response = restClient.post()
				.uri(airtelBaseUrl + "/auth/oauth2/token")
				.header("X-Country", "RW")
				.header("X-Currency", "RWF")
				.body(Map.of(
						"client_id", airtelClientId,
						"client_secret", airtelClientSecret,
						"grant_type", "client_credentials"))
				.retrieve()
				.body(JsonNode.class);
		return requireToken(response, "Airtel");
	}

	private String requireToken(JsonNode response, String provider) {
		String token = response == null ? "" : response.path("access_token").asText("");
		if (token.isBlank()) throw new IllegalStateException(provider + " did not return an access token.");
		return token;
	}

	private int integerAmount(BigDecimal amount) {
		return amount.setScale(0, java.math.RoundingMode.UNNECESSARY).intValueExact();
	}

	private void requireConfigured(String value, String environmentVariable) {
		if (value == null || value.isBlank()) {
			throw new IllegalStateException("Configure " + environmentVariable + " on the backend before accepting mobile-money payments.");
		}
	}

	private static RestClient createRestClient() {
		HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(client);
		requestFactory.setReadTimeout(Duration.ofSeconds(20));
		return RestClient.builder().requestFactory(requestFactory).build();
	}
}
