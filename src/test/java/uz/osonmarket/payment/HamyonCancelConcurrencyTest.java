package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.ReentrantLock;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;

import uz.osonmarket.auth.api.AuthException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class HamyonCancelConcurrencyTest {

    private static final UUID OWNER = UUID.randomUUID();
    private static final UUID ORDER = UUID.randomUUID();
    private static final UUID ATTEMPT = UUID.randomUUID();

    private static final String PAYMENT = "test-provider-payment";
    private static final String SHOP = "test-shop";
    private static final BigDecimal AMOUNT =
            new BigDecimal("100000.00");

    private static final class Fixture {

        final JdbcTemplate jdbc = mock(JdbcTemplate.class);

        final HamyonApiClient client =
                mock(HamyonApiClient.class);

        final HamyonV2ConfigurationService configuration =
                mock(HamyonV2ConfigurationService.class);

        final HamyonV2ConfigurationService.Configuration config =
                mock(HamyonV2ConfigurationService.Configuration.class);

        final HamyonV2StatusService status =
                mock(HamyonV2StatusService.class);

        final PlatformTransactionManager manager =
                mock(PlatformTransactionManager.class);

        final AtomicReference<String> state =
                new AtomicReference<>("PENDING");

        final ReentrantLock lock = new ReentrantLock();

        final HamyonV2CancelService service;

        @SuppressWarnings({"unchecked", "rawtypes"})
        Fixture() throws Exception {

            when(configuration.enabled()).thenReturn(true);

            when(configuration.load(AMOUNT)).thenReturn(config);

            when(config.shopId()).thenReturn(SHOP);

            when(config.shopKey()).thenReturn(new byte[32]);

            when(manager.getTransaction(
                    any(TransactionDefinition.class)))
                    .thenAnswer(invocation -> {
                        lock.lock();
                        return mock(TransactionStatus.class);
                    });

            doAnswer(invocation -> {
                lock.unlock();
                return null;
            }).when(manager).commit(any(TransactionStatus.class));

            doAnswer(invocation -> {
                lock.unlock();
                return null;
            }).when(manager).rollback(any(TransactionStatus.class));

            when(jdbc.query(
                    anyString(),
                    any(RowMapper.class),
                    eq(ATTEMPT),
                    eq(OWNER),
                    eq(ORDER)))
                    .thenAnswer(invocation -> {

                        ResultSet rs = mock(ResultSet.class);

                        when(rs.getString("state"))
                                .thenReturn(state.get());

                        when(rs.getString("provider_payment_id"))
                                .thenReturn(PAYMENT);

                        when(rs.getString("provider_status"))
                                .thenReturn("pending");

                        when(rs.getString("shop_id"))
                                .thenReturn(SHOP);

                        when(rs.getBigDecimal("amount"))
                                .thenReturn(AMOUNT);

                        RowMapper mapper = invocation.getArgument(1);

                        return List.of(mapper.mapRow(rs, 0));
                    });

            when(jdbc.update(
                    contains("MERCHANT_CANCEL_REQUESTED"),
                    eq(ATTEMPT),
                    eq(OWNER),
                    eq(ORDER),
                    eq(PAYMENT),
                    eq(ATTEMPT)))
                    .thenAnswer(invocation ->
                            state.compareAndSet("PENDING", "REVIEW")
                                    ? 1 : 0);

            when(jdbc.queryForObject(
                    anyString(),
                    eq(String.class),
                    eq(ATTEMPT),
                    eq(OWNER),
                    eq(ORDER)))
                    .thenAnswer(invocation -> state.get());

            doAnswer(invocation -> {
                state.set("CANCELLED");
                return null;
            }).when(status).verify(ATTEMPT);

            when(jdbc.queryForObject(contains("SELECT EXISTS"), eq(Boolean.class), eq(ATTEMPT)))
                    .thenAnswer(invocation -> "CANCELLED".equals(state.get()));

            when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class)))
                    .thenReturn(true);
            service = new HamyonV2CancelService(
                    jdbc, client, configuration, status, manager);
        }
    }

    @Test
    void simultaneousCancellationCallsProviderOnlyOnce()
            throws Exception {

        Fixture f = new Fixture();

        CountDownLatch providerEntered = new CountDownLatch(1);
        CountDownLatch providerRelease = new CountDownLatch(1);

        when(f.client.cancel(eq(PAYMENT), any(byte[].class)))
                .thenAnswer(invocation -> {

                    providerEntered.countDown();

                    if (!providerRelease.await(10, TimeUnit.SECONDS)) {
                        throw new IllegalStateException("Test timeout");
                    }

                    return new HamyonApiClient.CancelResult(
                            PAYMENT, "cancel");
                });

        ExecutorService executor = Executors.newFixedThreadPool(2);

        try {

            Future<?> first = executor.submit(() ->
                    f.service.cancel(OWNER, ORDER, ATTEMPT));

            assertTrue(providerEntered.await(5, TimeUnit.SECONDS));

            assertEquals("REVIEW", f.state.get());

            Future<?> second = executor.submit(() ->
                    assertThrows(AuthException.class, () ->
                            f.service.cancel(OWNER, ORDER, ATTEMPT)));

            second.get(5, TimeUnit.SECONDS);

            providerRelease.countDown();

            first.get(5, TimeUnit.SECONDS);

            assertEquals("CANCELLED", f.state.get());

            verify(f.client, times(1))
                    .cancel(eq(PAYMENT), any(byte[].class));

            verify(f.status, times(1)).verify(ATTEMPT);

            verify(f.jdbc, times(2)).execute(
                    "SELECT pg_advisory_xact_lock(20270107, 541)");

        } finally {
            providerRelease.countDown();
            executor.shutdownNow();
            assertTrue(executor.awaitTermination(
                    10, TimeUnit.SECONDS));
        }
    }

    @Test
    void repeatedCancellationAfterCancelledIsNoOp()
            throws Exception {

        Fixture f = new Fixture();

        f.state.set("CANCELLED");

        f.service.cancel(OWNER, ORDER, ATTEMPT);
        f.service.cancel(OWNER, ORDER, ATTEMPT);

        verifyNoInteractions(f.client, f.status);

        verify(f.configuration, never()).load(any());

        assertEquals("CANCELLED", f.state.get());
    }

    @Test
    void paidAttemptCannotBeCancelled()
            throws Exception {

        Fixture f = new Fixture();

        f.state.set("PAID");

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        verifyNoInteractions(f.client, f.status);

        assertEquals("PAID", f.state.get());
    }

    @Test
    void confirmedAttemptCannotBeCancelled()
            throws Exception {

        Fixture f = new Fixture();

        f.state.set("CONFIRMED");

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        verifyNoInteractions(f.client, f.status);

        assertEquals("CONFIRMED", f.state.get());
    }

    @Test
    void uncertainProviderResponsePreventsSecondCancellation()
            throws Exception {

        Fixture f = new Fixture();

        when(f.client.cancel(eq(PAYMENT), any(byte[].class)))
                .thenThrow(new IllegalStateException(
                        "Simulated network failure"));

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        assertEquals("REVIEW", f.state.get());

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        verify(f.client, times(1))
                .cancel(eq(PAYMENT), any(byte[].class));

        verifyNoInteractions(f.status);

        verify(f.jdbc).update(
                contains("SELECT id, ?, state, state"),
                eq("MERCHANT_CANCEL_UNCERTAIN"),
                eq(ATTEMPT));
    }

    @Test
    void disabledConfigurationPreventsProviderCall()
            throws Exception {

        Fixture f = new Fixture();

        when(f.configuration.enabled()).thenReturn(false);

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        verifyNoInteractions(f.jdbc, f.client, f.status);
    }

    @Test
    void providerPaidResponseCannotReturnCancellationSuccess()
            throws Exception {

        Fixture f = new Fixture();

        when(f.client.cancel(eq(PAYMENT), any(byte[].class)))
                .thenReturn(new HamyonApiClient.CancelResult(
                        PAYMENT, "paid"));

        doAnswer(invocation -> {
            f.state.set("PAID");
            return null;
        }).when(f.status).verify(ATTEMPT);

        assertThrows(AuthException.class, () ->
                f.service.cancel(OWNER, ORDER, ATTEMPT));

        assertEquals("PAID", f.state.get());

        verify(f.client, times(1))
                .cancel(eq(PAYMENT), any(byte[].class));

        verify(f.status).verify(ATTEMPT);
    }
}