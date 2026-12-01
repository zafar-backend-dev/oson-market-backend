package uz.osonmarket.payment;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;

final class PaymentReceiptPdf {
    private static final Color INK = new Color(25, 31, 43);
    private static final Color SUBTLE = new Color(80, 91, 106);
    private static final Color BRAND = new Color(92, 42, 165);
    private static final Color SURFACE = new Color(244, 240, 251);
    private static final Color RULE = new Color(228, 225, 235);
    private static final float LEFT = 44;
    private static final float RIGHT = 551;

    private PaymentReceiptPdf() {}

    static byte[] create(String number, PaymentReceiptService.Header header, PaymentTransaction capture,
                         PaymentPreparationDto.Balance balance, BigDecimal remaining,
                         List<PaymentReceiptService.Line> items, byte[] logoBytes) throws IOException {
        try (var doc = new PDDocument(); var out = new ByteArrayOutputStream();
             var fontStream = Loader.class.getResourceAsStream("/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf")) {
            if (fontStream == null) throw new IOException("PDF font unavailable");
            var font = PDType0Font.load(doc, fontStream);
            var logo = PDImageXObject.createFromByteArray(doc, logoBytes, "oson-market");
            boolean refund = capture.kind == PaymentTransactionKind.REFUND_PAYOUT;
            var layout = new Layout(doc, font, logo, number, capture.currency, refund);
            doc.getDocumentInformation().setTitle("Oson Market · " + number);
            try {
                layout.newPage();
                layout.field("Buyurtma / Заказ", header.order(), 44, 678, 230);
                layout.field("Mijoz / Клиент", header.customer().isBlank() ? "—" : header.customer(), 306, 678, 244);
                layout.field("Tranzaksiya / Транзакция", capture.id.toString(), 44, 622, 250);
                var confirmedAt = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm").withZone(ZoneId.of("Asia/Tashkent"))
                        .format(capture.recordedAt) + " (UTC+5)";
                layout.field("Tasdiqlangan / Подтверждено", confirmedAt, 306, 622, 244);
                String method = switch (capture.payment.paymentMethodCode) {
                    case CASH -> "Naqd / Наличные";
                    case MASTERCARD -> "Mastercard";
                    default -> capture.payment.paymentMethodCode.name();
                };
                if (header.last4() != null) method += " · •••• " + header.last4();
                layout.field("To‘lov usuli / Способ оплаты", method, LEFT, 566, 490);

                String currency = capture.currency;
                BigDecimal gross = refund ? balance.confirmed() : balance.confirmed().add(capture.amount);
                BigDecimal refunded = balance.refunded();
                BigDecimal net = gross.subtract(refunded).max(BigDecimal.ZERO);
                BigDecimal outstanding = balance.total().subtract(net).max(BigDecimal.ZERO);
                String delivery = "PICKUP".equals(header.fulfillment()) ? "Olib ketish / Самовывоз"
                        : header.shipping().signum() == 0 ? "Bepul yetkazish / Бесплатная доставка" : "Yetkazish / Доставка";
                if (header.distance() != null && header.rate() != null) {
                    delivery += " · " + header.distance().stripTrailingZeros().toPlainString() + " km × "
                            + money(header.rate(), currency);
                }
                layout.field("Yetkazish turi / Получение", delivery, LEFT, 523, 490);
                layout.box(LEFT, 315, RIGHT - LEFT, 164);
                layout.field("Mahsulotlar / Товары", money(header.subtotal(), currency), 57, 462, 155);
                layout.field("Chegirma / Скидка", money(header.discount(), currency), 225, 462, 155);
                layout.field("Yetkazish narxi / Доставка", money(header.shipping(), currency), 394, 462, 149);
                layout.field("Buyurtma jami / Сумма заказа", money(balance.total(), currency), 57, 424, 155);
                layout.field("Avvalgi to'lovlar / Ранее оплачено", money(balance.confirmed(), currency), 225, 424, 155);
                layout.field(refund ? "Ushbu qaytarim / Этот возврат" : "Ushbu to'lov / Этот платёж",
                        money(capture.amount, currency), 394, 424, 149);
                layout.field("Jami to'lovlar / Всего оплачено", money(gross, currency), 57, 386, 155);
                layout.field("Jami qaytarim / Всего возвращено", money(refunded, currency), 225, 386, 155);
                layout.field("Sof to'lov / Чистая оплата", money(net, currency), 394, 386, 149);
                layout.field("Qoldiq / Остаток", money(outstanding, currency), 57, 348, 155);
                if (refund) layout.field("Qaytarish mumkin / К возврату", money(remaining, currency), 225, 348, 155);
                layout.y = 290;
                layout.tableHeader();
                for (var item : items) layout.item(item);
            } finally {
                layout.closePage();
            }
            doc.save(out);
            return out.toByteArray();
        }
    }

    private static String money(BigDecimal amount, String currency) {
        return amount == null ? "-" : amount.setScale(2, java.math.RoundingMode.HALF_UP).toPlainString() + " " + currency;
    }

    private static final class Layout {
        private final PDDocument doc;
        private final PDType0Font font;
        private final PDImageXObject logo;
        private final String number;
        private final String currency;
        private final boolean refund;
        private PDPageContentStream page;
        private float y;

        Layout(PDDocument doc, PDType0Font font, PDImageXObject logo, String number, String currency, boolean refund) {
            this.doc = doc;
            this.font = font;
            this.logo = logo;
            this.number = number;
            this.currency = currency;
            this.refund = refund;
        }

        void newPage() throws IOException {
            closePage();
            var sheet = new PDPage(PDRectangle.A4);
            doc.addPage(sheet);
            page = new PDPageContentStream(doc, sheet);
            float scale = Math.min(72f / logo.getWidth(), 50f / logo.getHeight());
            page.drawImage(logo, LEFT, 747, logo.getWidth() * scale, logo.getHeight() * scale);
            text("Oson Market", 123, 773, 18, BRAND);
            text(refund ? "Qaytarim tasdiqnomasi / Подтверждение возврата" : "Ichki to‘lov tasdiqnomasi / Внутреннее подтверждение оплаты", LEFT, 728, 15, INK);
            text(number, LEFT, 706, 10, SUBTLE);
            rule(695);
            rule(69);
            text("Fiskal chek yoki bank cheki emas.", LEFT, 52, 9, SUBTLE);
            text("Не является фискальным или банковским чеком.", LEFT, 39, 9, SUBTLE);
            text(Integer.toString(doc.getNumberOfPages()), 532, 47, 9, SUBTLE);
            y = 670;
        }

        void tableHeader() throws IOException {
            box(LEFT, y - 10, RIGHT - LEFT, 25);
            text("Mahsulot / Товар", LEFT + 9, y, 10, BRAND);
            text("Soni / Кол.", 265, y, 9, BRAND);
            text("Narxi / Цена", 316, y, 9, BRAND);
            text("Jami / Сумма", 437, y, 9, BRAND);
            y -= 31;
        }

        void item(PaymentReceiptService.Line item) throws IOException {
            String title = clean(item.uz());
            String russian = clean(item.ru());
            if (!russian.isBlank() && !russian.equals(title)) title = title.isBlank() ? russian : title + " / " + russian;
            List<String> lines = wrap(title.isBlank() ? "—" : title, 205, 10);
            int index = 0;
            while (index < lines.size()) {
                if (y < 93) {
                    newPage();
                    tableHeader();
                }
                if (index == 0) {
                    text(Integer.toString(item.quantity()), 273, y, 9, INK);
                    text(money(item.unit(), currency), 316, y, 9, INK);
                    text(money(item.total(), currency), 437, y, 9, INK);
                }
                text(lines.get(index++), LEFT + 9, y, 10, INK);
                y -= 13;
            }
            rule(y + 4);
            y -= 10;
        }

        void field(String label, String value, float x, float top, float width) throws IOException {
            text(label, x, top, 9, SUBTLE);
            float baseline = top - 16;
            for (String line : wrap(clean(value), width, 11)) {
                text(line, x, baseline, 11, INK);
                baseline -= 13;
            }
        }

        private List<String> wrap(String text, float width, int size) throws IOException {
            var lines = new ArrayList<String>();
            var current = new StringBuilder();
            for (String word : text.split(" ")) {
                if (current.length() > 0 && measure(current + " " + word, size) > width) {
                    lines.add(current.toString());
                    current.setLength(0);
                }
                if (current.length() > 0) current.append(' ');
                for (int offset = 0; offset < word.length();) {
                    int cp = word.codePointAt(offset);
                    String part = new String(Character.toChars(cp));
                    if (current.length() > 0 && measure(current + part, size) > width) {
                        lines.add(current.toString());
                        current.setLength(0);
                    }
                    current.append(part);
                    offset += Character.charCount(cp);
                }
            }
            if (current.length() > 0 || lines.isEmpty()) lines.add(current.toString());
            return lines;
        }

        private float measure(String value, int size) throws IOException {
            return font.getStringWidth(value) * size / 1000f;
        }

        private String clean(String value) throws IOException {
            if (value == null) return "";
            var safe = new StringBuilder();
            for (int cp : value.codePoints().toArray()) {
                if (Character.isISOControl(cp)) {
                    safe.append(' ');
                    continue;
                }
                String glyph = new String(Character.toChars(cp));
                try {
                    font.encode(glyph);
                    safe.append(glyph);
                } catch (IllegalArgumentException unsupported) {
                    safe.append('?');
                }
            }
            return safe.toString().strip();
        }

        private void text(String value, float x, float baseline, int size, Color color) throws IOException {
            page.beginText();
            page.setFont(font, size);
            page.setNonStrokingColor(color);
            page.newLineAtOffset(x, baseline);
            page.showText(value);
            page.endText();
        }

        void box(float x, float top, float width, float height) throws IOException {
            page.setNonStrokingColor(SURFACE);
            page.addRect(x, top, width, height);
            page.fill();
        }

        void rule(float baseline) throws IOException {
            page.setStrokingColor(RULE);
            page.moveTo(LEFT, baseline);
            page.lineTo(RIGHT, baseline);
            page.stroke();
        }

        void closePage() throws IOException {
            if (page != null) {
                page.close();
                page = null;
            }
        }
    }
}

