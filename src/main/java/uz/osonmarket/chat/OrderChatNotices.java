package uz.osonmarket.chat;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.UUID;
import org.springframework.context.MessageSource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.payment.PaymentPreparationDto;

@Service
public class OrderChatNotices {
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm:ss 'UTC+5'")
            .withZone(ZoneId.of("Asia/Tashkent"));
    private final SystemMessages messages;
    private final MessageSource translations;
    private final JdbcTemplate db;

    public OrderChatNotices(SystemMessages messages, MessageSource translations, JdbcTemplate db) {
        this.messages = messages;
        this.translations = translations;
        this.db = db;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void order(UUID owner, String number, BigDecimal amount, String currency, String status, boolean created,
                      String reason, Instant at) {
        if (owner == null) return;
        Event event = created ? Event.CREATED : "CANCELLED".equals(status) ? Event.CANCELLED : Event.STATUS;
        String uz = translations.getMessage("order.status." + status, null, status, Locale.forLanguageTag("uz"));
        String ru = translations.getMessage("order.status." + status, null, status, Locale.forLanguageTag("ru"));
        send(new Order(owner, number, currency), event, amount, null, null, uz, ru, reason, at);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void payment(UUID orderId, Event event, BigDecimal amount, PaymentPreparationDto.Balance balance,
                        String reason, Instant at) {
        db.query("SELECT user_id, order_number, currency_code FROM orders WHERE id = ?",
                rs -> {
                    if (rs.next() && rs.getObject(1) != null) {
                        send(new Order(rs.getObject(1, UUID.class), rs.getString(2), rs.getString(3)), event,
                                amount, balance.confirmed(), balance.remaining(), event.uz, event.ru, reason, at);
                    }
                    return null;
                }, orderId);
    }

    private void send(Order order, Event event, BigDecimal amount, BigDecimal confirmed, BigDecimal remaining,
                      String statusUz, String statusRu, String reason, Instant at) {
        String safeReason = reason == null ? "" : reason.strip()
                .replaceAll("(?iu)(?:https?://|www\\.)\\S+|eyJ[\\w.-]+|[\\p{L}0-9._%+-]+@[\\p{L}0-9.-]+|(?:\\d[ -]*){6,}|[\\w+/=.-]{20,}", "[…]");
        if (safeReason.matches("(?isu).*(token|bearer|otp|parol|password|cvv|pin\\b|парол|токен|код банка).*")) {
            safeReason = "[…]";
        }
        messages.send(order.owner, new SystemMessages.Content(event.uz, event.ru,
                body(order, event, amount, confirmed, remaining, statusUz, safeReason, at, false),
                body(order, event, amount, confirmed, remaining, statusRu, safeReason, at, true)));
    }

    private static String body(Order order, Event event, BigDecimal amount, BigDecimal confirmed, BigDecimal remaining,
                               String status, String reason, Instant at, boolean ru) {
        String label = switch (event) {
            case PARTIAL_REFUND, FULL_REFUND -> ru ? "Сумма возврата" : "Qaytarilgan summa";
            case SUBMITTED, REJECTED -> ru ? "Заявленная сумма" : "Arizadagi summa";
            default -> ru ? "Сумма" : "Summa";
        };
        String text = (ru ? "Заказ: " : "Buyurtma: ") + order.number + "\n"
                + (ru ? "Статус: " : "Holat: ") + status + "\n" + label + ": " + money(amount, order.currency);
        if (confirmed != null) {
            text += "\n" + (ru ? "Подтверждено: " : "Tasdiqlangan: ") + money(confirmed, order.currency)
                    + "\n" + (ru ? "Остаток к оплате: " : "To‘lov qoldig‘i: ") + money(remaining, order.currency);
        }
        if (!reason.isBlank()) text += "\n" + (ru ? "Причина: " : "Sabab: ") + reason;
        return text + "\n" + (ru ? "Дата и время: " : "Sana va vaqt: ") + TIME.format(at);
    }

    private static String money(BigDecimal amount, String currency) {
        return amount.setScale(2).toPlainString() + " " + currency;
    }

    private record Order(UUID owner, String number, String currency) {}

    public enum Event {
        CREATED("Buyurtma yaratildi","Заказ создан"),
        STATUS("Buyurtma holati o‘zgardi","Статус заказа изменён"),
        CANCELLED("Buyurtma bekor qilindi","Заказ отменён"),
        SUBMITTED("To‘lov tekshiruvga yuborildi","Платёж отправлен на проверку"),
        PARTIAL_PAYMENT("Qisman to‘lov tasdiqlandi","Частичная оплата подтверждена"),
        FULL_PAYMENT("To‘liq to‘lov tasdiqlandi","Полная оплата подтверждена"),
        REJECTED("To‘lov rad etildi","Платёж отклонён"),
        PARTIAL_REFUND("Pul qisman qaytarildi","Средства возвращены частично"),
        FULL_REFUND("Pul to‘liq qaytarildi","Средства возвращены полностью");

        private final String uz;
        private final String ru;

        Event(String uz, String ru) { this.uz = uz; this.ru = ru; }
    }
}

