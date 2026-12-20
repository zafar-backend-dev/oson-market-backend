package uz.osonmarket.order;

import uz.osonmarket.analytics.consent.AnalyticsOrderEvents;
import uz.osonmarket.analytics.consent.AnalyticsPaymentEvents;
import uz.osonmarket.analytics.repository.AnalyticsServerEventRepository.EventType;
import org.springframework.beans.factory.annotation.Autowired;


import uz.osonmarket.chat.OrderChatNotices;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.MessageSource;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.*;
import org.springframework.data.web.PagedModel;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;
import uz.osonmarket.branch.BranchService;
import uz.osonmarket.branch.BranchAdminController.Location;

@Service
public class OrderOperationsService {

    @org.springframework.beans.factory.annotation.Autowired
    private uz.osonmarket.catalog.customer.tree.CatalogTreeService orderImageCatalog;


    @Autowired
    private AnalyticsOrderEvents analyticsOrderEvents;

    @Autowired
    private AnalyticsPaymentEvents analyticsPaymentEvents;

    @org.springframework.beans.factory.annotation.Value(
        "${app.analytics.server-events.enabled:false}")
    private boolean serverAnalyticsEnabled;

    private final jakarta.persistence.EntityManager em;
    private final CustomerOrderRepository orders;
    private final OrderNotificationRepository notifications;
    private final MessageSource messages;
    private final OrderStatusHistoryRepository history;
    private final BranchService branches;
    private final OrderStatusEmailRepository emails;
    private final ApplicationEventPublisher events;
    private final OrderChatNotices chat;
    private final OrderPaymentSummaries paymentSummaries;

    OrderOperationsService(CustomerOrderRepository orders, OrderNotificationRepository notifications,
                           MessageSource messages, OrderStatusHistoryRepository history, BranchService branches,
                           OrderStatusEmailRepository emails, ApplicationEventPublisher events, jakarta.persistence.EntityManager em, OrderChatNotices chat, OrderPaymentSummaries paymentSummaries) {
        this.em = em;
        this.chat = chat;
        this.paymentSummaries = paymentSummaries;
        this.orders = orders;
        this.notifications = notifications;
        this.messages = messages;
        this.history = history;
        this.branches = branches;
        this.emails = emails;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public PagedModel<AdminRow> list(OrderStatus status, String orderNumber, Pageable pageable) {
        String number = orderNumber == null || orderNumber.isBlank() ? null : orderNumber.strip().toUpperCase(Locale.ROOT);
        var page = orders.findForAdmin(status == null ? null : status.name(), number, page(pageable, "placedAt"));
        return new PagedModel<>(page.map(order -> new AdminRow(order.id, order.orderNumber, order.status,
                order.phone, order.telegramAddress, order.currency, order.grandTotal, order.placedAt,
                order.fulfillmentMethod, order.fulfillmentBranchId, order.paidAt)));
    }

    @Transactional(readOnly = true)
    public AdminDetail get(UUID id, Locale locale) {
        return detail(orders.findById(id).orElseThrow(OrderOperationsService::notFound), locale);
    }

    @Transactional
    public AdminDetail change(UUID id, AdminOrderController.StatusRequest request, UUID actorId, Locale locale) {
        var order = orders.findForUpdate(id).orElseThrow(OrderOperationsService::notFound);
        rejectReviewerTestOrder(order);
        var target = request.status();
        String reason = request.reason() == null ? null : request.reason().strip();
        if (target.name().equals(order.status)) {
            if (target == OrderStatus.CANCELLED && !java.util.Objects.equals(reason, order.cancellationReason)) {
                throw new AuthException(HttpStatus.CONFLICT, "order.status.changed");
            }
            return detail(order, locale);
        }
        checkExpected(order, request.expectedStatus());
        if (target == OrderStatus.NEW_PAID) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.review.required");
        }
        if (!allowedActions(order).contains(target)) {
            throw new AuthException(HttpStatus.CONFLICT, "order.status.transition");
        }
        if ((target == OrderStatus.CANCELLED || target == OrderStatus.DELIVERY_FAILED)
                && (reason == null || reason.isBlank())) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "order.status.reason.required");
        }
        recordStatus(order, target, actorId, reason);
        return detail(order, locale);
    }

    @Transactional(propagation = org.springframework.transaction.annotation.Propagation.MANDATORY)
    public void recordCapturedPayment(UUID orderId, UUID actorId, boolean cash) {
        var order = orders.findForUpdate(orderId).orElseThrow(OrderOperationsService::notFound);
        rejectReviewerTestOrder(order);
        if (order.paidAt != null || !OrderStatus.awaitsPayment(order.status)) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.review.order");
        }
        if (List.of("PENDING", "NEW_UNPAID").contains(order.status)) {
            recordStatus(order, OrderStatus.NEW_PAID, actorId, cash ? "CASH_PAYMENT_CAPTURED" : "BANK_PAYMENT_CAPTURED");
        } else {
            order.paidAt = Instant.now();
        }
        em.flush();
    }

    @Transactional
    public void advanceReviewerOrder(UUID id) {
        var order = orders.findForUpdate(id).orElse(null);

        if (order == null || !order.reviewerTestOrder
                || order.user == null
                || !order.user.isReviewerTestAccount()
                || !"ACTIVE".equals(order.user.getStatus())
                || order.fulfillmentMethod == null) return;

        if (!List.of("PENDING", "NEW_UNPAID", "NEW_PAID",
                "PROCESSING", "READY_FOR_PICKUP",
                "READY_FOR_DELIVERY", "OUT_FOR_DELIVERY")
                .contains(order.status)) return;

        boolean fullyPaid = Boolean.TRUE.equals(
                em.createNativeQuery("""
                    SELECT COALESCE(SUM(CASE
                        WHEN event_type = 'PAYMENT_APPROVED' THEN amount
                        WHEN event_type = 'REFUND_CONFIRMED' THEN -amount
                        ELSE 0 END), 0) >= :total
                    FROM reviewer_test_events
                    WHERE order_id = :id
                      AND user_id = :owner
                      AND currency = :currency
                    """)
                    .setParameter("id", id)
                    .setParameter("owner", order.user.getId())
                    .setParameter("currency", order.currency)
                    .setParameter("total", order.grandTotal)
                    .getSingleResult());

        if (!fullyPaid || order.grandTotal.signum() <= 0) return;

        if (List.of("PENDING", "NEW_UNPAID").contains(order.status)) {
            recordStatus(order, OrderStatus.NEW_PAID, null,
                    "REVIEWER_TEST_PAYMENT");
            em.flush();
            return;
        }

        boolean due = Boolean.TRUE.equals(
                em.createNativeQuery("""
                    SELECT COALESCE(MAX(created_at),
                        CAST(:fallback AS timestamptz))
                        <= CURRENT_TIMESTAMP - INTERVAL '30 seconds'
                    FROM order_status_history
                    WHERE order_id = :id
                    """)
                    .setParameter("id", id)
                    .setParameter("fallback", order.placedAt)
                    .getSingleResult());

        if (!due) return;

        OrderStatus.next(order.status, order.fulfillmentMethod)
                .stream()
                .filter(status -> status != OrderStatus.CANCELLED
                        && status != OrderStatus.DELIVERY_FAILED)
                .findFirst()
                .ifPresent(target -> recordStatus(order, target, null,
                        "REVIEWER_TEST_AUTO_PROGRESS"));

        em.flush();
    }

    private List<OrderStatus> allowedActions(CustomerOrder order) {
        var next = OrderStatus.next(order.status, order.fulfillmentMethod);
        if (order.paidAt != null || !OrderStatus.awaitsPayment(order.status)) return next;
        if (List.of("PENDING", "NEW_UNPAID").contains(order.status)) {
            boolean available = Boolean.TRUE.equals(em.createNativeQuery("SELECT to_regclass('payments') IS NOT NULL").getSingleResult());
            if (available && Boolean.TRUE.equals(em.createNativeQuery("""
                    SELECT EXISTS (SELECT 1 FROM payments WHERE order_id = :id AND payment_method_code = 'CASH'
                        AND status IN ('SUBMITTED','UNDER_REVIEW'))
                    """).setParameter("id", order.id).getSingleResult())) {
                return List.of(OrderStatus.PROCESSING, OrderStatus.CANCELLED);
            }
            return List.of(OrderStatus.CANCELLED);
        }
        if (!next.contains(OrderStatus.PICKED_UP) && !next.contains(OrderStatus.DELIVERED)) return next;
        boolean paymentsAvailable = Boolean.TRUE.equals(em.createNativeQuery("SELECT to_regclass('payments') IS NOT NULL").getSingleResult());
        boolean cashFulfillment = paymentsAvailable && Boolean.TRUE.equals(em.createNativeQuery("""
                SELECT EXISTS (SELECT 1 FROM payments WHERE order_id = :id AND payment_method_code = 'CASH')
                """).setParameter("id", order.id).getSingleResult());
        return cashFulfillment
                ? next.stream().filter(action -> action != OrderStatus.PICKED_UP && action != OrderStatus.DELIVERED).toList()
                : next;
    }

    @Transactional
    public void cancelUnpaidForDeletion(UUID owner) {
        for (var order : orders.findUnpaidForDeletion(owner)) {
            cancelIfUnpaid(order);
        }
    }

    @Transactional
    public void cancelDetachedUnpaidForDeletion(UUID orderId) {
        orders.findForUpdate(orderId).filter(order -> order.user == null
                && order.paidAt == null && List.of("PENDING", "NEW_UNPAID").contains(order.status))
                .ifPresent(this::cancelIfUnpaid);
    }

    private void cancelIfUnpaid(CustomerOrder order) {
        if (hasCapturedPayment(order.id)) return;
        if (Boolean.TRUE.equals(em.createNativeQuery("SELECT retention_hold FROM orders WHERE id = :id")
                .setParameter("id", order.id).getSingleResult())) return;
        boolean hasPayments = Boolean.TRUE.equals(em.createNativeQuery(
                "SELECT to_regclass('payments') IS NOT NULL").getSingleResult());
        if (hasPayments && Boolean.TRUE.equals(em.createNativeQuery("""
                SELECT EXISTS (SELECT 1 FROM payments WHERE order_id = :id AND payment_method_code <> 'CASH'
                    AND COALESCE(upper(status::text), '') NOT IN ('DRAFT', 'FAILED', 'REJECTED', 'CANCELLED'))
                """).setParameter("id", order.id).getSingleResult())) return;
        recordStatus(order, OrderStatus.CANCELLED, null, "Account deletion requested");
        em.flush();
    }

    boolean hasCapturedPayment(UUID orderId) {
        boolean exists = Boolean.TRUE.equals(em.createNativeQuery(
                "SELECT to_regprocedure('public.guard_payment_capture_limit()') IS NOT NULL").getSingleResult());
        return exists && Boolean.TRUE.equals(em.createNativeQuery("""
                SELECT EXISTS (SELECT 1 FROM payment_transactions t JOIN payments p ON p.id = t.payment_id
                    WHERE p.order_id = :id AND t.kind = 'PAYMENT_CAPTURE')
                """).setParameter("id", orderId).getSingleResult());
    }

    void recordStatus(CustomerOrder order, OrderStatus target, UUID actorId, String reason) {
        Instant now = Instant.now();
        var entry = new OrderStatusHistory();
        entry.orderId = order.id;
        entry.actorId = actorId;
        entry.oldStatus = order.status;
        entry.newStatus = target.name();
        entry.note = reason;
        entry.createdAt = now;
        history.save(entry);
        if (target == OrderStatus.CANCELLED) {
            order.cancellationReason = reason;
            cancelPendingCash(
                    order,
                    actorId,
                    now,
                    !"Account deletion requested".equals(reason));
        }
        if (target == OrderStatus.NEW_PAID) order.paidAt = now;
        order.status = target.name();
        notifyStatus(order, target, reason, now);
        if (target != OrderStatus.NEW_PAID) chatOrder(order, target, false, reason, now);

        if (analyticsOrderEvents != null
                && order.user != null
                && !"Account deletion requested".equals(reason)
                && !target.name().equals(entry.oldStatus)) {

            EventType analyticsType = switch (target) {
                case CANCELLED -> EventType.ORDER_CANCELLED;
                case PICKED_UP, DELIVERED -> EventType.ORDER_COMPLETED;
                default -> null;
            };

            if (analyticsType != null) {
                analyticsOrderEvents.afterCommit(
                    order.user.getId(),
                    order.id,
                    analyticsType,
                    now,
                    order.reviewerTestOrder
                );
            }
        }
    }

    private void cancelPendingCash(
            CustomerOrder order,
            UUID actor,
            Instant now,
            boolean collectAnalytics) {

        if (!Boolean.TRUE.equals(em.createNativeQuery(
                "SELECT to_regclass('payments') IS NOT NULL")
                .getSingleResult())) return;

        if (!serverAnalyticsEnabled
                || !collectAnalytics
                || analyticsPaymentEvents == null
                || order.user == null
                || order.reviewerTestOrder) {

            em.createNativeQuery("""
                WITH pending AS (
                    SELECT id, status FROM payments
                    WHERE order_id = :id
                      AND payment_method_code = 'CASH'
                      AND status IN ('SUBMITTED','UNDER_REVIEW')
                ), cancelled AS (
                    UPDATE payments p SET status = 'CANCELLED'
                    FROM pending
                    WHERE p.id = pending.id
                    RETURNING p.id, pending.status
                )
                INSERT INTO payment_status_history(
                    payment_id,old_status,new_status,
                    actor_user_id,actor_role,reason_code,created_at)
                SELECT id,status,'CANCELLED',:actor,
                    CASE WHEN CAST(:actor AS uuid) IS NULL
                        THEN 'SYSTEM'
                        ELSE COALESCE(
                            (SELECT role::text FROM users
                             WHERE id = :actor),'SYSTEM')
                    END,
                    'ORDER_CANCELLED',:at
                FROM cancelled
                """)
                .setParameter("id", order.id)
                .setParameter("actor", actor)
                .setParameter("at", now)
                .executeUpdate();

            return;
        }

        var cancelledPayments = em.createNativeQuery("""
                WITH pending AS (
                    SELECT id, status FROM payments
                    WHERE order_id = :id
                      AND payment_method_code = 'CASH'
                      AND status IN ('SUBMITTED','UNDER_REVIEW')
                ), cancelled AS (
                    UPDATE payments p SET status = 'CANCELLED'
                    FROM pending
                    WHERE p.id = pending.id
                    RETURNING p.id, pending.status
                ), recorded AS (
                    INSERT INTO payment_status_history(
                        payment_id,old_status,new_status,
                        actor_user_id,actor_role,reason_code,created_at)
                    SELECT id,status,'CANCELLED',:actor,
                        CASE WHEN CAST(:actor AS uuid) IS NULL
                            THEN 'SYSTEM'
                            ELSE COALESCE(
                                (SELECT role::text FROM users
                                 WHERE id = :actor),'SYSTEM')
                        END,
                        'ORDER_CANCELLED',:at
                    FROM cancelled
                    RETURNING payment_id
                )
                SELECT payment_id FROM recorded
                """)
                .setParameter("id", order.id)
                .setParameter("actor", actor)
                .setParameter("at", now)
                .getResultList();

        if (!collectAnalytics
                || analyticsPaymentEvents == null
                || order.user == null
                || order.reviewerTestOrder) {
            return;
        }

        for (Object value : cancelledPayments) {
            if (value instanceof UUID paymentId) {
                analyticsPaymentEvents.afterCommit(
                        order.user.getId(),
                        paymentId,
                        EventType.PAYMENT_CANCELLED,
                        now,
                        false);
            }
        }
    }

    void chatOrder(CustomerOrder order, OrderStatus status, boolean created, String reason, Instant at) {
        if (order.user != null) {
            chat.order(order.user.getId(), order.orderNumber, order.grandTotal, order.currency, status.name(), created, reason, at);
        }
    }

    void notifyStatus(CustomerOrder order, OrderStatus target, String reason, Instant now) {
        if (order.user == null) {
            notifyOrderChanged(order);
        } else {
            var notification = new OrderNotification();
            notification.userId = order.user.getId();
            notification.order = order;
            notification.status = target;
            notification.createdAt = now;
            notification.reason = target == OrderStatus.CANCELLED || target == OrderStatus.DELIVERY_FAILED ? reason : null;
            notifications.save(notification);
            events.publishEvent(new OrderStatusEvent(notification.userId, notification.id, order.id, target, now));
            if (!order.reviewerTestOrder && order.user.getEmail() != null && order.user.getEmailVerifiedAt() != null) {
                var email = new OrderStatusEmail();
                email.recipient = order.user.getEmail();
                email.language = order.user.getPreferredLanguage() == null ? "uz" : order.user.getPreferredLanguage().getCode();
                email.orderNumber = order.orderNumber;
                email.status = target;
                email.reason = notification.reason;
                email.nextAttemptAt = now;
                emails.save(email);
            }
        }
    }

    @Transactional
    public AdminDetail fulfillment(UUID id, AdminOrderController.FulfillmentRequest request, Locale locale) {
        var order = orders.findForUpdate(id).orElseThrow(OrderOperationsService::notFound);
        rejectReviewerTestOrder(order);
        checkExpected(order, request.expectedStatus());
        if (order.paidAt != null || !List.of("PENDING", "NEW_UNPAID", "CONFIRMED").contains(order.status)) {
            throw new AuthException(HttpStatus.CONFLICT, "order.fulfillment.locked");
        }
        boolean hasTermsTable = Boolean.TRUE.equals(em.createNativeQuery(
                "SELECT to_regclass('order_payment_terms') IS NOT NULL").getSingleResult());
        if (hasTermsTable && Boolean.TRUE.equals(em.createNativeQuery("""
                SELECT EXISTS (SELECT 1 FROM order_payment_terms WHERE order_id = :id)
                """).setParameter("id", id).getSingleResult())) {
            throw new AuthException(HttpStatus.CONFLICT, "order.fulfillment.locked");
        }
        applyFulfillment(order, request.method(), request.branchId(), request.deliveryAddress(), request.location());
        notifyOrderChanged(order);
        return detail(order, locale);
    }

    void applyFulfillment(CustomerOrder order, FulfillmentMethod method, UUID branchId, String address, Location location) {
        order.fulfillmentMethod = method;
        order.fulfillmentBranchId = branchId;
        if (method == FulfillmentMethod.DELIVERY) {
            if (location == null || address == null || address.isBlank()) {
                throw new AuthException(HttpStatus.BAD_REQUEST, "order.delivery.location.required");
            }
            var quote = branches.quote(branchId, location);
            order.deliveryAddress = address.strip();
            order.deliveryLatitude = location.latitude();
            order.deliveryLongitude = location.longitude();
            order.deliveryDistanceKm = quote.distanceKm();
            order.deliveryPricePerKm = quote.pricePerKm();
            order.shippingTotal = quote.deliveryPrice();
        } else {
            branches.requirePickup(branchId);
            order.deliveryAddress = null;
            order.deliveryLatitude = null;
            order.deliveryLongitude = null;
            order.deliveryDistanceKm = null;
            order.deliveryPricePerKm = null;
            order.shippingTotal = BigDecimal.ZERO;
        }
        BigDecimal total = order.subtotal.subtract(order.discountTotal == null ? BigDecimal.ZERO : order.discountTotal)
                .add(order.shippingTotal);
        if (total.setScale(2).precision() > 19) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "order.total.invalid");
        }
        order.grandTotal = total;
    }

    private static void checkExpected(CustomerOrder order, OrderStatus expected) {
        if (!expected.name().equals(order.status)) {
            throw new AuthException(HttpStatus.CONFLICT, "order.status.changed");
        }
    }

    private static void rejectReviewerTestOrder(CustomerOrder order) {
        if (order.reviewerTestOrder) {
            throw new AuthException(HttpStatus.CONFLICT, "order.reviewerTest.simulationOnly");
        }
    }

    @Transactional(readOnly = true)
    public PagedModel<Notification> inbox(UUID owner, Pageable pageable, Locale locale) {
        return new PagedModel<>(notifications.findByUserId(owner, page(pageable, "createdAt")).map(row -> {
            String status = messages.getMessage("order.status." + row.status.name(), null, locale);
            String orderNumber = row.order.getOrderNumber();
            boolean rating = row.status == OrderStatus.DELIVERED;
            return new Notification(row.id, "ORDER_STATUS_CHANGED", row.order.getId(), orderNumber,
                    row.status, row.createdAt, row.readAt, row.reason, rating ? "RATE_SERVICE" : null,
                    messages.getMessage(rating ? "order.rating.title" : "order.notification.title", null, locale),
                    messages.getMessage(rating ? "order.rating.message" : "order.notification.message",
                            new Object[]{orderNumber, status}, locale));
        }));
    }

    @Transactional(readOnly = true)
    public long unread(UUID owner) {
        return notifications.countByUserIdAndReadAtIsNull(owner);
    }

    @Transactional
    public void read(UUID owner, UUID id) {
        if (notifications.markRead(id, owner, Instant.now()) == 0 && !notifications.existsByIdAndUserId(id, owner)) {
            throw new AuthException(HttpStatus.NOT_FOUND, "order.notification.notFound");
        }
    }

    @Transactional
    public void readAll(UUID owner) {
        notifications.markAllRead(owner, Instant.now());
    }

    private static Pageable page(Pageable pageable, String dateField) {
        return PageRequest.of(pageable.getPageNumber(), Math.min(100, pageable.getPageSize()),
                Sort.by(Sort.Order.desc(dateField), Sort.Order.desc("id")));
    }

    private AdminDetail detail(CustomerOrder order, Locale locale) {
        boolean customerCanCancel = order.paidAt == null && List.of("PENDING", "NEW_UNPAID").contains(order.status)
                && !hasCapturedPayment(order.id);
        return new AdminDetail(OrderService.view(order, locale.getLanguage(), customerCanCancel,
                paymentSummaries.load(List.of(order.id)).getOrDefault(order.id, OrderPaymentSummaries.Totals.NONE).forOrder(order), orderImageCatalog::orderThumbnail),
                allowedActions(order), order.fulfillmentMethod,
                order.fulfillmentBranchId, order.deliveryAddress, order.deliveryLatitude, order.deliveryLongitude,
                order.deliveryDistanceKm, order.deliveryPricePerKm, order.cancellationReason, order.paidAt,
                history.findByOrderIdOrderByCreatedAtAscIdAsc(order.id).stream()
                        .map(entry -> new History(entry.oldStatus, entry.newStatus, entry.actorId, entry.note, entry.createdAt))
                        .toList());
    }

    private static AuthException notFound() {
        return new AuthException(HttpStatus.NOT_FOUND, "order.notFound");
    }

    public record AdminRow(UUID id, String orderNumber, String status, String phone, String telegramAddress,
                           String currency, BigDecimal grandTotal, Instant placedAt,
                           FulfillmentMethod fulfillmentMethod, UUID branchId, Instant paidAt) {}
    public record AdminDetail(OrderView order, List<OrderStatus> allowedStatuses, FulfillmentMethod fulfillmentMethod,
                              UUID branchId, String deliveryAddress, BigDecimal latitude, BigDecimal longitude,
                              BigDecimal distanceKm, BigDecimal pricePerKm, String cancellationReason,
                              Instant paidAt, List<History> history) {}
    public record History(String previousStatus, String status, UUID actorId, String reason, Instant createdAt) {}
    public record Notification(UUID id, String type, UUID orderId, String orderNumber, OrderStatus status,
                               Instant createdAt, Instant readAt, String reason, String action, String title, String message) {}

    void notifyOrderChanged(CustomerOrder order) {
        events.publishEvent(new OrderChangedEvent(order.user == null ? null : order.user.getId(), order.id));
    }

    public record OrderChangedEvent(UUID owner, UUID orderId) {}
    record OrderStatusEvent(UUID owner, UUID notificationId, UUID orderId, OrderStatus status, Instant createdAt) {}
}
