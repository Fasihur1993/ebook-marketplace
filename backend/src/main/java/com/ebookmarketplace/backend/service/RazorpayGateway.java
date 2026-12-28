package com.ebookmarketplace.backend.service;

import tools.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Map;

@Service
public class RazorpayGateway {
    private final String keyId;
    private final String keySecret;
    private final RestClient client;

    public RazorpayGateway(
            @Value("${payment.razorpay.key-id:}") String keyId,
            @Value("${payment.razorpay.key-secret:}") String keySecret) {
        this.keyId = keyId == null ? "" : keyId.trim();
        this.keySecret = keySecret == null ? "" : keySecret.trim();
        this.client = RestClient.builder()
                .baseUrl("https://api.razorpay.com/v1")
                .defaultHeaders(headers -> headers.setBasicAuth(this.keyId, this.keySecret))
                .build();
    }

    public boolean isConfigured() {
        return !keyId.isBlank() && !keySecret.isBlank();
    }

    public String getKeyId() {
        requireConfigured();
        return keyId;
    }

    public String getMode() {
        return keyId.startsWith("rzp_test_") ? "test" : "live";
    }

    public ProviderOrder createOrder(Long orderId, BigDecimal amount, String currency) {
        requireConfigured();
        long subunits = toSubunits(amount);
        try {
            JsonNode response = client.post()
                    .uri("/orders")
                    .body(Map.of(
                            "amount", subunits,
                            "currency", currency,
                            "receipt", "ebook-" + orderId))
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || response.path("id").asText().isBlank()) {
                throw new IllegalStateException("Razorpay did not return an order ID");
            }
            return new ProviderOrder(response.path("id").asText(), subunits, currency);
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to create a Razorpay order. Check the test API keys and try again.", exception);
        }
    }

    public ProviderPayment fetchPayment(String paymentId) {
        requireConfigured();
        try {
            JsonNode response = client.get()
                    .uri("/payments/{paymentId}", paymentId)
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null) {
                throw new IllegalStateException("Razorpay returned an empty payment response");
            }
            return new ProviderPayment(
                    response.path("id").asText(),
                    response.path("order_id").asText(),
                    response.path("amount").asLong(-1),
                    response.path("currency").asText(),
                    response.path("status").asText());
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to verify the Razorpay payment status", exception);
        }
    }

    public ProviderPayment capturePayment(ProviderPayment payment, String currency) {
        requireConfigured();
        try {
            client.post()
                    .uri("/payments/{paymentId}/capture", payment.id())
                    .body(Map.of("amount", payment.amount(), "currency", currency))
                    .retrieve()
                    .body(JsonNode.class);
            return fetchPayment(payment.id());
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to capture the Razorpay payment", exception);
        }
    }

    public ProviderRefund refund(String paymentId, BigDecimal amount) {
        requireConfigured();
        try {
            JsonNode response = client.post()
                    .uri("/payments/{paymentId}/refund", paymentId)
                    .body(Map.of("amount", toSubunits(amount)))
                    .retrieve()
                    .body(JsonNode.class);
            if (response == null || response.path("id").asText().isBlank()) {
                throw new IllegalStateException("Razorpay did not return a refund ID");
            }
            return new ProviderRefund(response.path("id").asText(), response.path("status").asText());
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to start the Razorpay refund", exception);
        }
    }

    public ProviderRefund fetchRefund(String refundId) {
        requireConfigured();
        try {
            JsonNode response = client.get().uri("/refunds/{refundId}", refundId).retrieve().body(JsonNode.class);
            if (response == null) throw new IllegalStateException("Razorpay returned an empty refund response");
            return new ProviderRefund(response.path("id").asText(), response.path("status").asText());
        } catch (RestClientException exception) {
            throw new IllegalStateException("Unable to check the Razorpay refund status", exception);
        }
    }

    public boolean verifySignature(String providerOrderId, String paymentId, String signature) {
        requireConfigured();
        if (providerOrderId == null || paymentId == null || signature == null) {
            return false;
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(keySecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal((providerOrderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            byte[] received = HexFormat.of().parseHex(signature);
            return MessageDigest.isEqual(expected, received);
        } catch (Exception exception) {
            return false;
        }
    }

    public long toSubunits(BigDecimal amount) {
        try {
            return amount.movePointRight(2).longValueExact();
        } catch (ArithmeticException exception) {
            throw new IllegalArgumentException("Razorpay amount must have at most two decimal places", exception);
        }
    }

    private void requireConfigured() {
        if (!isConfigured()) {
            throw new IllegalStateException("Razorpay test credentials are not configured. Set RAZORPAY_KEY_ID and RAZORPAY_KEY_SECRET.");
        }
    }

    public record ProviderOrder(String id, long amount, String currency) {}
    public record ProviderPayment(String id, String orderId, long amount, String currency, String status) {}
    public record ProviderRefund(String id, String status) {}
}
