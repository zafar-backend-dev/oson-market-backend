package uz.osonmarket;

import java.awt.GraphicsEnvironment;
import java.lang.management.ManagementFactory;
import java.security.SecureRandom;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.Map;
import javax.swing.JOptionPane;
import javax.swing.JPasswordField;
import javax.swing.SwingUtilities;
import org.springframework.context.ApplicationContextInitializer;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.Profiles;

final class LocalIdeStartup implements ApplicationContextInitializer<ConfigurableApplicationContext> {
    static boolean launchedFromIdea() {
        return Boolean.getBoolean("osonmarket.ide") || ManagementFactory.getRuntimeMXBean().getInputArguments()
                .stream().anyMatch(arg -> arg.startsWith("-javaagent:") && arg.contains("idea_rt.jar"));
    }

    @Override
    public void initialize(ConfigurableApplicationContext context) {
        var env = context.getEnvironment();
        if (!env.acceptsProfiles(Profiles.of("local-test"))) return;
        Map<String, Object> settings = new HashMap<>();
        String url = "jdbc:postgresql://localhost:5432/osonmarket_local_test";
        settings.put("spring.datasource.url", url);
        settings.put("spring.datasource.username", "postgres");
        settings.put("spring.flyway.enabled", false);
        settings.put("spring.jpa.hibernate.ddl-auto", "validate");
        settings.put("server.address", "127.0.0.1");
        settings.put("server.port", 8080);
        settings.put("app.outbound-enabled", false);
        settings.put("app.push.credentials-file", "");
        settings.put("app.order-telegram.bot-token", "");
        settings.put("app.default-admin.username", "");
        for (String account : new String[]{"primary", "deletion"}) {
            settings.put("app.reviewer-test-provision." + account + "-email", "");
            settings.put("app.reviewer-test-provision." + account + "-password", "");
        }

        String password = env.getProperty("local.postgres.password");
        if (password == null || password.isEmpty()) password = env.getProperty("DB_PASSWORD");
        if (password == null || password.isEmpty()) password = askPassword();
        settings.put("spring.datasource.password", password);
        verifyMigrations(url, password);

        String jwt = env.getProperty("local.jwt.secret");
        if (jwt == null || jwt.isBlank()) {
            byte[] random = new byte[32];
            new SecureRandom().nextBytes(random);
            jwt = HexFormat.of().formatHex(random);
            Arrays.fill(random, (byte) 0);
        }
        settings.put("jwt.secret", jwt);
        env.getPropertySources().addFirst(new MapPropertySource("isolatedLocalConfiguration", settings));
    }

    private static void verifyMigrations(String url, String password) {
        String jdbcUrl = url + "?connectTimeout=4";
        java.util.List<String> missing;
        try (var connection = DriverManager.getConnection(jdbcUrl, "postgres", password);
             var statement = connection.createStatement()) {
            connection.setReadOnly(true);
            missing = missingMigrations(statement);
        } catch (SQLException failure) {
            throw new IllegalStateException("Local PostgreSQL preflight failed (SQLState: "
                    + failure.getSQLState() + "). Expected postgres on localhost:5432/osonmarket_local_test.");
        }
        if (missing.isEmpty()) return;
        if (missing.size() != 7 || !launchedFromIdea() || GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Local payment migration objects missing: " + String.join(", ", missing));
        }
        confirmMigrations();
        applyMigrations(jdbcUrl, password, missing);
    }

    private static java.util.List<String> missingMigrations(java.sql.Statement statement) throws SQLException {
        var missing = new ArrayList<String>();
        try (var rows = statement.executeQuery("""
                SELECT date, applied
                FROM (VALUES
                    ('20261229', to_regclass('public.electronic_payment_settings') IS NOT NULL AND EXISTS (
                        SELECT FROM pg_constraint WHERE conrelid = to_regclass('public.payments')
                        AND conname = 'payment_electronic_system_matches_method')),
                    ('20261230', to_regclass('public.hamyon_payment_attempts') IS NOT NULL),
                    ('20261231', to_regprocedure('public.advance_hamyon_queue()') IS NOT NULL),
                    ('20270101', EXISTS (SELECT FROM pg_constraint
                        WHERE conrelid = to_regclass('public.hamyon_payment_attempts')
                        AND conname = 'hamyon_status_provider_times_check')),
                    ('20270102', EXISTS (SELECT FROM pg_constraint
                        WHERE conrelid = to_regclass('public.hamyon_payment_attempts')
                        AND conname = 'hamyon_prepare_receipt_check')),
                    ('20270103', EXISTS (SELECT FROM pg_constraint
                        WHERE conrelid = to_regclass('public.hamyon_payment_attempts')
                        AND conname = 'hamyon_bank_attribution_required')),
                    ('20270104', EXISTS (SELECT FROM pg_trigger
                        WHERE tgrelid = to_regclass('public.hamyon_payment_attempts')
                        AND tgname = 'hamyon_admin_update' AND tgenabled <> 'D'))
                ) migration(date, applied)
                ORDER BY date
                """)) {
            while (rows.next()) {
                if (!rows.getBoolean("applied")) missing.add(rows.getString("date"));
            }
        }
        return missing;
    }

    private static void confirmMigrations() {
        boolean[] approved = {false};
        Runnable prompt = () -> approved[0] = JOptionPane.showConfirmDialog(null,
                "osonmarket_local_test bazasiga 7 ta mahalliy migratsiya qo‘llansinmi?\n"
                        + "11 ta tarixiy to‘lov va moliyaviy yozuvlar tekshiriladi.",
                "Oson Market — mahalliy migratsiya", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE) == JOptionPane.OK_OPTION;
        try {
            if (SwingUtilities.isEventDispatchThread()) prompt.run();
            else SwingUtilities.invokeAndWait(prompt);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Local migration confirmation interrupted");
        } catch (java.lang.reflect.InvocationTargetException failure) {
            throw new IllegalStateException("Local migration confirmation unavailable");
        }
        if (!approved[0]) throw new IllegalStateException("Local migration cancelled");
    }

    private static void applyMigrations(String url, String password, java.util.List<String> expected) {
        String stage = "preflight";
        try (var connection = DriverManager.getConnection(url, "postgres", password);
             var statement = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                statement.execute("SET LOCAL lock_timeout = '5s'");
                statement.execute("""
                        DO $check$
                        BEGIN
                            IF current_database() <> 'osonmarket_local_test' THEN
                                RAISE EXCEPTION 'Unexpected database target';
                            END IF;
                        END
                        $check$;
                        LOCK TABLE public.payments, public.payment_transactions IN ACCESS EXCLUSIVE MODE;
                        CREATE TEMP TABLE prior_payments AS SELECT to_jsonb(p) - 'electronic_system' AS row_data FROM public.payments p;
                        CREATE TEMP TABLE prior_transactions AS SELECT to_jsonb(t) AS row_data FROM public.payment_transactions t;
                        DO $check$
                        BEGIN
                            IF (SELECT count(*) FROM prior_payments) <> 11 THEN
                                RAISE EXCEPTION 'Expected 11 historical payments';
                            END IF;
                        END
                        $check$;
                        """);
                if (!missingMigrations(statement).equals(expected)) {
                    throw new IllegalStateException("Local migration state changed, rerun startup");
                }
                for (String migration : java.util.List.of(
                        "20261229_electronic_payment_settings.sql",
                        "20261230_hamyon_payment_attempts.sql",
                        "20261231_hamyon_payment_queue.sql",
                        "20270101_hamyon_payment_status.sql",
                        "20270102_hamyon_webhook_receipts.sql",
                        "20270103_hamyon_review_guard.sql",
                        "20270104_hamyon_admin_updates.sql")) {
                    stage = migration;
                    try (var resource = LocalIdeStartup.class.getResourceAsStream("/db/manual/" + migration)) {
                        if (resource == null) throw new IllegalStateException("Missing migration resource: " + migration);
                        String sql = new String(resource.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8).strip();
                        if (!sql.startsWith("BEGIN;") || !sql.endsWith("COMMIT;")) {
                            throw new IllegalStateException("Unexpected transaction wrapper: " + migration);
                        }
                        statement.execute(sql.substring(6, sql.length() - 7));
                    }
                }
                stage = "preservation check";
                statement.execute("""
                        DO $check$
                        BEGIN
                            IF EXISTS (
                                (SELECT row_data FROM prior_payments EXCEPT ALL SELECT to_jsonb(p) - 'electronic_system' FROM public.payments p)
                                UNION ALL
                                (SELECT to_jsonb(p) - 'electronic_system' FROM public.payments p EXCEPT ALL SELECT row_data FROM prior_payments)
                            ) OR EXISTS (
                                (SELECT row_data FROM prior_transactions EXCEPT ALL SELECT to_jsonb(t) FROM public.payment_transactions t)
                                UNION ALL
                                (SELECT to_jsonb(t) FROM public.payment_transactions t EXCEPT ALL SELECT row_data FROM prior_transactions)
                            ) THEN
                                RAISE EXCEPTION 'Historical financial records changed';
                            END IF;
                        END
                        $check$;
                        """);
                if (!missingMigrations(statement).isEmpty()) {
                    throw new IllegalStateException("Local migration verification failed");
                }
                connection.commit();
            } catch (SQLException | java.io.IOException | RuntimeException failure) {
                connection.rollback();
                throw failure;
            }
        } catch (SQLException failure) {
            throw new IllegalStateException("Local migrations rolled back at " + stage + " (SQLState: " + failure.getSQLState() + ").");
        } catch (java.io.IOException failure) {
            throw new IllegalStateException("Local migration resource could not be read.");
        }
    }

    private static String askPassword() {
        if (!launchedFromIdea() || GraphicsEnvironment.isHeadless()) {
            throw new IllegalStateException("Local PostgreSQL password unavailable. Set DB_PASSWORD in a secure local environment.");
        }
        String[] result = new String[1];
        Runnable prompt = () -> {
            JPasswordField field = new JPasswordField(24);
            int choice = JOptionPane.showConfirmDialog(null, new Object[]{
                    "Local PostgreSQL — postgres / osonmarket_local_test", field
            }, "Oson Market", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            char[] password = field.getPassword();
            try {
                if (choice == JOptionPane.OK_OPTION && password.length > 0) result[0] = new String(password);
            } finally {
                Arrays.fill(password, '\0');
                field.setText("");
            }
        };
        try {
            if (SwingUtilities.isEventDispatchThread()) prompt.run();
            else SwingUtilities.invokeAndWait(prompt);
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Local password prompt interrupted");
        } catch (java.lang.reflect.InvocationTargetException failure) {
            throw new IllegalStateException("Local password prompt unavailable");
        }
        if (result[0] == null) throw new IllegalStateException("Local PostgreSQL password entry cancelled");
        return result[0];
    }
}
