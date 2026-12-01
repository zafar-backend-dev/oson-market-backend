package uz.osonmarket.auth.service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import uz.osonmarket.auth.persistence.AuthLocks;
import uz.osonmarket.chat.SystemMessages;

@Component
public class AccountSecurityNotices {
    private final JdbcTemplate db;
    private final AuthLocks locks;
    private final SystemMessages messages;

    public AccountSecurityNotices(JdbcTemplate db, AuthLocks locks, SystemMessages messages) {
        this.db = db;
        this.locks = locks;
        this.messages = messages;
    }

    public void send(UUID owner, Event event) {
        messages.send(owner, event.content);
    }

    @Transactional
    public void rememberDevice(UUID owner, UUID installation) {
        locks.lock("account-device:" + owner);
        boolean knownAccountDevice = Boolean.TRUE.equals(db.queryForObject(
                "SELECT EXISTS(SELECT 1 FROM account_security_devices WHERE user_id = ?)", Boolean.class, owner));
        int inserted = db.update("""
                INSERT INTO account_security_devices(user_id, device_hash)
                SELECT id, ? FROM users WHERE id = ? AND role = 'USER'
                ON CONFLICT DO NOTHING
                """, fingerprint(installation), owner);
        if (inserted == 1 && knownAccountDevice) send(owner, Event.NEW_DEVICE);
    }

    private static byte[] fingerprint(UUID installation) {
        try {
            return MessageDigest.getInstance("SHA-256")
                    .digest(installation.toString().getBytes(StandardCharsets.US_ASCII));
        } catch (NoSuchAlgorithmException error) {
            throw new IllegalStateException(error);
        }
    }

    public enum Event {
        SIGN_UP("Ro‘yxatdan o‘tish yakunlandi", "Регистрация завершена",
                "Oson Market hisobingiz muvaffaqiyatli yaratildi.", "Ваш аккаунт Oson Market успешно создан."),
        SIGN_IN("Hisobga kirildi", "Вход в аккаунт",
                "Oson Market hisobingizga muvaffaqiyatli kirildi. Bu siz bo‘lmasangiz, parolingizni almashtiring.",
                "Выполнен вход в ваш аккаунт Oson Market. Если это были не вы, смените пароль."),
        NEW_DEVICE("Yangi qurilmadan kirildi", "Вход с нового устройства",
                "Hisobingizga avval qayd etilmagan brauzer yoki ilovadan kirildi. Bu siz bo‘lmasangiz, parolingizni almashtiring.",
                "В ваш аккаунт вошли из ранее неизвестного браузера или приложения. Если это были не вы, смените пароль."),
        PASSWORD_CHANGED("Parol o‘zgartirildi", "Пароль изменён",
                "Hisobingiz paroli muvaffaqiyatli o‘zgartirildi.", "Пароль вашего аккаунта успешно изменён."),
        PASSWORD_RESET("Parol tiklandi", "Пароль восстановлен",
                "Hisobingiz paroli muvaffaqiyatli tiklandi.", "Пароль вашего аккаунта успешно восстановлен."),
        EMAIL_CHANGED("Email manzili o‘zgartirildi", "Адрес электронной почты изменён",
                "Hisobingizga bog‘langan elektron pochta manzili yangilandi.",
                "Адрес электронной почты, связанный с вашим аккаунтом, обновлён."),
        PHONE_CHANGED("Telefon raqami o‘zgartirildi", "Номер телефона изменён",
                "Hisobingizga bog‘langan telefon ma’lumoti yangilandi.",
                "Данные телефона, связанного с вашим аккаунтом, обновлены.");

        private final SystemMessages.Content content;

        Event(String titleUz, String titleRu, String bodyUz, String bodyRu) {
            content = new SystemMessages.Content(titleUz, titleRu, bodyUz, bodyRu);
        }
    }
}

