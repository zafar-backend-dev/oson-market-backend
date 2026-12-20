package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.*;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.LinkedMultiValueMap;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.payment.hamyon.model.HamyonPayment;
import uz.osonmarket.payment.hamyon.repository.HamyonPaymentRepository;
import uz.osonmarket.payment.hamyon.service.HamyonRequestService;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/** Real PostgreSQL; only provider, configuration and order pricing are mocked.
 * All rows are synthetic, in a newly created per-test schema on the local test DB.
 */
@EnabledIfEnvironmentVariable(named = "HAMYON_RETRY_PG_TEST_PASSWORD", matches = ".+")
class HamyonRetryPostgresTest {
    private static final String MIGRATION =
            "src/main/resources/db/migration/V20270204_1__hamyon_retry_order_fifo.sql";
    private static final String SHOP = "synthetic-retry-shop";
    private static final BigDecimal AMOUNT = new BigDecimal("4000.00");
    private final UUID owner = UUID.randomUUID(), order = UUID.randomUUID();
    private final UUID destination = UUID.randomUUID(), card = UUID.randomUUID();
    private JdbcTemplate admin, jdbc;
    private TransactionTemplate tx;
    private DataSourceTransactionManager manager;
    private String schema;
    private HamyonRequestService requests;
    private HamyonV2ConfigurationService configuration;
    private HamyonApiClient provider;
    private HamyonV2OrderGuard orderGuard;
    private HamyonV2StatusService status;

    @BeforeEach void createSyntheticSchema() throws Exception {
        String password = System.getenv("HAMYON_RETRY_PG_TEST_PASSWORD");
        var adminSource = new DriverManagerDataSource(
                "jdbc:postgresql://127.0.0.1:5432/osonmarket_local_test?connectTimeout=5",
                "postgres", password);
        admin = new JdbcTemplate(adminSource);
        assertEquals("osonmarket_local_test", admin.queryForObject("SELECT current_database()", String.class));
        assertEquals(5432, admin.queryForObject("SELECT inet_server_port()", Integer.class));
        schema = "hamyon_retry_it_" + UUID.randomUUID().toString().replace("-", "");
        admin.execute("CREATE SCHEMA " + schema);
        var source = new DriverManagerDataSource(
                "jdbc:postgresql://127.0.0.1:5432/osonmarket_local_test?connectTimeout=5&currentSchema=" + schema,
                "postgres", password);
        jdbc = new JdbcTemplate(source);
        manager = new DataSourceTransactionManager(source);
        tx = new TransactionTemplate(manager);
        tx.executeWithoutResult(t -> {
            jdbc.execute("CREATE TABLE users (id uuid PRIMARY KEY)");
            jdbc.execute("CREATE TABLE orders (id uuid PRIMARY KEY, reviewer_test_order boolean NOT NULL DEFAULT false)");
            jdbc.execute("CREATE TABLE payments (id uuid PRIMARY KEY, hamyon_attempt_id uuid, order_id uuid, status text)");
            jdbc.execute("CREATE TABLE payment_transactions (id uuid PRIMARY KEY, payment_id uuid, hamyon_attempt_id uuid, "
                    + "kind text, confirmation_source text, amount numeric(19,2), currency text, destination_account_id uuid)");
            jdbc.execute("CREATE TABLE hamyon_payment_attempts (id uuid, order_id uuid, user_id uuid, state text, "
                    + "provider_payment_id text, shop_id text, bank_card_id uuid, destination_account_id uuid, amount numeric(19,2), currency text)");
            jdbc.execute("CREATE TABLE electronic_payment_settings (id integer PRIMARY KEY, active_system text, "
                    + "next_status_http_at timestamptz NOT NULL DEFAULT '-infinity')");
            jdbc.update("INSERT INTO electronic_payment_settings (id,active_system) VALUES (1,'HAMYON_API')");
            try {
                String original = Files.readString(Path.of("src/main/resources/db/manual/20270106_hamyon_v2.sql"));
                // Reuse the exact original constraints; transaction belongs to this fixture.
                jdbc.execute(original.replaceFirst("(?s)^\\s*BEGIN;", "")
                        .replaceFirst("COMMIT;\\s*$", ""));
                jdbc.execute("ALTER TABLE hamyon_v2_payments ADD COLUMN bank_card_id uuid");
                jdbc.execute(Files.readString(Path.of(MIGRATION)));
                jdbc.execute(Files.readString(Path.of(
                        "src/main/resources/db/migration/V20270204_2__hamyon_fifo_hold_reasons.sql")));
            } catch (Exception failure) {
                throw new IllegalStateException("Synthetic migration setup failed", failure);
            }
            jdbc.update("INSERT INTO users VALUES (?)", owner);
            jdbc.update("INSERT INTO orders (id) VALUES (?)", order);
        });
        configuration = mock(HamyonV2ConfigurationService.class);
        var config = mock(HamyonV2ConfigurationService.Configuration.class);
        when(configuration.enabled()).thenReturn(true);
        when(configuration.load(any())).thenReturn(config);
        when(config.shopId()).thenReturn(SHOP);
        when(config.destinationAccountId()).thenReturn(destination);
        when(config.cardId()).thenReturn(card);
        when(config.shopKey()).thenAnswer(call -> new byte[32]);
        var guard = mock(HamyonV2OrderGuard.class);
        orderGuard = guard;
        when(guard.validate(eq(owner), eq(order), any())).thenReturn(AMOUNT);
        requests = new HamyonRequestService(jdbc, new HamyonPaymentRepository(jdbc), guard, configuration);
        provider = mock(HamyonApiClient.class);
        status = new HamyonV2StatusService(jdbc, provider, configuration, manager);
    }

    @AfterEach void removeOnlySyntheticSchema() {
        if (schema != null && admin != null) {
            assertTrue(schema.matches("hamyon_retry_it_[0-9a-f]{32}"));
            admin.execute("DROP SCHEMA " + schema + " CASCADE");
        }
    }

    private UUID seed(String state, UUID orderId, BigDecimal amount) {
        UUID id = UUID.randomUUID();
        tx.executeWithoutResult(t -> {
            jdbc.execute("SELECT pg_advisory_xact_lock(20270107, 541)");
            jdbc.update("INSERT INTO orders (id) VALUES (?) ON CONFLICT DO NOTHING", orderId);
            jdbc.update("""
                    INSERT INTO hamyon_v2_payments
                      (id,order_id,user_id,idempotency_key,shop_id,destination_account_id,bank_card_id,
                       amount,state,provider_payment_id,provider_status,provider_created_at,
                       expires_at,reconciliation_required)
                    VALUES (?,?,?,?,?,?,?,?,?,?,?,clock_timestamp()-interval '30 seconds',
                            clock_timestamp()+interval '3 minutes',?)
                    """, id, orderId, owner, UUID.randomUUID(), SHOP, destination, card, amount, state,
                    "WAITING".equals(state) ? null : "synthetic-" + id,
                    "PAID".equals(state) ? "paid" : "pending", !"WAITING".equals(state));
        });
        return id;
    }

    private UUID cancelled() {
        UUID old = seed("PENDING", order, AMOUNT);
        when(provider.cancel(eq("synthetic-" + old), any(byte[].class)))
                .thenReturn(new HamyonApiClient.CancelResult("synthetic-" + old, "cancel"));
        when(provider.status("synthetic-" + old)).thenReturn(new HamyonApiClient.Status(
                "synthetic-" + old, old.toString(), SHOP, AMOUNT, "cancel", Instant.now().minusSeconds(30), null));
        new HamyonV2CancelService(jdbc, provider, configuration, status, manager).cancel(owner, order, old);
        assertTrue(HamyonRetryPolicy.canRestart(jdbc, old));
        return old;
    }

    private HamyonPayment request(UUID key) {
        return tx.execute(t -> requests.request(owner, order, key, null));
    }

    private String state(UUID id) {
        return jdbc.queryForObject("SELECT state FROM hamyon_v2_payments WHERE id=?", String.class, id);
    }

    @Test void cancellationAllowsWaitingRetryButNeverReleasesFinancialHold() {
        UUID old = cancelled(), key = UUID.randomUUID();
        UUID oldKey = jdbc.queryForObject("SELECT idempotency_key FROM hamyon_v2_payments WHERE id=?", UUID.class, old);
        assertEquals(old, request(oldKey).id());
        HamyonPayment next = request(key);
        assertNotEquals(old, next.id());
        assertEquals(order, next.orderId());
        assertEquals(AMOUNT, next.amount());
        assertEquals(key, next.idempotencyKey());
        assertEquals("WAITING", next.state().name());
        assertEquals(next.id(), request(key).id());
        assertEquals("CANCELLED", state(old));
        assertTrue(jdbc.queryForObject("SELECT reconciliation_required FROM hamyon_v2_payments WHERE id=?", Boolean.class, old));
        assertNotNull(jdbc.queryForObject("SELECT retry_closed_at FROM hamyon_v2_payments WHERE id=?", java.sql.Timestamp.class, old));
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, old));
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM payment_transactions", Integer.class));
        verify(provider, times(1)).cancel(anyString(), any());
    }

    @ParameterizedTest @ValueSource(strings = {"PENDING", "PAID", "UNKNOWN", "EXPIRED", "REVIEW", "CANCELLED"})
    void uncertainOrPaidStateBlocksRetry(String state) {
        UUID old = seed(state, order, AMOUNT);
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, old));
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM hamyon_v2_payments", Integer.class));
    }

    @Test void cancellationTimeoutKeepsHoldAndDoesNotRepeatProviderPost() {
        UUID old = seed("PENDING", order, AMOUNT);
        when(provider.cancel(anyString(), any())).thenThrow(new IllegalStateException("synthetic timeout"));
        var cancel = new HamyonV2CancelService(jdbc, provider, configuration, status, manager);
        assertThrows(AuthException.class, () -> cancel.cancel(owner, order, old));
        assertThrows(AuthException.class, () -> cancel.cancel(owner, order, old));
        assertEquals("REVIEW", state(old));
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, old));
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
        verify(provider, times(1)).cancel(anyString(), any());
    }

    private List<Object> parallelRequests(UUID firstKey, UUID secondKey) throws Exception {
        var pool = Executors.newFixedThreadPool(2);
        var start = new CountDownLatch(1);
        try {
            Callable<Object> first = () -> { start.await(); try { return request(firstKey); } catch (AuthException e) { return e; } };
            Callable<Object> second = () -> { start.await(); try { return request(secondKey); } catch (AuthException e) { return e; } };
            Future<Object> a = pool.submit(first), b = pool.submit(second);
            start.countDown();
            return List.of(a.get(15, TimeUnit.SECONDS), b.get(15, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(5, TimeUnit.SECONDS));
        }
    }

    @Test void parallelDifferentKeysCreateOnlyOneActiveAttempt() throws Exception {
        cancelled();
        var results = parallelRequests(UUID.randomUUID(), UUID.randomUUID());
        assertEquals(1, results.stream().filter(HamyonPayment.class::isInstance).count());
        assertEquals(1, results.stream().filter(AuthException.class::isInstance).count());
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM hamyon_v2_payments WHERE retry_closed_at IS NULL", Integer.class));
    }

    @Test void parallelIdenticalKeysReturnSameAttempt() throws Exception {
        cancelled();
        UUID key = UUID.randomUUID();
        var results = parallelRequests(key, key);
        assertInstanceOf(HamyonPayment.class, results.get(0));
        assertInstanceOf(HamyonPayment.class, results.get(1));
        assertEquals(((HamyonPayment) results.get(0)).id(), ((HamyonPayment) results.get(1)).id());
    }

    @Test void advisoryLockSerializesIndependentPostgresConnections() throws Exception {
        var pool = Executors.newSingleThreadExecutor();
        try {
            tx.executeWithoutResult(t -> {
                jdbc.execute("SELECT pg_advisory_xact_lock(20270107, 541)");
                try {
                    assertFalse(pool.submit(() -> jdbc.queryForObject(
                            "SELECT pg_try_advisory_xact_lock(20270107, 541)", Boolean.class))
                            .get(5, TimeUnit.SECONDS));
                } catch (Exception failure) {
                    throw new IllegalStateException(failure);
                }
            });
            assertTrue(jdbc.queryForObject("SELECT pg_try_advisory_xact_lock(20270107, 541)", Boolean.class));
        } finally {
            pool.shutdownNow();
        }
    }

    @Test void fifoReservesOldestAndAdvancesOnlySafeReservations() {
        UUID first = seed("WAITING", order, AMOUNT);
        UUID second = seed("WAITING", UUID.randomUUID(), AMOUNT);
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()", Integer.class));
        assertEquals("RESERVED", state(first));
        assertEquals("WAITING", state(second));
        tx.executeWithoutResult(t -> {
            jdbc.execute("SELECT pg_advisory_xact_lock(20270107, 541)");
            jdbc.update("UPDATE hamyon_v2_payments SET state='LEFT',reserved_until=NULL WHERE id=?", first);
            jdbc.queryForObject("SELECT advance_hamyon_v2_queue()", Integer.class);
        });
        assertEquals("RESERVED", state(second));
    }

    @Test void amountHoldsProtectDestinationAndShopEvenForAnotherOrder() {
        cancelled();
        UUID next = request(UUID.randomUUID()).id();
        UUID other = seed("WAITING", UUID.randomUUID(), AMOUNT);
        UUID differentAmount = seed("WAITING", UUID.randomUUID(), AMOUNT.add(BigDecimal.ONE));
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()", Integer.class));
        assertEquals("WAITING", state(next));
        assertEquals("WAITING", state(other));
        assertEquals("RESERVED", state(differentAmount));
        assertThrows(DataIntegrityViolationException.class, () -> tx.executeWithoutResult(t ->
                jdbc.update("UPDATE hamyon_v2_payments SET state='RESERVED',reserved_until=clock_timestamp()+interval '2 minutes' WHERE id=?", next)));
    }

    @Test void lateSignedPaidCallbackRemainsOnOriginalAttemptAndBlocksRetry() throws Exception {
        UUID old = cancelled();
        UUID next = request(UUID.randomUUID()).id();
        var settings = mock(ElectronicPaymentSettingsRepository.class);
        var crypto = mock(HamyonShopKeyCrypto.class);
        var setting = new ElectronicPaymentSettings();
        setting.hamyonShopId = SHOP;
        setting.hamyonShopKeyEncrypted = new byte[1];
        when(settings.lockById(anyShort())).thenReturn(Optional.of(setting));
        byte[] syntheticKey = new byte[32];
        when(crypto.decrypt(eq(SHOP), any())).thenAnswer(call -> syntheticKey.clone());
        var form = new LinkedMultiValueMap<String,String>();
        form.add("shop_id", SHOP);
        form.add("payment_id", "synthetic-" + old);
        form.add("order_id", old.toString());
        form.add("amount", AMOUNT.toPlainString());
        form.add("status", "paid");
        var digest = MessageDigest.getInstance("MD5");
        digest.update((SHOP + "synthetic-" + old + AMOUNT.toPlainString()).getBytes(StandardCharsets.UTF_8));
        form.add("sign", HexFormat.of().formatHex(digest.digest(syntheticKey)));
        var webhooks = new HamyonV2WebhookService(jdbc, settings, crypto);
        tx.executeWithoutResult(t -> webhooks.accept(form, true));
        assertEquals("REVIEW", state(old));
        when(provider.status("synthetic-" + old)).thenReturn(new HamyonApiClient.Status(
                "synthetic-" + old, old.toString(), SHOP, AMOUNT, "paid", Instant.now().minusSeconds(30), Instant.now()));
        jdbc.update("UPDATE electronic_payment_settings SET next_status_http_at='-infinity'");
        status.verify(old);
        assertEquals("REVIEW", state(old));
        assertEquals("PAID_AFTER_CANCEL", jdbc.queryForObject(
                "SELECT failure_code FROM hamyon_v2_payments WHERE id=?", String.class, old));
        var lateSettlement = mock(HamyonV2SettlementService.class);
        new HamyonV2Scheduler(jdbc,status,lateSettlement,configuration,manager).tick();
        verifyNoInteractions(lateSettlement);
        assertEquals("WAITING", state(next));
        assertNotNull(jdbc.queryForObject("SELECT retry_closed_at FROM hamyon_v2_payments WHERE id=?", java.sql.Timestamp.class, old));
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, old));
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()", Integer.class));
        assertEquals("WAITING", state(next));
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM payments", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT count(*) FROM payment_transactions", Integer.class));
    }

    @Test void markerCannotBeInjectedOnPendingAttemptAndNullStatusFailsClosed() {
        UUID old = seed("PENDING", order, AMOUNT);
        jdbc.update("UPDATE hamyon_v2_payments SET retry_closed_at=clock_timestamp(),provider_status=NULL WHERE id=?", old);
        assertNull(jdbc.queryForObject("SELECT retry_closed_at FROM hamyon_v2_payments WHERE id=?", java.sql.Timestamp.class, old));
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
    }
    private String queueReason(UUID id) {
        return jdbc.queryForObject("SELECT hamyon_v2_queue_block_reason(?)", String.class, id);
    }

    private void legacy(String state, UUID legacyOrder, BigDecimal amount) {
        jdbc.update("""
                INSERT INTO hamyon_payment_attempts
                  (id,order_id,user_id,state,provider_payment_id,shop_id,bank_card_id,
                   destination_account_id,amount,currency)
                VALUES (?,?,?,?,?,?,?,?,?,'UZS')
                """, UUID.randomUUID(),legacyOrder,owner,state,"synthetic-legacy",
                SHOP,card,destination,amount);
    }

    @Test void cancelled4000RemainsFinanciallyHeldAcrossSchedulerAndCustomerStatus() {
        UUID old = cancelled();
        UUID next = request(UUID.randomUUID()).id();
        clearInvocations(provider);
        var settlement = mock(HamyonV2SettlementService.class);
        new HamyonV2Scheduler(jdbc,status,settlement,configuration,manager).tick();
        assertEquals("WAITING", state(next));
        assertEquals("financialReconciliationRequired", queueReason(next));
        var customer = new HamyonV2CustomerService(jdbc,new HamyonPaymentRepository(jdbc),requests,configuration);
        var view = tx.execute(t -> customer.status(owner,order,next));
        assertEquals("awaitingVerification", view.blockedReason());
        assertEquals("financialReconciliationRequired", view.queueBlockReason());
        assertNull(view.queuePosition());
        assertFalse(view.canPay());
        assertTrue(jdbc.queryForObject("SELECT reconciliation_required FROM hamyon_v2_payments WHERE id=?",Boolean.class,old));
        assertEquals(order, jdbc.queryForObject("SELECT order_id FROM hamyon_v2_payments WHERE id=?",UUID.class,next));
        assertEquals(new BigDecimal("4000.00"), jdbc.queryForObject("SELECT amount FROM hamyon_v2_payments WHERE id=?",BigDecimal.class,next));
        assertThrows(AuthException.class, () -> new HamyonV2CreationService(new HamyonPaymentRepository(jdbc),
                orderGuard,configuration,provider,jdbc,manager).create(owner,order,next));
        verifyNoInteractions(provider,settlement);
    }

    @ParameterizedTest @ValueSource(strings={"UNKNOWN","REVIEW"})
    void legacyUncertaintyBlocksAdmissionAndFifo(String legacyState) {
        legacy(legacyState,order,AMOUNT);
        assertThrows(AuthException.class, () -> request(UUID.randomUUID()));
        UUID waiting = seed("WAITING",order,AMOUNT);
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()",Integer.class));
        assertEquals("WAITING",state(waiting));
        assertEquals("legacyAttemptUnresolved",queueReason(waiting));
        verifyNoInteractions(provider);
    }

    @ParameterizedTest @ValueSource(strings={"UNKNOWN","REVIEW"})
    void legacyChannelHoldAppliesAcrossOrdersButNotUnrelatedAmounts(String legacyState) {
        legacy(legacyState,UUID.randomUUID(),AMOUNT);
        UUID blocked = seed("WAITING",order,AMOUNT);
        UUID unrelated = seed("WAITING",UUID.randomUUID(),AMOUNT.add(BigDecimal.ONE));
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()",Integer.class));
        assertEquals("WAITING",state(blocked));
        assertEquals("legacyAttemptUnresolved",queueReason(blocked));
        assertEquals("RESERVED",state(unrelated));
    }

    @ParameterizedTest @ValueSource(strings={"UNKNOWN","REVIEW"})
    void legacyArrivingAfterReservationBlocksCreateBeforeProviderDispatch(String legacyState) {
        UUID reserved = seed("WAITING",order,AMOUNT);
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()",Integer.class));
        assertEquals("RESERVED",state(reserved));
        legacy(legacyState,order,AMOUNT);
        assertThrows(AuthException.class, () -> new HamyonV2CreationService(new HamyonPaymentRepository(jdbc),
                orderGuard,configuration,provider,jdbc,manager).create(owner,order,reserved));
        assertEquals("RESERVED",state(reserved));
        assertEquals("legacyAttemptUnresolved",queueReason(reserved));
        verifyNoInteractions(provider);
    }

    @Test void matchedImportedLegacyRequiresTheExactExistingLedgerProof() {
        UUID historicalOrder = UUID.randomUUID();
        UUID imported = seed("PAID",historicalOrder,AMOUNT);
        jdbc.update("""
                UPDATE hamyon_v2_payments SET state='CONFIRMED',confirmed_at=clock_timestamp(),
                    provider_paid_at=clock_timestamp(),reconciliation_required=false WHERE id=?
                """,imported);
        jdbc.update("""
                INSERT INTO hamyon_payment_attempts
                  (id,order_id,user_id,state,provider_payment_id,shop_id,bank_card_id,destination_account_id,amount,currency)
                VALUES (?,?,?,'REVIEW',?,?,?,?,?,'UZS')
                """,imported,historicalOrder,owner,"synthetic-"+imported,SHOP,card,destination,AMOUNT);
        UUID payment = UUID.randomUUID(), transaction = UUID.randomUUID();
        jdbc.update("INSERT INTO payments(id,hamyon_attempt_id,order_id,status) VALUES (?,?,?,'APPROVED')",payment,imported,historicalOrder);
        jdbc.update("""
                INSERT INTO payment_transactions(id,payment_id,hamyon_attempt_id,kind,confirmation_source,
                    amount,currency,destination_account_id)
                VALUES (?,?,?,'PAYMENT_CAPTURE','HAMYON_API',?,'UZS',?)
                """,transaction,payment,imported,AMOUNT,destination);
        UUID waiting = seed("WAITING",order,AMOUNT);
        assertNull(queueReason(waiting));
        jdbc.update("UPDATE payment_transactions SET amount=amount+1 WHERE id=?",transaction);
        assertEquals("legacyAttemptUnresolved",queueReason(waiting));
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()",Integer.class));
        assertEquals("WAITING",state(waiting));
        jdbc.update("UPDATE payment_transactions SET amount=? WHERE id=?",AMOUNT,transaction);
        tx.executeWithoutResult(t -> jdbc.queryForObject("SELECT advance_hamyon_v2_queue()",Integer.class));
        assertEquals("RESERVED",state(waiting));
    }


    private UUID expireWaitingAttempt() {
        UUID id = request(UUID.randomUUID()).id();
        assertEquals("WAITING", state(id));

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET created_at=clock_timestamp()-interval '301 seconds'
                WHERE id=?
                """, id);

        var settlement = mock(HamyonV2SettlementService.class);
        new HamyonV2Scheduler(
                jdbc,status,settlement,configuration,manager).tick();

        assertEquals("CANCELLED", state(id));
        assertEquals("WAIT_TIMEOUT", jdbc.queryForObject(
                "SELECT failure_code FROM hamyon_v2_payments WHERE id=?",
                String.class,id));

        return id;
    }

    @Test void waitTimeoutAllowsNewAttemptWithoutReopeningOldOne() {
        cancelled();
        UUID old = expireWaitingAttempt();

        assertTrue(HamyonRetryPolicy.canRestart(jdbc,old));

        UUID oldKey = jdbc.queryForObject(
                "SELECT idempotency_key FROM hamyon_v2_payments WHERE id=?",
                UUID.class,old);

        assertEquals(old,request(oldKey).id());

        UUID newKey = UUID.randomUUID();
        HamyonPayment next = request(newKey);

        assertNotEquals(old,next.id());
        assertEquals(order,next.orderId());
        assertEquals(AMOUNT,next.amount());
        assertEquals(newKey,next.idempotencyKey());
        assertEquals("CANCELLED",state(old));
        assertEquals(next.id(),request(newKey).id());
    }

    @Test void waitTimeoutWithFinancialEvidenceCannotRestart() {
        cancelled();
        UUID old = expireWaitingAttempt();

        jdbc.update("""
                INSERT INTO payments
                    (id,hamyon_attempt_id,order_id,status)
                VALUES (?,?,?,'APPROVED')
                """,UUID.randomUUID(),old,order);

        assertFalse(HamyonRetryPolicy.canRestart(jdbc,old));
    }

    @Test void waitTimeoutRetryNeverReleasesOriginalFinancialHold() {
        UUID original = cancelled();
        UUID expired = expireWaitingAttempt();

        assertTrue(HamyonRetryPolicy.canRestart(jdbc,expired));

        UUID next = request(UUID.randomUUID()).id();

        assertEquals("WAITING",state(next));
        assertEquals("financialReconciliationRequired",queueReason(next));

        assertTrue(jdbc.queryForObject("""
                SELECT reconciliation_required
                FROM hamyon_v2_payments WHERE id=?
                """,Boolean.class,original));

        assertEquals(0,jdbc.queryForObject(
                "SELECT count(*) FROM payment_transactions",
                Integer.class));
    }

    private UUID expireWaitingAttempt() {
        UUID id = request(UUID.randomUUID()).id();
        assertEquals("WAITING", state(id));

        jdbc.update("""
                UPDATE hamyon_v2_payments
                SET created_at=clock_timestamp()-interval '301 seconds'
                WHERE id=?
                """, id);

        var settlement = mock(HamyonV2SettlementService.class);
        new HamyonV2Scheduler(
                jdbc,status,settlement,configuration,manager).tick();

        assertEquals("CANCELLED", state(id));
        assertEquals("WAIT_TIMEOUT", jdbc.queryForObject(
                "SELECT failure_code FROM hamyon_v2_payments WHERE id=?",
                String.class,id));

        return id;
    }

    @Test void waitTimeoutAllowsNewAttemptWithoutReopeningOldOne() {
        cancelled();
        UUID old = expireWaitingAttempt();

        assertTrue(HamyonRetryPolicy.canRestart(jdbc,old));

        UUID oldKey = jdbc.queryForObject(
                "SELECT idempotency_key FROM hamyon_v2_payments WHERE id=?",
                UUID.class,old);

        assertEquals(old,request(oldKey).id());

        UUID newKey = UUID.randomUUID();
        HamyonPayment next = request(newKey);

        assertNotEquals(old,next.id());
        assertEquals(order,next.orderId());
        assertEquals(AMOUNT,next.amount());
        assertEquals(newKey,next.idempotencyKey());
        assertEquals("CANCELLED",state(old));
        assertEquals(next.id(),request(newKey).id());
    }

    @Test void waitTimeoutWithFinancialEvidenceCannotRestart() {
        cancelled();
        UUID old = expireWaitingAttempt();

        jdbc.update("""
                INSERT INTO payments
                    (id,hamyon_attempt_id,order_id,status)
                VALUES (?,?,?,'APPROVED')
                """,UUID.randomUUID(),old,order);

        assertFalse(HamyonRetryPolicy.canRestart(jdbc,old));
    }

    @Test void waitTimeoutRetryNeverReleasesOriginalFinancialHold() {
        UUID original = cancelled();
        UUID expired = expireWaitingAttempt();

        assertTrue(HamyonRetryPolicy.canRestart(jdbc,expired));

        UUID next = request(UUID.randomUUID()).id();

        assertEquals("WAITING",state(next));
        assertEquals("financialReconciliationRequired",queueReason(next));

        assertTrue(jdbc.queryForObject("""
                SELECT reconciliation_required
                FROM hamyon_v2_payments WHERE id=?
                """,Boolean.class,original));

        assertEquals(0,jdbc.queryForObject(
                "SELECT count(*) FROM payment_transactions",
                Integer.class));
    }
}
