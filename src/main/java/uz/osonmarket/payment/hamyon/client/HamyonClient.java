package uz.osonmarket.payment.hamyon.client;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.UUID;

public final class HamyonClient {

    private static final String BASE_URL = "https://hamyon-api.uz";
    private final ObjectMapper mapper;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    public HamyonClient(ObjectMapper mapper) {
        this.mapper = mapper;
    }

    public JsonNode create(
            String shopId,
            String shopKey,
            BigDecimal amount,
            UUID orderId) {

        if (amount == null || amount.signum() <= 0) {
            throw new IllegalArgumentException("Invalid amount");
        }

        String body = "shop_id=" + encode(shopId)
                + "&shop_key=" + encode(shopKey)
                + "&amount=" + encode(amount.stripTrailingZeros().toPlainString())
                + "&order_id=" + encode(orderId.toString());

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/payment/create"))
                .timeout(Duration.ofSeconds(15))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        return execute(request);
    }

    public JsonNode status(String paymentId) {
        if (paymentId == null || paymentId.isBlank()) {
            throw new IllegalArgumentException("Invalid payment ID");
        }

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(BASE_URL + "/payment/status?payment_id="
                        + encode(paymentId)))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

        return execute(request);
    }

    private JsonNode execute(HttpRequest request) {
        try {
            var response = http.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new IllegalStateException(
                        "Hamyon HTTP " + response.statusCode());
            }

            JsonNode result = mapper.readTree(response.body());

            if (result == null || !result.isObject()) {
                throw new IllegalStateException("Invalid Hamyon response");
            }

            return result;

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Hamyon request interrupted");
        } catch (java.io.IOException ex) {
            throw new IllegalStateException("Hamyon connection failed");
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}