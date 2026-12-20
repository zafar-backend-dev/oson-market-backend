package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HamyonCancelSafetyTest {

    @Test
    void cancelledResponseIsNotPaid() {
        var result = new HamyonApiClient.CancelResult(
                "test-payment", "cancel");

        assertTrue(result.cancelled());
        assertFalse(result.paid());
    }

    @Test
    void paidResponseIsNotCancelled() {
        var result = new HamyonApiClient.CancelResult(
                "test-payment", "paid");

        assertTrue(result.paid());
        assertFalse(result.cancelled());
    }

    @Test
    void pendingResponseIsNotTerminalSuccess() {
        var result = new HamyonApiClient.CancelResult(
                "test-payment", "pending");

        assertFalse(result.paid());
        assertFalse(result.cancelled());
    }

    @Test
    void disabledConfigurationBlocksAdminRecheck() {

        var jdbc = mock(JdbcTemplate.class);

        var configuration =
                mock(HamyonV2ConfigurationService.class);

        when(configuration.enabled()).thenReturn(false);

        var controller =
                new AdminHamyonV2ReconciliationController(
                        jdbc, configuration);

        var error = assertThrows(
                org.springframework.web.server
                        .ResponseStatusException.class,
                () -> controller.recheck(UUID.randomUUID()));

        assertEquals(503, error.getStatusCode().value());

        verifyNoInteractions(jdbc);
    }

    @Test
    void verifiedProviderPaymentPreservesOriginalAmount() {

        var amount = new BigDecimal("150000.00");

        var payment =
                new HamyonV2SettlementGuard.VerifiedPayment(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "test-shop",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "test-payment",
                        amount,
                        "UZS",
                        Instant.now());

        assertEquals(amount, payment.amount());
        assertEquals("UZS", payment.currency());
    }

    @Test
    void independentAttributionGuardRemainsFailClosed()
            throws Exception {

        var method = HamyonV2SettlementService.class
                .getDeclaredMethod(
                        "hasIndependentBankAttribution",
                        HamyonV2SettlementGuard
                                .VerifiedPayment.class);

        method.setAccessible(true);

        var service = mock(
                HamyonV2SettlementService.class,
                CALLS_REAL_METHODS);

        var payment =
                new HamyonV2SettlementGuard.VerifiedPayment(
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "test-shop",
                        UUID.randomUUID(),
                        UUID.randomUUID(),
                        "test-payment",
                        new BigDecimal("150000.00"),
                        "UZS",
                        Instant.now());

        assertEquals(false, method.invoke(service, payment));
    }
}