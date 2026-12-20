package uz.osonmarket.advertising.admin;

import java.util.Objects;
import java.util.concurrent.Semaphore;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;

@Component
final class AdvertisementPackagePreviewGuard {

    private final Semaphore permits =
        new Semaphore(1);

    <T> T execute(Supplier<T> operation) {

        Objects.requireNonNull(operation);

        if (!permits.tryAcquire()) {
            throw new PreviewBusyException();
        }

        try {
            return operation.get();
        }
        finally {
            permits.release();
        }
    }

    @FunctionalInterface
    interface CheckedOperation<T, E extends Exception> {

        T run() throws E;
    }

    <T, E extends Exception> T executeChecked(
            CheckedOperation<T, E> operation) throws E {

        Objects.requireNonNull(operation);

        if (!permits.tryAcquire()) {
            throw new PreviewBusyException();
        }

        try {
            return operation.run();
        }
        finally {
            permits.release();
        }
    }

    static final class PreviewBusyException
            extends RuntimeException {

        PreviewBusyException() {
            super("Advertisement preview is busy");
        }
    }
}