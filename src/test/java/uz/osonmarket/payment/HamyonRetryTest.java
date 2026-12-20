package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import uz.osonmarket.payment.hamyon.model.*;
import uz.osonmarket.payment.hamyon.repository.HamyonPaymentRepository;
import uz.osonmarket.payment.hamyon.service.HamyonRequestService;
import uz.osonmarket.auth.api.AuthException;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class HamyonRetryTest {
    final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    final HamyonPaymentRepository repository = mock(HamyonPaymentRepository.class);
    final HamyonV2OrderGuard guard = mock(HamyonV2OrderGuard.class);
    final HamyonV2ConfigurationService configuration = mock(HamyonV2ConfigurationService.class);
    final UUID owner = UUID.randomUUID(), order = UUID.randomUUID(), key = UUID.randomUUID();

    @Test void sameKeyReturnsHistoricalAttemptWithoutNewProviderRequest() {
        when(configuration.enabled()).thenReturn(true);
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        var old = new HamyonPayment(UUID.randomUUID(), order, owner, key, "test-shop",
                UUID.randomUUID(), new BigDecimal("100.00"), "UZS", 1,
                HamyonPaymentState.CANCELLED, "test-payment", "cancel", null, null,
                true, null, null);
        when(repository.findByIdempotency(order, owner, key)).thenReturn(Optional.of(old));
        var service = new HamyonRequestService(jdbc, repository, guard, configuration);
        assertSame(old, service.request(owner, order, key, null));
        verifyNoInteractions(guard);
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @Test void sameKeyCannotChangeAmount() {
        when(configuration.enabled()).thenReturn(true);
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        var old = new HamyonPayment(UUID.randomUUID(), order, owner, key, "test-shop",
                UUID.randomUUID(), new BigDecimal("100.00"), "UZS", 1,
                HamyonPaymentState.CANCELLED, "test-payment", "cancel", null, null,
                true, null, null);
        when(repository.findByIdempotency(order, owner, key)).thenReturn(Optional.of(old));
        assertThrows(AuthException.class, () -> new HamyonRequestService(jdbc, repository,
                guard, configuration).request(owner, order, key, new BigDecimal("101.00")));
        verifyNoInteractions(guard);
    }

    @Test void retryViewUsesIndependentDatabaseEligibility() {
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        when(jdbc.queryForObject(contains("SELECT EXISTS"), eq(Boolean.class), eq(key)))
                .thenReturn(true, false, null);
        assertTrue(HamyonRetryPolicy.canRestart(jdbc, key));
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, key));
        assertFalse(HamyonRetryPolicy.canRestart(jdbc, key));
    }
    @Test void pendingOrUnknownOrderBlocksNewKey() {
        when(configuration.enabled()).thenReturn(true);
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        when(repository.findByIdempotency(order, owner, key)).thenReturn(Optional.empty());
        when(guard.validate(owner, order, null)).thenReturn(new BigDecimal("100.00"));
        var config = mock(HamyonV2ConfigurationService.Configuration.class);
        when(configuration.load(any())).thenReturn(config);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), any(), any(), any(), any()))
                .thenReturn(false);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq(order))).thenReturn(true);
        assertThrows(AuthException.class, () -> new HamyonRequestService(jdbc, repository,
                guard, configuration).request(owner, order, key, null));
        verify(repository, never()).advanceQueue();
    }

    @Test void migrationGateBlocksRetryWithoutClearingFinancialHold() {
        when(configuration.enabled()).thenReturn(true);
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        when(repository.findByIdempotency(order, owner, key)).thenReturn(Optional.empty());
        when(guard.validate(owner, order, null)).thenReturn(new BigDecimal("100.00"));
        var config = mock(HamyonV2ConfigurationService.Configuration.class);
        when(configuration.load(any())).thenReturn(config);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), any(), any(), any(), any()))
                .thenReturn(false);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq(order))).thenReturn(false);
        when(jdbc.query(contains("SELECT h.amount"), any(org.springframework.jdbc.core.RowMapper.class), eq(order)))
                .thenReturn(java.util.List.of(new BigDecimal("100.00")));
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(false);
        var failure = assertThrows(AuthException.class, () -> new HamyonRequestService(jdbc,
                repository, guard, configuration).request(owner, order, key, null));
        assertNotNull(failure);
        verify(repository, never()).advanceQueue();
        verify(jdbc, never()).update(anyString(), any(Object[].class));
    }

    @SuppressWarnings("unchecked")
    private HamyonRequestService readyRetry(BigDecimal currentAmount) throws Exception {
        when(configuration.enabled()).thenReturn(true);
        when(jdbc.queryForObject(contains("to_regprocedure"), eq(Boolean.class))).thenReturn(true);
        when(repository.findByIdempotency(order, owner, key)).thenReturn(Optional.empty());
        when(guard.validate(owner, order, null)).thenReturn(currentAmount);
        var config = mock(HamyonV2ConfigurationService.Configuration.class);
        when(configuration.load(any())).thenReturn(config);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), any(), any(), any(), any()))
                .thenReturn(false);
        when(jdbc.queryForObject(anyString(), eq(Boolean.class), eq(order))).thenReturn(false);
        when(jdbc.query(contains("SELECT h.amount"), any(org.springframework.jdbc.core.RowMapper.class), eq(order)))
                .thenReturn(java.util.List.of(new BigDecimal("100.00")));
        when(repository.findOwned(any(UUID.class), eq(order), eq(owner))).thenAnswer(call ->
                Optional.of(new HamyonPayment(call.getArgument(0), order, owner, key,
                        "test-shop", UUID.randomUUID(), currentAmount, "UZS", 2,
                        HamyonPaymentState.WAITING, null, null, null, null, false, null, null)));
        var service = new HamyonRequestService(jdbc, repository, guard, configuration);
        return service;
    }

    @Test void newKeyCreatesSeparateWaitingAttemptPreservingOrderAndAmount() throws Exception {
        var result = readyRetry(new BigDecimal("100.00")).request(owner, order, key, null);
        assertNotEquals(key, result.id());
        assertEquals(key, result.idempotencyKey());
        assertEquals(order, result.orderId());
        assertEquals(new BigDecimal("100.00"), result.amount());
        assertEquals(HamyonPaymentState.WAITING, result.state());
        verify(repository).advanceQueue();
        verify(jdbc, never()).update(contains("UPDATE hamyon_v2_payments"), any(Object[].class));
    }

    @Test void changedOrderBalanceCannotChangeRetryAmount() throws Exception {
        var service = readyRetry(new BigDecimal("101.00"));
        assertThrows(AuthException.class, () -> service.request(owner, order, key, null));
        verify(repository, never()).advanceQueue();
    }

}
