package uz.osonmarket.advertising.admin;

import java.io.IOException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageCheckedGuardTest {

    @Test
    void returnsResult() throws Exception {

        var guard = new AdvertisementPackagePreviewGuard();

        assertEquals(
            "OK",
            guard.executeChecked(() -> "OK")
        );
    }

    @Test
    void releasesAfterIOException() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(IOException.class, () ->
            guard.executeChecked(() -> {
                throw new IOException("Disconnected");
            })
        );

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void releasesAfterRuntimeException() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(IllegalStateException.class, () ->
            guard.executeChecked(() -> {
                throw new IllegalStateException();
            })
        );

        assertEquals(1, guard.execute(() -> 1));
    }

    @Test
    void releasesAfterError() {

        var guard = new AdvertisementPackagePreviewGuard();

        assertThrows(AssertionError.class, () ->
            guard.executeChecked(() -> {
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
            () -> guard.executeChecked(null)
        );

        assertEquals(1, guard.execute(() -> 1));
    }

    @Test
    void checkedOperationBlocksExistingOperation()
            throws Exception {

        var guard = new AdvertisementPackagePreviewGuard();

        guard.executeChecked(() -> {

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.execute(() -> "Blocked")
            );

            return null;
        });

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void existingOperationBlocksCheckedOperation() {

        var guard = new AdvertisementPackagePreviewGuard();

        guard.execute(() -> {

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.executeChecked(() -> "Blocked")
            );

            return null;
        });

        assertEquals("OK", guard.execute(() -> "OK"));
    }

    @Test
    void checkedOperationBlocksParallelRequest()
            throws Exception {

        var guard = new AdvertisementPackagePreviewGuard();

        var entered = new CountDownLatch(1);
        var release = new CountDownLatch(1);

        var executor = Executors.newSingleThreadExecutor();

        try {

            var first = executor.submit(() ->
                guard.executeChecked(() -> {

                    entered.countDown();

                    if (!release.await(5, TimeUnit.SECONDS)) {
                        throw new IOException("Test timeout");
                    }

                    return "Completed";
                })
            );

            assertTrue(
                entered.await(5, TimeUnit.SECONDS)
            );

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.executeChecked(() -> "Blocked")
            );

            assertThrows(
                AdvertisementPackagePreviewGuard
                    .PreviewBusyException.class,
                () -> guard.execute(() -> "Blocked")
            );

            release.countDown();

            assertEquals(
                "Completed",
                first.get(5, TimeUnit.SECONDS)
            );

            assertEquals(
                "Recovered",
                guard.executeChecked(() -> "Recovered")
            );
        }
        finally {
            release.countDown();
            executor.shutdownNow();
        }
    }
}