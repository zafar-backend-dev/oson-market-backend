package uz.osonmarket.advertising.admin;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackagePreviewGuardTest {

    @Test
    void returnsOperationResult() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertEquals(
            "Preview",
            guard.execute(() -> "Preview")
        );
    }

    @Test
    void allowsSequentialOperations() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertEquals(1, guard.execute(() -> 1));
        assertEquals(2, guard.execute(() -> 2));
    }

    @Test
    void releasesPermitAfterException() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(
            IllegalArgumentException.class,
            () -> guard.execute(() -> {
                throw new IllegalArgumentException();
            })
        );

        assertEquals(
            "Recovered",
            guard.execute(() -> "Recovered")
        );
    }

    @Test
    void releasesPermitAfterError() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(
            AssertionError.class,
            () -> guard.execute(() -> {
                throw new AssertionError();
            })
        );

        assertEquals(1, guard.execute(() -> 1));
    }

    @Test
    void rejectsNullOperation() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(
            NullPointerException.class,
            () -> guard.execute(null)
        );

        assertEquals(1, guard.execute(() -> 1));
    }

    @Test
    void rejectsNestedOperation() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(
            AdvertisementPackagePreviewGuard
                .PreviewBusyException.class,
            () -> guard.execute(
                () -> guard.execute(() -> "Nested")
            )
        );

        assertEquals(1, guard.execute(() -> 1));
    }

    @Test
    void rejectsConcurrentOperation()
            throws Exception {

        var guard = new AdvertisementPackagePreviewGuard();

        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);

        var executed = new AtomicBoolean(false);

        var executor =
            Executors.newSingleThreadExecutor();

        try {

            var first = executor.submit(
                () -> guard.execute(() -> {

                    entered.countDown();

                    try {
                        if (!release.await(
                                5, TimeUnit.SECONDS)) {

                            throw new IllegalStateException(
                                "Test timeout"
                            );
                        }
                    }
                    catch (InterruptedException error) {

                        Thread.currentThread().interrupt();

                        throw new IllegalStateException(
                            error
                        );
                    }

                    return "First";
                })
            );

            assertTrue(
                entered.await(5, TimeUnit.SECONDS)
            );

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.execute(() -> {

                    executed.set(true);

                    return "Second";
                })
            );

            assertFalse(executed.get());

            release.countDown();

            assertEquals(
                "First",
                first.get(5, TimeUnit.SECONDS)
            );

            assertEquals(
                "Recovered",
                guard.execute(() -> "Recovered")
            );
        }
        finally {
            release.countDown();
            executor.shutdownNow();
        }
    }
}