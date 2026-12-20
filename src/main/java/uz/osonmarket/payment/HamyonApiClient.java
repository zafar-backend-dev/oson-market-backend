package uz.osonmarket.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.DeserializationFeature;

import java.math.BigDecimal;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import uz.osonmarket.auth.api.AuthException;

@Component
class HamyonApiClient {

    private static final org.slf4j.Logger log =
            org.slf4j.LoggerFactory.getLogger(HamyonApiClient.class);
    private final ObjectMapper json;
    private final URI createUri;
    private final URI base;
    private final Duration timeout;
    private final HttpClient http;
    private boolean outboundEnabled = true;
    private boolean localMock;

    @Value("${app.hamyon-real-enabled:false}")
    private boolean hamyonRealEnabled;
    private final ConcurrentHashMap<UUID, Status> mockPayments = new ConcurrentHashMap<>();

    @Autowired
    HamyonApiClient(ObjectMapper json) {
        this(json, URI.create("https://hamyon-api.uz"), Duration.ofSeconds(25));
    }

    HamyonApiClient(ObjectMapper json, URI base, Duration timeout) {
        this(json, base, timeout,
                HttpClient.newBuilder().connectTimeout(timeout).followRedirects(HttpClient.Redirect.NEVER).build());
    }

    HamyonApiClient(ObjectMapper json, URI base, Duration timeout, HttpClient http) {
        this.json = json;
        this.base = base;
        this.createUri = base.resolve("/payment/create");
        this.timeout = timeout;
        this.http = http;
    }

    @Value("${app.outbound-enabled:true}")
    void configureOutbound(boolean enabled) {
        this.outboundEnabled = enabled;
    }

    @Value("${app.hamyon-local-mock:false}")
    void configureLocalMock(boolean enabled) {
        this.localMock = enabled;
    }

    Created create(String shopId, byte[] shopKey, BigDecimal amount, UUID orderId,
                   String expectedCard, PaymentMethodCode expectedProvider) {
        if (localMock && !outboundEnabled && !hamyonRealEnabled) {
            String paymentId = "local-" + orderId;
            Status fixture = mockPayments.computeIfAbsent(orderId, id ->
                    new Status(paymentId, id.toString(), shopId, amount, "pending", Instant.now(), null));
            Instant expiresAt = fixture.createdAt().plusSeconds(300);
            return new Created(paymentId, expiresAt, 300, expiresAt);
        }
        String form = "shop_id=" + encode(shopId)
                + "&shop_key=" + encode(new String(shopKey, StandardCharsets.UTF_8))
                + "&amount=" + encode(amount.stripTrailingZeros().toPlainString())
                + "&order_id=" + encode(orderId.toString());
        HttpRequest request = HttpRequest.newBuilder(createUri).timeout(timeout)
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(form)).build();

        Instant requestedAt = Instant.now();
        return validate(send(request), orderId, amount, expectedCard, expectedProvider, requestedAt);
    }

    Status status(String paymentId) {
        if (hamyonRealEnabled && paymentId.startsWith("local-")) {
            throw new StatusFailure("statusRejected", -1);
        }
        if (localMock && !outboundEnabled && !hamyonRealEnabled) {
            var fixture = mockPayments.values().stream().filter(row -> row.paymentId().equals(paymentId))
                    .findFirst().orElseThrow(() -> new StatusFailure("statusRejected", -1));
            if (!"pending".equals(fixture.state())
                    || Instant.now().isBefore(
                            fixture.createdAt().plusSeconds(300))) {
                return fixture;
            }
            return new Status(paymentId, fixture.orderId(), fixture.shopId(), fixture.amount(), "cancel",
                    fixture.createdAt(), null);
        }
        var request = HttpRequest.newBuilder(base.resolve("/payment/status?payment_id=" + encode(paymentId)))
                .timeout(timeout).header("Accept", "application/json").GET().build();
        HttpResponse<String> response = send(request);
        int code = response.statusCode();
        if (code == 429) {
            throw new StatusFailure("rateLimited", retryAfter(response.headers().firstValue("Retry-After").orElse("")));
        }
        if (code >= 500) throw new StatusFailure("upstreamUnavailable", 0);
        if (code < 200 || code >= 300) throw new StatusFailure("statusRejected", -1);
        try {
            JsonNode body = read(response);
            String state = requiredText(body, "status");
            if (!state.equals("pending") && !state.equals("paid") && !state.equals("cancel")) {
                throw new StatusFailure("unknownStatus", -1);
            }
            Instant created = parseTime(requiredText(body, "created_at"));
            Instant paid = body.path("paid_at").isMissingNode() || body.path("paid_at").isNull()
                    ? null : parseTime(requiredText(body, "paid_at"));
            if (state.equals("paid") != (paid != null) || paid != null && paid.isBefore(created)) {
                throw new StatusFailure("invalidStatusResponse", -1);
            }
            return new Status(requiredText(body, "payment_id"), requiredText(body, "order_id"),
                    requiredText(body, "shop_id"), new BigDecimal(body.path("amount").asText()), state, created, paid);
        } catch (AuthException | IllegalArgumentException | DateTimeException ignored) {
            throw new StatusFailure("invalidStatusResponse", -1);
        }
    }

    // HAMYON-CANCEL-02: provider cancellation transport.
    // This method never confirms an order or releases a queue.
    CancelResult cancel(String paymentId, byte[] shopKey) {

        if (paymentId == null
                || paymentId.isBlank()
                || paymentId.length() > 128
                || shopKey == null
                || shopKey.length == 0) {
            throw error(HttpStatus.BAD_REQUEST, "invalidResponse");
        }

        if (paymentId.startsWith("local-")) {

            if (localMock && !outboundEnabled && !hamyonRealEnabled) {

                for (var entry : mockPayments.entrySet()) {

                    if (!paymentId.equals(entry.getValue().paymentId())) {
                        continue;
                    }

                    Status result = mockPayments.computeIfPresent(
                            entry.getKey(), (id, current) -> {

                                if ("paid".equals(current.state())
                                        || "cancel".equals(current.state())) {
                                    return current;
                                }

                                return new Status(
                                        current.paymentId(),
                                        current.orderId(),
                                        current.shopId(),
                                        current.amount(),
                                        "cancel",
                                        current.createdAt(),
                                        null);
                            });

                    if (result != null) {
                        return new CancelResult(
                                result.paymentId(),
                                result.state());
                    }
                }
            }

            throw error(HttpStatus.BAD_GATEWAY, "providerRejected");
        }

        String form = "payment_id=" + encode(paymentId)
                + "&shop_key="
                + encode(new String(shopKey, StandardCharsets.UTF_8));

        HttpRequest request = HttpRequest.newBuilder(
                        base.resolve("/payment/cancel"))
                .timeout(timeout)
                .header("Content-Type",
                        "application/x-www-form-urlencoded")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(form))
                .build();

        // No automatic retry after an ambiguous transport failure.
        HttpResponse<String> response = send(request);

        int code = response.statusCode();

        if (code == 401 || code == 403) {
            throw error(
                    HttpStatus.BAD_GATEWAY,
                    "credentialsRejected");
        }

        if (code == 429 || code >= 500) {
            throw error(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "unavailable");
        }

        if (code != 200) {
            throw error(
                    HttpStatus.BAD_GATEWAY,
                    "providerRejected");
        }

        JsonNode body = read(response);

        String returnedId = requiredText(body, "payment_id");
        String state = requiredText(body, "status");

        if (!paymentId.equals(returnedId)) {
            throw error(
                    HttpStatus.BAD_GATEWAY,
                    "invalidResponse");
        }

        if (!"cancel".equals(state) && !"paid".equals(state)) {
            throw error(
                    HttpStatus.BAD_GATEWAY,
                    "invalidResponse");
        }

        if ("cancel".equals(state)
                && (!body.path("ok").isBoolean()
                    || !body.path("ok").asBoolean())) {
            throw error(
                    HttpStatus.BAD_GATEWAY,
                    "invalidResponse");
        }

        return new CancelResult(returnedId, state);
    }

    record CancelResult(String paymentId, String state) {

        boolean cancelled() {
            return "cancel".equals(state);
        }

        boolean paid() {
            return "paid".equals(state);
        }
    }


    private static long retryAfter(String value) {
        try {
            return Math.max(0, Long.parseLong(value.strip()));
        } catch (NumberFormatException ignored) {
            try {
                return Math.max(0, Duration.between(Instant.now(), java.time.ZonedDateTime.parse(value,
                        java.time.format.DateTimeFormatter.RFC_1123_DATE_TIME).toInstant()).getSeconds() + 1);
            } catch (DateTimeException invalid) {
                return 0;
            }
        }
    }

    // HAMYON RECOVERY 1.3: shared bounded DNS lookup.
    private final Object dnsLock = new Object();

    private java.util.concurrent.FutureTask<Boolean> dnsLookup;

    private volatile long dnsCompletedAt;

    private volatile boolean dnsSuccessful;

    private java.util.concurrent.FutureTask<Boolean> sharedDnsLookup() {
        synchronized (dnsLock) {
            long ttl = TimeUnit.SECONDS.toNanos(
                    dnsSuccessful ? 15 : 5);

            if (dnsLookup != null) {
                if (!dnsLookup.isDone()
                        || System.nanoTime() - dnsCompletedAt < ttl) {
                    return dnsLookup;
                }
            }

            dnsLookup = new java.util.concurrent.FutureTask<>(() -> {
                boolean successful = false;

                try {
                    java.net.InetAddress.getAllByName(
                            createUri.getHost());

                    successful = true;
                    return true;

                } catch (java.net.UnknownHostException failure) {
                    log.warn("Hamyon DNS unavailable");
                    return false;

                } finally {
                    dnsSuccessful = successful;
                    dnsCompletedAt = System.nanoTime();
                }
            });

            Thread worker = new Thread(
                    dnsLookup, "hamyon-shared-dns");

            worker.setDaemon(true);
            worker.start();

            return dnsLookup;
        }
    }

    void verifyCreateConnectivity() {
        if (localMock && !outboundEnabled && !hamyonRealEnabled) {
            return;
        }

        if (!outboundEnabled && !hamyonRealEnabled) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        }

        try {
            if (Boolean.TRUE.equals(
                    sharedDnsLookup().get(5, TimeUnit.SECONDS))) {
                return;
            }

        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();

        } catch (TimeoutException failure) {
            log.warn("Hamyon shared DNS timeout");

        } catch (ExecutionException failure) {
            log.warn("Hamyon shared DNS lookup failed");
        }

        throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
    }

    // HAMYON RECOVERY 1.4: transport diagnostics.
    private static String classifyTransportFailure(Throwable failure) {
        Throwable cause = failure;

        for (int depth = 0; cause != null && depth < 16; depth++) {
            if (cause instanceof java.net.UnknownHostException
                    || cause instanceof java.nio.channels.UnresolvedAddressException) {
                return "DNS_FAILURE";
            }

            if (cause instanceof java.net.http.HttpConnectTimeoutException) {
                return "CONNECT_TIMEOUT";
            }

            if (cause instanceof java.net.http.HttpTimeoutException
                    || cause instanceof java.net.SocketTimeoutException
                    || cause instanceof TimeoutException) {
                return "READ_TIMEOUT";
            }

            if (cause instanceof javax.net.ssl.SSLException) {
                return "TLS_FAILURE";
            }

            if (cause instanceof java.net.ConnectException
                    || cause instanceof java.net.NoRouteToHostException
                    || cause instanceof java.net.SocketException) {
                return "CONNECTION_FAILURE";
            }

            if (cause instanceof InterruptedException) {
                return "INTERRUPTED";
            }

            cause = cause.getCause();
        }

        return "TRANSPORT_FAILURE";
    }

    private HttpResponse<String> send(HttpRequest request) {
        if (!outboundEnabled && !hamyonRealEnabled) throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        long started = System.nanoTime();

        log.info("Hamyon HTTP started: method={}, path={}, timeoutMs={}",
                request.method(),
                request.uri().getPath(),
                timeout.toMillis());

        var pending = http.sendAsync(
                request,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        HttpResponse<String> response;
        try {
            response = pending.get(timeout.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException ignored) {
            log.warn("Hamyon HTTP timeout: method={}, path={}, elapsedMs={}",
                    request.method(),
                    request.uri().getPath(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));
            pending.cancel(true);
            throw error(HttpStatus.GATEWAY_TIMEOUT, "timeout");
        } catch (InterruptedException ignored) {
            pending.cancel(true);
            Thread.currentThread().interrupt();
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        } catch (ExecutionException failure) {
            String category = classifyTransportFailure(failure);

            log.warn("Hamyon HTTP failure: method={}, path={}, category={}, elapsedMs={}",
                    request.method(),
                    request.uri().getPath(),
                    category,
                    TimeUnit.NANOSECONDS.toMillis(
                            System.nanoTime() - started));

            if ("CONNECT_TIMEOUT".equals(category)
                    || "READ_TIMEOUT".equals(category)) {
                throw error(HttpStatus.GATEWAY_TIMEOUT, "timeout");
            }
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        }
        log.info("Hamyon HTTP completed: method={}, path={}, status={}, elapsedMs={}",
                request.method(),
                request.uri().getPath(),
                response.statusCode(),
                TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started));

        return response;
    }

    private Created validate(HttpResponse<String> response, UUID orderId, BigDecimal amount,
                             String expectedCard, PaymentMethodCode expectedProvider, Instant requestedAt) {
        int status = response.statusCode();
        if (status == 401 || status == 403) throw error(HttpStatus.BAD_GATEWAY, "credentialsRejected");
        if (status == 409) throw error(HttpStatus.CONFLICT, "amountOccupied");
        if (status >= 500 || status == 429 || status >= 300 && status < 400) {
            throw error(HttpStatus.SERVICE_UNAVAILABLE, "unavailable");
        }

        JsonNode body = read(response);
        String providerError = body.path("code").asText(body.path("error").asText(""));
        switch (providerError) {
            case "invalid_shop_id", "invalid_shop_key", "shop_not_found", "unauthorized" ->
                    throw error(HttpStatus.BAD_GATEWAY, "credentialsRejected");
            case "amount_conflict", "duplicate_amount", "amount_already_exists" ->
                    throw error(HttpStatus.CONFLICT, "amountOccupied");
            default -> {
            }
        }
        if (status < 200 || status >= 300 || "error".equals(body.path("status").asText())
                || body.path("success").isBoolean() && !body.path("success").asBoolean()) {
            throw error(HttpStatus.BAD_GATEWAY, "providerRejected");
        }

        String paymentId = requiredText(body, "payment_id");
        if (paymentId.length() > 128 || !orderId.toString().equals(requiredText(body, "order_id"))) {
            throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
        }
        try {
            if (amount.compareTo(new BigDecimal(body.path("amount").asText())) != 0) {
                throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
            }
            Instant expiry = parseTime(requiredText(body, "expire_at"));
            int expiresIn = Integer.parseInt(body.path("expires_in").asText());
            Instant relativeDeadline = requestedAt.plusSeconds(expiresIn);
            Instant effectiveDeadline = expiry.isBefore(relativeDeadline) ? expiry : relativeDeadline;
            JsonNode message = body.path("message");
            if (expiresIn <= 0 || !effectiveDeadline.isAfter(Instant.now())
                    || (!message.isMissingNode() && !message.isNull() && !message.isTextual())) {
                throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
            }
            String card = requiredText(body, "card").replace(" ", "").replace("-", "");
            if (!expectedCard.equals(card) || !expectedProvider.name().equalsIgnoreCase(requiredText(body, "provider"))) {
                throw error(HttpStatus.BAD_GATEWAY, "destinationMismatch");
            }
            return new Created(paymentId, expiry, expiresIn, effectiveDeadline);
        } catch (NumberFormatException | DateTimeException ignored) {
            throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
        }
    }

    private JsonNode read(HttpResponse<String> response) {
        try {
            JsonNode body = json.reader().with(DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS).readTree(response.body());
            if (body != null && body.isObject()) return body;
        } catch (com.fasterxml.jackson.core.JsonProcessingException ignored) {
            // Provider payloads must not surface in exceptions.
        }
        throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
    }

    private static Instant parseTime(String value) {
        return value.matches("[0-9]{1,10}") ? Instant.ofEpochSecond(Long.parseLong(value)) : Instant.parse(value);
    }

    private static String requiredText(JsonNode body, String key) {
        JsonNode field = body.path(key);
        if ((!field.isTextual() && !field.isIntegralNumber()) || field.asText().isBlank()) {
            throw error(HttpStatus.BAD_GATEWAY, "invalidResponse");
        }
        return field.asText();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    static AuthException error(HttpStatus status, String code) {
        return new AuthException(status, "payment.hamyon.create." + code);
    }

    record Created(String paymentId, Instant providerExpiry, int expiresIn, Instant expiresAt) {
    }

    record Status(String paymentId, String orderId, String shopId, BigDecimal amount,
                  String state, Instant createdAt, Instant paidAt) {
    }

    static final class StatusFailure extends RuntimeException {
        private final long retryAfterSeconds;

        StatusFailure(String code, long retryAfterSeconds) {
            super(code);
            this.retryAfterSeconds = retryAfterSeconds;
        }

        long retryAfterSeconds() {
            return retryAfterSeconds;
        }
    }
}
