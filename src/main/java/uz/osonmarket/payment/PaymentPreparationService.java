package uz.osonmarket.payment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Isolation;
import uz.osonmarket.order.OrderOperationsService.OrderChangedEvent;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import org.hibernate.Hibernate;
import org.hibernate.proxy.HibernateProxy;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

@Service
public class PaymentPreparationService {
    private static final UUID TEST_CARD_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private final JdbcTemplate jdbc;
    private final OrderPaymentTermsRepository terms;
    private final PaymentRepository payments;
    private final PaymentMethodRepository methods;
    private final PaymentBankCardRepository cards;
    private final BankCardCrypto crypto;
    private final ApplicationEventPublisher events;
    private final uz.osonmarket.chat.OrderChatNotices chat;

    public PaymentPreparationService(JdbcTemplate jdbc, OrderPaymentTermsRepository terms,
                                     PaymentRepository payments, PaymentMethodRepository methods,
                                     PaymentBankCardRepository cards, BankCardCrypto crypto,
                                     ApplicationEventPublisher events, uz.osonmarket.chat.OrderChatNotices chat) {
        this.jdbc = jdbc;
        this.terms = terms;
        this.payments = payments;
        this.methods = methods;
        this.cards = cards;
        this.crypto = crypto;
        this.events = events;
        this.chat = chat;
    }

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public PaymentPreparationDto.Options options(UUID owner, UUID orderId, Locale locale) {
        Order order = ownedOrder(owner, orderId, false);
        PaymentPreparationDto.Balance balance = balance(order, terms.findById(orderId).orElse(null));
        BigDecimal pending = pendingAmount(orderId).setScale(2);
        BigDecimal available = payable(order) ? balance.remaining().subtract(pending).max(BigDecimal.ZERO).setScale(2) : BigDecimal.ZERO.setScale(2);
        ElectronicPaymentSystem activeSystem = ElectronicPaymentSystem.valueOf(activeElectronicSystem(false));
        var options = order.reviewerTestOrder()
                ? payable(order) && available.signum() > 0
                    ? List.of(testOption(locale, balance.currency(), available))
                    : List.<PaymentPreparationDto.Option>of()
                : payable(order) && available.signum() > 0 && activeSystem == ElectronicPaymentSystem.SCREENSHOT
                ? cards.findAvailableCardOptions(balance.currency(), available).stream()
                        .map(card -> option(card, locale, card.details, card.bankName, card.cardLabel)).toList()
                : java.util.List.<PaymentPreparationDto.Option>of();
        var drafts = payable(order) && balance.remaining().signum() > 0
                ? (order.reviewerTestOrder()
                    ? payments.findTop20ByOrderTerms_OrderIdAndStatusOrderByPreparedAtDescIdDesc(orderId, PaymentStatus.DRAFT)
                    : payments.findTop20ByOrderTerms_OrderIdAndStatusAndBankCardIsNotNullOrderByPreparedAtDescIdDesc(
                            orderId, PaymentStatus.DRAFT)).stream()
                        .filter(draft -> draft.paymentMethodCode != PaymentMethodCode.TEST
                                || !testApproved(draft.id))
                        .map(draft -> {
                            if (draft.paymentMethodCode == PaymentMethodCode.TEST) {
                                return new PaymentPreparationDto.Draft(draft.id, draft.idempotencyKey,
                                        TEST_CARD_ID, PaymentMethodCode.TEST, "TEST", "Sinov usuli",
                                        draft.requestedAmount);
                            }
                            var card = Hibernate.unproxy(draft.bankCard, PaymentBankCard.class);
                            return new PaymentPreparationDto.Draft(draft.id, draft.idempotencyKey, card.id,
                                    draft.paymentMethodCode, draft.cardBankName == null ? card.bankName : draft.cardBankName,
                                    "•••• " + card.panLast4, draft.requestedAmount);
                        }).toList()
                : java.util.List.<PaymentPreparationDto.Draft>of();
        return new PaymentPreparationDto.Options(balance, options, drafts, pending, applications(orderId), available,
                !order.reviewerTestOrder() && available.signum() > 0 && cashEnabled(), activeSystem,
                !order.reviewerTestOrder() && activeSystem == ElectronicPaymentSystem.HAMYON_API
                        && available.signum() > 0 && "UZS".equals(balance.currency()));
    }

    private List<PaymentPreparationDto.Application> applications(UUID orderId) {
        var history = new HashMap<UUID, List<PaymentPreparationDto.StatusChange>>();
        jdbc.query("""
                SELECT h.payment_id, h.new_status, h.created_at
                FROM payment_status_history h JOIN payments p ON p.id = h.payment_id
                WHERE p.order_id = ? ORDER BY h.created_at, h.id
                """, rs -> {
            history.computeIfAbsent(rs.getObject("payment_id", UUID.class), ignored -> new ArrayList<>())
                    .add(new PaymentPreparationDto.StatusChange(PaymentStatus.valueOf(rs.getString("new_status")),
                            rs.getTimestamp("created_at").toInstant()));
        }, orderId);
        return jdbc.query("""
                SELECT id, payment_method_code, currency, status, requested_amount,
                       COALESCE(prepared_at, submitted_at, reviewed_at) AS created_at,
                       CASE WHEN status = 'REJECTED' THEN decision_note END AS rejection_reason, prepared_at
                FROM payments WHERE order_id = ? ORDER BY created_at DESC NULLS LAST, id DESC
                """, (rs, row) -> {
            UUID id = rs.getObject("id", UUID.class);
            var changes = history.getOrDefault(id, new ArrayList<>());
            var prepared = rs.getTimestamp("prepared_at");
            if (prepared != null && (changes.isEmpty() || changes.get(0).status() != PaymentStatus.DRAFT)) {
                changes.add(0, new PaymentPreparationDto.StatusChange(PaymentStatus.DRAFT, prepared.toInstant()));
            }
            var created = rs.getTimestamp("created_at");
            return new PaymentPreparationDto.Application(id, PaymentMethodCode.valueOf(rs.getString("payment_method_code")),
                    rs.getString("currency"),
                    testApproved(id) ? PaymentStatus.APPROVED
                            : PaymentStatus.valueOf(rs.getString("status")),
                    rs.getBigDecimal("requested_amount"),
                    created == null ? null : created.toInstant(), rs.getString("rejection_reason"), List.copyOf(changes));
        }, orderId);
    }

    @Transactional
    public PaymentPreparationDto.Instructions prepare(UUID owner, UUID orderId, UUID key,
            PaymentPreparationDto.Prepare input, Locale locale) {
        Order order = ownedOrder(owner, orderId, true);
        if (!payable(order)) throw error(HttpStatus.CONFLICT, "unavailable");
        var existingTerms = terms.findById(orderId).orElse(null);
        var balance = balance(order, existingTerms);
        if (balance.remaining().signum() == 0) throw error(HttpStatus.CONFLICT, "paid");

        var prior = payments.findByOrderTerms_OrderIdAndIdempotencyKey(orderId, key).orElse(null);
        BigDecimal limit = prior == null ? balance.remaining().subtract(pendingAmount(orderId)) : balance.remaining();
        BigDecimal amount = input.amount() == null
                ? (prior == null ? limit : prior.requestedAmount)
                : input.amount();
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2 || amount.compareTo(limit) > 0) {
            throw error(HttpStatus.BAD_REQUEST, "amount");
        }
        if (prior != null && (prior.status != PaymentStatus.DRAFT
                || !Objects.equals(input.cardId(),
                        prior.paymentMethodCode == PaymentMethodCode.TEST
                                ? TEST_CARD_ID : cardId(prior.bankCard))
                || prior.requestedAmount.compareTo(amount) != 0)) {
            throw error(HttpStatus.CONFLICT, "idempotency");
        }

        if (order.reviewerTestOrder()) {
            if (!TEST_CARD_ID.equals(input.cardId()) || (prior != null && prior.paymentMethodCode != PaymentMethodCode.TEST)) {
                throw error(HttpStatus.CONFLICT, "testMethodOnly");
            }
            Payment draft = prior;
            if (draft == null) {
                existingTerms = lockTerms(order, existingTerms);
                draft = new Payment();
                draft.orderTerms = existingTerms;
                draft.paymentMethod = methods.lockByCode(PaymentMethodCode.TEST)
                        .orElseThrow(() -> error(HttpStatus.CONFLICT, "testMethodUnavailable"));
                draft.paymentMethodCode = PaymentMethodCode.TEST;
                draft.requestedAmount = amount;
                draft.currency = balance.currency();
                draft.status = PaymentStatus.DRAFT;
                draft.idempotencyKey = key;
                draft.preparedAt = Instant.now();
                draft = payments.saveAndFlush(draft);
                events.publishEvent(new OrderChangedEvent(owner, orderId));
            }
            return new PaymentPreparationDto.Instructions(draft.id, draft.status, balance, amount.setScale(2),
                    testOption(locale, balance.currency(), amount), null, null,
                    "ru".equals(locale.getLanguage())
                            ? "Это безопасный тестовый платеж. Не переводите деньги."
                            : "Bu xavfsiz sinov to‘lovi. Hech qanday pul o‘tkazmang.");
        }

        if (prior == null && !screenshotActive(true)) {
            throw error(HttpStatus.CONFLICT, "unavailable");
        }
        PaymentBankCard card = availableCard(input.cardId(), prior);
        var method = Hibernate.unproxy(card.paymentMethod, PaymentMethod.class);
        BankCardDetails details = prior == null ? card.details : prior.cardDetails;
        if (prior == null && (details == null || !details.complete() || !balance.currency().equals(details.currency))) {
            throw error(HttpStatus.CONFLICT, "card");
        }
        if (details != null && !details.allows(amount)) throw error(HttpStatus.BAD_REQUEST, "cardLimits");
        String number = crypto.decrypt(card);

        Payment draft = prior;
        if (draft == null) {
            existingTerms = lockTerms(order, existingTerms);
            draft = new Payment();
            draft.orderTerms = existingTerms;
            draft.paymentMethod = method;
            draft.paymentMethodCode = method.code;
            draft.electronicSystem = ElectronicPaymentSystem.SCREENSHOT;
            draft.bankCard = card;
            draft.destinationAccountId = card.destinationAccountId;
            draft.requestedAmount = amount;
            draft.currency = balance.currency();
            draft.status = PaymentStatus.DRAFT;
            draft.idempotencyKey = key;
            draft.preparedAt = Instant.now();
            draft.cardDetails = details.snapshot();
            draft.cardBankName = card.bankName;
            draft.cardLabelSnapshot = card.cardLabel;
            draft = payments.saveAndFlush(draft);
            events.publishEvent(new OrderChangedEvent(owner, orderId));
        }
        String instruction = details == null ? null : "ru".equals(locale.getLanguage())
                ? details.instructionRu : details.instructionUz;
        return new PaymentPreparationDto.Instructions(draft.id, draft.status, balance, amount.setScale(2),
                option(card, locale, details, draft.cardBankName == null ? card.bankName : draft.cardBankName,
                        draft.cardLabelSnapshot == null ? card.cardLabel : draft.cardLabelSnapshot),
                number, details == null ? null : details.holderName, instruction);
    }

    void checkSubmission(Order order, Payment payment) {
        if (!payable(order)) throw error(HttpStatus.CONFLICT, "unavailable");
        var locked = Hibernate.unproxy(payment.orderTerms, OrderPaymentTerms.class);
        var balance = balance(order, locked);
        if (!balance.currency().equals(payment.currency)) throw error(HttpStatus.CONFLICT, "total");
        BigDecimal pending = pendingAmount(order.id());
        if (payment.requestedAmount.signum() <= 0
                || payment.requestedAmount.compareTo(balance.remaining().subtract(pending)) > 0) {
            throw error(HttpStatus.CONFLICT, "amount");
        }
        if (payment.cardDetails != null && (!balance.currency().equals(payment.cardDetails.currency)
                || !payment.cardDetails.allows(payment.requestedAmount))) {
            throw error(HttpStatus.CONFLICT, "cardLimits");
        }
        if (order.reviewerTestOrder()) {
            if (payment.paymentMethodCode != PaymentMethodCode.TEST) throw error(HttpStatus.CONFLICT, "testMethodOnly");
            return;
        }
        if (payment.paymentMethodCode == PaymentMethodCode.TEST) throw error(HttpStatus.CONFLICT, "testMethodOnly");
        availableCard(cardId(payment.bankCard), payment);
    }

    private boolean testApproved(UUID paymentId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM reviewer_test_events " +
                "WHERE payment_id = ? AND event_type = 'PAYMENT_APPROVED')",
                Boolean.class, paymentId));
    }

    BigDecimal pendingAmount(UUID orderId) {
        return jdbc.queryForObject("""
                SELECT COALESCE(SUM(requested_amount), 0) FROM payments
                WHERE order_id = ? AND status IN ('SUBMITTED', 'UNDER_REVIEW')
                """, BigDecimal.class, orderId);
    }

    private PaymentBankCard availableCard(UUID id, Payment existing) {
        if (id == null) throw error(HttpStatus.CONFLICT, "card");
        PaymentBankCard card = Hibernate.unproxy(cards.lockById(id)
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "card")), PaymentBankCard.class);
        var method = Hibernate.unproxy(card.paymentMethod, PaymentMethod.class);
        if (card.retiredAt != null && existing != null && existing.preparedAt != null
                && !existing.preparedAt.isAfter(card.retiredAt) && method.code != PaymentMethodCode.CASH) {
            return card;
        }
        boolean enabledForNewPayment = existing != null || Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT is_enabled FROM payment_methods WHERE id = ? FOR SHARE", Boolean.class, method.id));
        if (!card.active || card.retiredAt != null || !enabledForNewPayment || method.code == PaymentMethodCode.CASH) {
            throw error(HttpStatus.CONFLICT, "card");
        }
        return card;
    }

    Order ownedOrder(UUID owner, UUID orderId, boolean lock) {
        // The same order row is locked by order cancellation and fulfillment changes.
        String query = """
                SELECT o.id, o.grand_total, o.currency_code, o.status, (o.paid_at IS NOT NULL) AS paid,
                       o.reviewer_test_order,
                       EXISTS (SELECT 1 FROM payments p WHERE p.order_id = o.id AND p.payment_method_code = 'CASH') AS cash
                FROM orders o JOIN users u ON u.id = o.user_id
                WHERE o.id = ? AND o.user_id = ? AND u.role IN ('USER', 'ADMIN')
                """;
        return jdbc.query(lock ? query + " FOR UPDATE OF o" : query, (rs, row) ->
                new Order(rs.getObject("id", UUID.class), rs.getBigDecimal("grand_total"),
                        rs.getString("currency_code"), rs.getString("status"), rs.getBoolean("paid"),
                        rs.getBoolean("cash"), rs.getBoolean("reviewer_test_order")),
                orderId, owner).stream().findFirst()
                .orElseThrow(() -> error(HttpStatus.NOT_FOUND, "order"));
    }

    PaymentPreparationDto.Balance balance(Order order, OrderPaymentTerms locked) {
        if (order.total() == null || order.total().signum() < 0 || order.currency() == null
                || (locked != null && (locked.amountDue.compareTo(order.total()) != 0
                || !locked.currency.equals(order.currency())))) {
            throw error(HttpStatus.CONFLICT, "total");
        }
        if (order.reviewerTestOrder()) {
            return jdbc.queryForObject("""
                    SELECT
                        COALESCE(SUM(amount) FILTER (
                            WHERE event_type = 'PAYMENT_APPROVED'
                        ), 0),
                        COALESCE(SUM(amount) FILTER (
                            WHERE event_type = 'REFUND_CONFIRMED'
                        ), 0)
                    FROM reviewer_test_events
                    WHERE order_id = ?
                    """, (rs, row) -> balanceValues(
                        order, rs.getBigDecimal(1),
                        rs.getBigDecimal(2)), order.id());
        }

        var rows = jdbc.query("SELECT captured, refunded FROM order_ledger_totals WHERE order_id = ?",
                (rs, row) -> balanceValues(order, rs.getBigDecimal(1), rs.getBigDecimal(2)), order.id());
        return rows.isEmpty() ? balanceValues(order, null, BigDecimal.ZERO) : rows.get(0);
    }

    private static PaymentPreparationDto.Balance balanceValues(Order order, BigDecimal captured, BigDecimal refunded) {
        boolean legacyPaid = captured == null && (order.paid() || "NEW_PAID".equals(order.status()));
        BigDecimal gross = (captured == null ? BigDecimal.ZERO : captured).setScale(2);
        BigDecimal net = gross.subtract(refunded).max(BigDecimal.ZERO).setScale(2);
        BigDecimal remaining = legacyPaid ? BigDecimal.ZERO : order.total().subtract(net).max(BigDecimal.ZERO);
        return new PaymentPreparationDto.Balance(order.currency(), order.total().setScale(2), legacyPaid ? null : gross,
                remaining.setScale(2), refunded.setScale(2), legacyPaid ? null : net);
    }

    OrderPaymentTerms lockTerms(Order order, OrderPaymentTerms existing) {
        if (existing != null) return existing;
        var locked = new OrderPaymentTerms();
        locked.orderId = order.id();
        locked.amountDue = order.total();
        locked.currency = order.currency();
        locked.lockedAt = Instant.now();
        return terms.saveAndFlush(locked);
    }

    private boolean screenshotActive(boolean lock) {
        return ElectronicPaymentSystem.SCREENSHOT.name().equals(activeElectronicSystem(lock));
    }

    private String activeElectronicSystem(boolean lock) {
        String query = "SELECT active_system FROM electronic_payment_settings WHERE id = 1";
        return jdbc.queryForObject(lock ? query + " FOR SHARE" : query, String.class);
    }

    private boolean cashEnabled() {
        return Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM payment_methods WHERE code = 'CASH' AND is_enabled)", Boolean.class));
    }

    @Transactional
    public PaymentPreparationDto.Application cash(UUID owner, UUID orderId, UUID key, PaymentPreparationDto.Cash input) {
        var order = ownedOrder(owner, orderId, true);
        if (order.reviewerTestOrder()) throw error(HttpStatus.CONFLICT, "testMethodOnly");
        var prior = payments.findByOrderTerms_OrderIdAndIdempotencyKey(orderId, key).orElse(null);
        if (prior != null) {
            if (prior.paymentMethodCode != PaymentMethodCode.CASH ||
                    (input.amount() != null && prior.requestedAmount.compareTo(input.amount()) != 0)) {
                throw error(HttpStatus.CONFLICT, "idempotency");
            }
            return application(orderId, prior.id);
        }
        if (!payable(order)) throw error(HttpStatus.CONFLICT, "unavailable");
        var method = jdbc.query("SELECT id FROM payment_methods WHERE code = 'CASH' AND is_enabled FOR SHARE",
                (rs, row) -> rs.getObject(1, UUID.class)).stream().findFirst()
                .orElseThrow(() -> error(HttpStatus.CONFLICT, "cashUnavailable"));
        var existing = terms.findById(orderId).orElse(null);
        var balance = balance(order, existing);
        BigDecimal limit = balance.remaining().subtract(pendingAmount(orderId));
        BigDecimal amount = input.amount() == null ? limit : input.amount();
        if (amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2 || amount.compareTo(limit) > 0) {
            throw error(HttpStatus.BAD_REQUEST, "amount");
        }
        lockTerms(order, existing);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        var timestamp = java.sql.Timestamp.from(now);
        jdbc.update("""
                INSERT INTO payments(id,order_id,payment_method_id,payment_method_code,requested_amount,currency,
                    status,idempotency_key,submitted_at)
                VALUES(?,?,?,'CASH',?,?,'SUBMITTED',?,?)
                """, id, orderId, method, amount, balance.currency(), key, timestamp);
        jdbc.update("""
                INSERT INTO payment_status_history(payment_id,new_status,actor_user_id,actor_role,created_at)
                VALUES(?,'SUBMITTED',?,'USER',?)
                """, id, owner, timestamp);
        chat.payment(orderId, uz.osonmarket.chat.OrderChatNotices.Event.SUBMITTED, amount, balance, null, now);
        events.publishEvent(new OrderChangedEvent(owner, orderId));
        return application(orderId, id);
    }

    private PaymentPreparationDto.Application application(UUID orderId, UUID id) {
        return applications(orderId).stream().filter(a -> a.id().equals(id)).findFirst().orElseThrow();
    }

    static boolean payable(Order order) {
        return !order.paid() && ("PENDING".equals(order.status()) || "NEW_UNPAID".equals(order.status())
                || (order.cashFulfillment() && uz.osonmarket.order.OrderStatus.awaitsPayment(order.status())));
    }

    static UUID cardId(PaymentBankCard card) {
        if (card instanceof HibernateProxy proxy) {
            return (UUID) proxy.getHibernateLazyInitializer().getInternalIdentifier();
        }
        return card == null ? null : card.id;
    }

    private static PaymentPreparationDto.Option option(PaymentBankCard card, Locale locale, BankCardDetails details,
                                                        String bankName, String cardLabel) {
        PaymentMethod method = Hibernate.unproxy(card.paymentMethod, PaymentMethod.class);
        String name = "ru".equals(locale.getLanguage()) ? method.nameRu : method.nameUz;
        return new PaymentPreparationDto.Option(card.id, method.code, name, bankName, cardLabel,
                "•••• " + card.panLast4, details == null ? null : details.currency, details == null ? null : details.country,
                details == null ? null : details.minimumAmount, details == null ? null : details.maximumAmount);
    }

    private static AuthException error(HttpStatus status, String code) {
        return new AuthException(status, "payment.prepare." + code);
    }

    private static PaymentPreparationDto.Option testOption(Locale locale, String currency, BigDecimal maximum) {
        return new PaymentPreparationDto.Option(TEST_CARD_ID, PaymentMethodCode.TEST,
                "ru".equals(locale.getLanguage()) ? "Тестовый способ" : "Sinov usuli",
                "TEST", "No money transfer", "Pul o‘tkazilmaydi", currency, null, null, maximum);
    }

    record Order(UUID id, BigDecimal total, String currency, String status, boolean paid,
                 boolean cashFulfillment, boolean reviewerTestOrder) {
        Order(UUID id, BigDecimal total, String currency, String status, boolean paid, boolean cashFulfillment) {
            this(id, total, currency, status, paid, cashFulfillment, false);
        }
    }
}
