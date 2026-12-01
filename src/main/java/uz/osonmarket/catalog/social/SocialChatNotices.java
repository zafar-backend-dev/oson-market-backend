package uz.osonmarket.catalog.social;

import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import uz.osonmarket.chat.SystemMessages;

@Service
class SocialChatNotices {
    private final JdbcTemplate db;
    private final SystemMessages messages;

    SocialChatNotices(JdbcTemplate db, SystemMessages messages) {
        this.db = db;
        this.messages = messages;
    }

    void reply(UUID recipient, UUID product, UUID reply) {
        send(recipient, product, reply, "reply:" + reply, "Izohingizga javob yozildi",
                "На ваш комментарий ответили", "Mahsulot muhokamasida yangi javob bor.",
                "В обсуждении товара появился новый ответ.");
    }

    void report(UUID recipient, UUID product, UUID comment, boolean authorReport, long id, String status) {
        String uz = switch (status) {
            case "NEW" -> "Shikoyat yuborildi";
            case "IN_REVIEW" -> "Shikoyat ko‘rib chiqilmoqda";
            case "RESOLVED" -> "Shikoyat bo‘yicha qaror qabul qilindi";
            case "REJECTED" -> "Shikoyat rad etildi";
            default -> throw new IllegalArgumentException("Unsupported report status");
        };
        String ru = switch (status) {
            case "NEW" -> "Жалоба отправлена";
            case "IN_REVIEW" -> "Жалоба рассматривается";
            case "RESOLVED" -> "По жалобе принято решение";
            case "REJECTED" -> "Жалоба отклонена";
            default -> throw new IllegalArgumentException("Unsupported report status");
        };
        String reasonUz = "REJECTED".equals(status) ? "\nSabab: chora ko‘rish uchun yetarli asos aniqlanmadi." : "";
        String reasonRu = "REJECTED".equals(status) ? "\nПричина: недостаточно оснований для принятия мер." : "";
        String reference = (authorReport ? "U-" : "C-") + id;
        send(recipient, product, comment, "report:" + reference + ":" + status, uz, ru,
                "Shikoyat: " + reference + "\nHolat: " + uz + reasonUz,
                "Жалоба: " + reference + "\nСтатус: " + ru + reasonRu);
    }

    private void send(UUID recipient, UUID product, UUID comment, String key, String uz, String ru,
                      String bodyUz, String bodyRu) {
        var titles = db.query("""
                SELECT COALESCE(uz.title,ru.title,p.slug), COALESCE(ru.title,uz.title,p.slug)
                FROM products p
                LEFT JOIN product_translations uz ON uz.product_id=p.id AND uz.language_code='uz'
                LEFT JOIN product_translations ru ON ru.product_id=p.id AND ru.language_code='ru'
                WHERE p.id=?
                """, (rs,n) -> new Titles(rs.getString(1),rs.getString(2)), product).stream().findFirst().orElse(null);
        if (titles != null) {
            bodyUz += "\nMahsulot: " + titles.uz;
            bodyRu += "\nТовар: " + titles.ru;
        }
        messages.sendSocial(recipient, new SystemMessages.Content(uz, ru, bodyUz, bodyRu), key, product, comment);
    }

    private record Titles(String uz, String ru) {}
}

