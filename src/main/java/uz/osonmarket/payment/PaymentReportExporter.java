package uz.osonmarket.payment;

import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.List;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import uz.osonmarket.branding.SiteLogoController;

@Component
class PaymentReportExporter {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd.MM.uuuu HH:mm")
            .withZone(ZoneId.of("Asia/Tashkent"));
    private final SiteLogoController branding;

    PaymentReportExporter(SiteLogoController branding) {
        this.branding = branding;
    }

    ResponseEntity<byte[]> download(Format format, Locale locale, String scope, LocalDate from, LocalDate to,
                                    Filters filters, List<Entry> rows) throws IOException {
        boolean ru = "ru".equals(locale.getLanguage());
        var totals = new TreeMap<String, Total>();
        for (var row : rows) totals.merge(row.currency, new Total(row.gross,row.refunded,row.transactions), Total::plus);
        var metadata = List.of(
                label("Davr", "Период", ru) + ": " + date(from) + " — " + date(to) + " (Asia/Tashkent)",
                label("Ko‘rinish", "Представление", ru) + ": " + scope(scope,ru),
                label("Usul", "Способ", ru) + ": " + method(filters.method == null ? null : filters.method.name(), ru)
                        + " | " + label("Holat", "Статус", ru) + ": " + state(filters.status == null ? null : filters.status.name(),ru),
                label("Min / maks summa", "Мин. / макс. сумма", ru) + ": " + number(filters.min) + " / " + number(filters.max)
                        + " | " + label("Valyuta", "Валюта", ru) + ": " + date(filters.currency),
                label("Qidiruv filtri", "Фильтр поиска", ru) + ": "
                        + (filters.search ? label("Qo‘llangan", "Применён", ru) : "—"));
        var content = format == Format.XLSX ? excel(ru,metadata,totals,rows) : pdf(ru,metadata,totals,rows);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("oson-market-finance." + format.name().toLowerCase(Locale.ROOT)).build().toString())
                .header("X-Content-Type-Options","nosniff")
                .contentType(format == Format.XLSX
                        ? MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                        : MediaType.APPLICATION_PDF).body(content);
    }

    private static byte[] excel(boolean ru, List<String> metadata, Map<String, Total> totals, List<Entry> rows) throws IOException {
        try (var book = new SXSSFWorkbook(); var output = new ByteArrayOutputStream()) {
            var heading = book.createCellStyle();
            var font = book.createFont();
            font.setBold(true);
            font.setColor(IndexedColors.WHITE.getIndex());
            heading.setFont(font);
            heading.setFillForegroundColor(IndexedColors.DARK_GREEN.getIndex());
            heading.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            CellStyle money = book.createCellStyle();
            money.setDataFormat(book.createDataFormat().getFormat("#,##0.00;[Red]-#,##0.00"));
            var summary = book.createSheet(label("Jami", "Итоги", ru));
            summary.setColumnWidth(0, 36 * 256);
            for (int i=1;i<5;i++) summary.setColumnWidth(i, 22*256);
            excelRow(summary.createRow(0), heading, money, "Oson Market", label("Moliyaviy hisobot","Финансовый отчёт",ru));
            for (int i=0;i<metadata.size();i++) {
                excelRow(summary.createRow(i+2), null, money, metadata.get(i));
            }
            int index = metadata.size()+3;
            excelRow(summary.createRow(index++),heading,money,(Object[])totalHeaders(ru));
            for (var item:totals.entrySet()) {
                var total = item.getValue();
                excelRow(summary.createRow(index++),null,money,item.getKey(),total.gross,total.refunded,
                        total.gross.subtract(total.refunded),total.transactions);
            }
            int sheetIndex=0;
            org.apache.poi.ss.usermodel.Sheet detail = null;
            int rowIndex=0;
            for (var item:rows) {
                if (detail == null || rowIndex == 1_048_576) {
                    detail = detailSheet(book, ru, ++sheetIndex, heading, money);
                    rowIndex = 1;
                }
                var cells = detailValues(item,ru);
                excelRow(detail.createRow(rowIndex++),null,money,cells[0],cells[1],cells[2],cells[3],item.amount,cells[5],
                        cells[6],cells[7],item.gross,item.refunded,item.gross.subtract(item.refunded),item.transactions);
            }
            if (detail == null) detailSheet(book, ru, 1, heading, money);
            book.write(output);
            return output.toByteArray();
        }
    }

    private static org.apache.poi.ss.usermodel.Sheet detailSheet(SXSSFWorkbook book, boolean ru, int number,
                                                                CellStyle heading, CellStyle money) {
        var sheet = book.createSheet(label("Yozuvlar","Операции",ru) + (number == 1 ? "" : " " + number));
        var columns = detailHeaders(ru);
        for (int i=0;i<columns.length;i++) sheet.setColumnWidth(i,(i==2?40:i==0?20:22)*256);
        sheet.createFreezePane(0,1);
        excelRow(sheet.createRow(0),heading,money,(Object[])columns);
        return sheet;
    }

    private static void excelRow(org.apache.poi.ss.usermodel.Row row, CellStyle style, CellStyle money, Object... values) {
        for (int i=0;i<values.length;i++) {
            var cell=row.createCell(i);
            Object value=values[i];
            if (value instanceof BigDecimal amount && amount.stripTrailingZeros().precision() <= 15) {
                cell.setCellValue(amount.doubleValue());
                cell.setCellStyle(money);
            } else if (value instanceof Long count) {
                cell.setCellValue(count);
            } else {
                cell.setCellValue(value instanceof BigDecimal amount ? amount.toPlainString() : value.toString());
            }
            if (style!=null) cell.setCellStyle(style);
        }
    }

    private byte[] pdf(boolean ru, List<String> metadata, Map<String,Total> totals, List<Entry> rows) throws IOException {
        byte[] logo=branding.logoForDocuments();
        if (logo==null) {
            try (var resource=new ClassPathResource("branding/llogo.png").getInputStream()) {
                logo=resource.readAllBytes();
            }
        }
        try (var document=new PDDocument(); var output=new ByteArrayOutputStream();
             var fontStream=Loader.class.getResourceAsStream("/org/apache/pdfbox/resources/ttf/LiberationSans-Regular.ttf")) {
            if (fontStream==null) throw new IOException("PDF font missing");
            var image=PDImageXObject.createFromByteArray(document,logo,"Oson Market");
            try (var page=new Layout(document,PDType0Font.load(document,fontStream),image,ru)) {
                page.start();
                for (var item:metadata) page.line(item);
                int[] totalWidths={82,125,125,125,100};
                page.table(totalWidths,totalHeaders(ru));
                for (var item:totals.entrySet()) {
                    var itemTotal=item.getValue();
                    page.row(item.getKey(),number(itemTotal.gross),number(itemTotal.refunded),
                            number(itemTotal.gross.subtract(itemTotal.refunded)),Long.toString(itemTotal.transactions));
                }
                page.line("");
                page.table(new int[]{70,90,176,34,70,56,95,95},
                        java.util.Arrays.copyOf(detailHeaders(ru),8));
                for (var row:rows) page.row(java.util.Arrays.copyOf(detailValues(row,ru),8));
                if (rows.isEmpty()) page.line(label("Yozuvlar mavjud emas", "Нет записей",ru));
            }
            document.save(output);
            return output.toByteArray();
        }
    }

    private static final class Layout implements AutoCloseable {
        private final PDDocument document;
        private final PDType0Font font;
        private final PDImageXObject logo;
        private final boolean ru;
        private PDPageContentStream out;
        private int[] widths;
        private String[] headings;
        private float y;

        Layout(PDDocument document, PDType0Font font, PDImageXObject logo, boolean ru) {
            this.document=document;
            this.font=font;
            this.logo=logo;
            this.ru=ru;
        }

        void start() throws IOException {
            close();
            var page=new PDPage(new PDRectangle(PDRectangle.A4.getHeight(),PDRectangle.A4.getWidth()));
            document.addPage(page);
            out=new PDPageContentStream(document,page);
            float scale=Math.min(72f/logo.getWidth(),35f/logo.getHeight());
            out.drawImage(logo,32,541,logo.getWidth()*scale,logo.getHeight()*scale);
            text("Oson Market · " + label("Moliyaviy hisobot","Финансовый отчёт",ru),111,552,19,new Color(20,83,45));
            text(Integer.toString(document.getNumberOfPages()),790,24,9,new Color(71,85,105));
            y=515;
        }

        void line(String value) throws IOException {
            if (y<50) start();
            text(value,36,y,10,new Color(51,65,85));
            y-=17;
        }

        void table(int[] columnWidths,String[] labels) throws IOException {
            widths=columnWidths;
            headings=labels;
            if (y<76) start();
            draw(labels,true);
        }

        void row(String... values) throws IOException {
            if (y<52) {
                start();
                draw(headings,true);
            }
            draw(values,false);
        }

        private void draw(String[] cells,boolean header) throws IOException {
            float x=34;
            if (header) {
                out.setNonStrokingColor(new Color(220,252,231));
                out.addRect(x,y-6,java.util.Arrays.stream(widths).sum(),20);
                out.fill();
            }
            for (int i=0;i<cells.length;i++) {
                String value=safe(cells[i]);
                int size=header?8:9;
                while (size>6 && font.getStringWidth(value)*size/1000 > widths[i]-9) size--;
                while (value.length()>0 && font.getStringWidth(value)*size/1000 > widths[i]-9) {
                    value=value.substring(0,value.length()-1);
                }
                text(value,x+4,y,size,new Color(30,41,59));
                x+=widths[i];
            }
            out.setStrokingColor(new Color(226,232,240));
            out.moveTo(34,y-7);
            out.lineTo(x,y-7);
            out.stroke();
            y-=20;
        }

        private String safe(String value) throws IOException {
            var buffer=new StringBuilder();
            for (int cp:value.codePoints().toArray()) {
                String glyph=Character.isISOControl(cp)?" ":new String(Character.toChars(cp));
                try {
                    font.encode(glyph);
                    buffer.append(glyph);
                } catch (IllegalArgumentException ignored) {
                    buffer.append('?');
                }
            }
            return buffer.toString();
        }

        private void text(String value,float x,float baseline,int size,Color color) throws IOException {
            out.beginText();
            out.setFont(font,size);
            out.setNonStrokingColor(color);
            out.newLineAtOffset(x,baseline);
            out.showText(safe(value));
            out.endText();
        }

        @Override public void close() throws IOException {
            if (out!=null) { out.close(); out=null; }
        }
    }

    static Entry entry(ResultSet rs,int index) throws SQLException {
        var time=rs.getTimestamp("report_at");
        return new Entry(rs.getString("order_number"), rs.getString("transaction_id"),
                rs.getBigDecimal("amount"), rs.getString("currency"),rs.getString("payment_method_code"),
                rs.getString("status"),rs.getString("kind"),time==null?null:time.toInstant(),
                rs.getBigDecimal("gross"),rs.getBigDecimal("refunded"),rs.getLong("transaction_count"));
    }

    private static String[] totalHeaders(boolean ru) {
        return new String[]{label("Valyuta","Валюта",ru),label("Tushum","Поступления",ru),label("Qaytarim","Возвраты",ru),
                label("Sof tushum","Чистые поступления",ru),label("Tranzaksiyalar","Транзакции",ru)};
    }

    private static String[] detailHeaders(boolean ru) {
        return new String[]{label("Sana va vaqt","Дата и время",ru),label("Buyurtma raqami","Номер заказа",ru),
                label("Tranzaksiya raqami","Номер транзакции",ru),label("Valyuta","Валюта",ru),label("Summa","Сумма",ru),
                label("Usul","Способ",ru),label("Holat","Статус",ru),label("Amal","Операция",ru),
                label("Tushum","Поступления",ru),label("Qaytarim","Возвраты",ru),label("Sof tushum","Чистые поступления",ru),
                label("Tranzaksiyalar","Транзакции",ru)};
    }

    private static String[] detailValues(Entry row,boolean ru) {
        return new String[]{row.at==null?"—":DATE.format(row.at),date(row.orderNumber),date(row.transactionId),row.currency,
                number(row.amount),method(row.method,ru),state(row.status,ru),kind(row.kind,ru)};
    }

    private static String scope(String scope,boolean ru) {
        return switch (scope) {
            case "APPLICATIONS" -> label("To‘lov arizalari","Заявки на оплату",ru);
            case "LEDGER" -> label("Moliyaviy yozuvlar","Финансовые записи",ru);
            case "TODAY" -> label("Bugun","Сегодня",ru);
            case "WEEK" -> label("Shu hafta","Эта неделя",ru);
            case "MONTH" -> label("Shu oy","Этот месяц",ru);
            case "YEAR" -> label("Shu yil","Этот год",ru);
            default -> label("Tanlangan davr","Выбранный период",ru);
        };
    }

    private static String method(String method,boolean ru) {
        if (method==null) return "—";
        return "CASH".equals(method)?label("Naqd pul","Наличные",ru):method;
    }

    private static String state(String state,boolean ru) {
        if (state==null) return "—";
        return switch (state) {
            case "DRAFT" -> label("Boshlangan","Создана",ru);
            case "SUBMITTED" -> label("Yuborilgan","Отправлена",ru);
            case "UNDER_REVIEW" -> label("Tekshiruvda","На проверке",ru);
            case "APPROVED" -> label("Tasdiqlangan","Подтверждена",ru);
            case "REJECTED" -> label("Rad etilgan","Отклонена",ru);
            case "CANCELLED" -> label("Bekor qilingan","Отменена",ru);
            default -> state;
        };
    }

    private static String kind(String kind,boolean ru) {
        if (kind==null) return "—";
        return switch (kind) {
            case "PAYMENT_CAPTURE" -> label("Tushum","Поступление",ru);
            case "REFUND_PAYOUT" -> label("Qaytarim","Возврат",ru);
            case "REVERSAL" -> label("Tuzatish","Корректировка",ru);
            default -> kind;
        };
    }

    private static String label(String uz,String ru,boolean russian) { return russian?ru:uz; }
    private static String date(Object value) { return value==null?"—":value.toString(); }
    private static String number(BigDecimal value) { return value==null?"—":value.setScale(2).toPlainString(); }

    enum Format { XLSX, PDF }
    record Entry(String orderNumber,String transactionId,BigDecimal amount,String currency,String method,String status,
                 String kind,Instant at,BigDecimal gross,BigDecimal refunded,long transactions) {}
    record Filters(boolean search,BigDecimal min,BigDecimal max,PaymentMethodCode method,PaymentStatus status,String currency) {}
    private record Total(BigDecimal gross,BigDecimal refunded,long transactions) {
        Total plus(Total next) { return new Total(gross.add(next.gross),refunded.add(next.refunded),transactions+next.transactions); }
    }
}

