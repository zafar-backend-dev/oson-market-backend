package uz.osonmarket.payment;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.Locale;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.api.AuthException;

@Service
public class AdminBankCardService {
    private static final Set<String> COUNTRIES = Set.of(Locale.getISOCountries());
    private final PaymentBankCardRepository cards;
    private final PaymentMethodRepository methods;
    private final BankCardCrypto crypto;
    private final JdbcTemplate jdbc;

    public AdminBankCardService(PaymentBankCardRepository cards, PaymentMethodRepository methods,
                                BankCardCrypto crypto, JdbcTemplate jdbc) {
        this.cards = cards;
        this.methods = methods;
        this.crypto = crypto;
        this.jdbc = jdbc;
    }

    @Transactional(readOnly = true)
    public List<AdminBankCardDto.Card> list() {
        return cards.findAllByOrderByCreatedAtDescIdDesc().stream().map(AdminBankCardService::view).toList();
    }

    @Transactional
    public AdminBankCardDto.Card add(AdminBankCardDto.Create input) {
        PaymentMethodCode code = input.method();
        BankCardDetails details = validate(input.details());
        String number = normalize(code, input.cardNumber());
        byte[] hash = reserveNumber(number);
        PaymentMethod method = methods.findByCode(code).orElseGet(() -> createMethod(code));
        return view(insert(method, input.bankName().strip(), input.cardLabel().strip(),
                UUID.randomUUID(), true, number, hash, Instant.now(), details));
    }

    @Transactional
    public AdminBankCardDto.Card edit(UUID id, AdminBankCardDto.Edit input) {
        PaymentBankCard card = current(id);
        card.bankName = input.bankName().strip();
        card.cardLabel = input.cardLabel().strip();
        card.details = validate(input.details());
        return view(card);
    }

    @Transactional
    public AdminBankCardDto.Card activate(UUID id, boolean active) {
        PaymentBankCard card = current(id);
        var method = org.hibernate.Hibernate.unproxy(card.paymentMethod, PaymentMethod.class);
        methods.lockByCode(method.code).orElseThrow();
        card.active = active;
        return view(card);
    }

    @Transactional
    public AdminBankCardDto.Card replace(UUID id, AdminBankCardDto.Replace input) {
        PaymentBankCard previous = current(id);
        var method = org.hibernate.Hibernate.unproxy(previous.paymentMethod, PaymentMethod.class);
        String number = normalize(method.code, input.cardNumber());
        byte[] hash = reserveNumber(number);
        Instant now = Instant.now();
        PaymentBankCard replacement = insert(method, previous.bankName, previous.cardLabel,
                previous.destinationAccountId, previous.active, number, hash, now,
                previous.details == null ? null : previous.details.snapshot());
        previous.active = false;
        previous.retiredAt = now;
        return view(replacement);
    }

    private PaymentBankCard current(UUID id) {
        PaymentBankCard card = cards.lockById(id)
                .orElseThrow(() -> new AuthException(HttpStatus.NOT_FOUND, "payment.card.notFound"));
        if (card.retiredAt != null) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.card.retired");
        }
        return card;
    }

    private byte[] reserveNumber(String number) {
        byte[] hash = crypto.fingerprint(number);
        // Serialize card additions and replacements, including across application instances.
        jdbc.query("SELECT pg_advisory_xact_lock(20261214, 221)", rs -> null);
        if (cards.existsByPanHmac(hash)) {
            throw new AuthException(HttpStatus.CONFLICT, "payment.card.duplicate");
        }
        return hash;
    }

    private PaymentMethod createMethod(PaymentMethodCode code) {
        PaymentMethod method = new PaymentMethod();
        method.code = code;
        String label = code == PaymentMethodCode.MASTERCARD ? "Mastercard" : code.name();
        method.nameUz = label;
        method.nameRu = label;
        method.createdAt = Instant.now();
        method.updatedAt = method.createdAt;
        return methods.save(method);
    }

    private PaymentBankCard insert(PaymentMethod method, String bank, String label, UUID account,
                                   boolean active, String number, byte[] hash, Instant now, BankCardDetails details) {
        PaymentBankCard card = new PaymentBankCard();
        card.paymentMethod = method;
        card.bankName = bank;
        card.cardLabel = label;
        card.destinationAccountId = account;
        card.active = active;
        card.createdAt = now;
        card.panHmac = hash;
        card.details = details;
        crypto.encrypt(card, number);
        return cards.saveAndFlush(card);
    }

    private static AdminBankCardDto.Card view(PaymentBankCard card) {
        var method = org.hibernate.Hibernate.unproxy(card.paymentMethod, PaymentMethod.class);
        return new AdminBankCardDto.Card(card.id, method.code, card.bankName, card.cardLabel,
                "•••• " + card.panLast4, card.active, card.createdAt, card.retiredAt, AdminBankCardDto.Details.of(card.details));
    }

    private BankCardDetails validate(AdminBankCardDto.Details input) {
        String currency = input.currency().strip().toUpperCase(Locale.ROOT);
        String country = input.country().strip().toUpperCase(Locale.ROOT);
        if (!Boolean.TRUE.equals(jdbc.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM currencies WHERE code = ?)", Boolean.class, currency))) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.card.currency.invalid");
        }
        if (!COUNTRIES.contains(country)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.card.country.invalid");
        }
        BigDecimal minimum = input.minimumAmount();
        BigDecimal maximum = input.maximumAmount();
        if (!validLimit(minimum) || !validLimit(maximum) || (minimum != null && maximum != null && minimum.compareTo(maximum) > 0)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.card.limits.invalid");
        }
        return new BankCardDetails(input.holderName().strip(), currency, country, minimum, maximum,
                optionalText(input.instructionUz()), optionalText(input.instructionRu()));
    }

    private static boolean validLimit(BigDecimal value) {
        return value == null || (value.signum() > 0 && value.stripTrailingZeros().scale() <= 2
                && value.compareTo(new BigDecimal("99999999999999999.99")) <= 0);
    }

    private static String optionalText(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private static String normalize(PaymentMethodCode method, String input) {
        if (method == PaymentMethodCode.CASH) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.card.method.invalid");
        }
        String digits = input.replace(" ", "").replace("-", "");
        boolean validLength = switch (method) {
            case VISA -> digits.length() == 13 || digits.length() == 16 || digits.length() == 19;
            case MASTERCARD, HUMO, UZCARD -> digits.length() == 16;
            case CASH, TEST -> false;
        };
        if (!validLength || !digits.matches("[0-9]+") || !validChecksum(digits)) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "payment.card.number.invalid");
        }
        return digits;
    }

    private static boolean validChecksum(String digits) {
        int sum = 0;
        boolean doubleDigit = false;
        for (int index = digits.length() - 1; index >= 0; index--) {
            int digit = digits.charAt(index) - '0';
            if (doubleDigit) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            doubleDigit = !doubleDigit;
        }
        return sum > 0 && sum % 10 == 0;
    }
}
