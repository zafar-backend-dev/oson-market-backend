package uz.osonmarket.advertising.admin;

import java.nio.ByteBuffer;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class AdvertisementPackageMp4StructureTest {

    private byte[] validFixture() {

        return ByteBuffer.allocate(34)

            // ftyp: 16 bytes
            .putInt(16)
            .putInt(0x66747970)
            .putInt(0x69736f6d)
            .putInt(0)

            // moov: 9 bytes
            .putInt(9)
            .putInt(0x6d6f6f76)
            .put((byte) 1)

            // mdat: 9 bytes
            .putInt(9)
            .putInt(0x6d646174)
            .put((byte) 1)

            .array();
    }

    @Test
    void acceptsStructuralMp4Fixture() {

        byte[] bytes = validFixture();

        assertEquals(34, bytes.length);

        assertDoesNotThrow(() ->
            AdvertisementPackageFilePolicy.validateFile(
                "banner.mp4",
                bytes
            )
        );
    }

    @Test
    void rejectsEmptyMovieBox() {

        byte[] bytes = ByteBuffer.allocate(33)
            .putInt(16)
            .putInt(0x66747970)
            .putInt(0x69736f6d)
            .putInt(0)
            .putInt(8)
            .putInt(0x6d6f6f76)
            .putInt(9)
            .putInt(0x6d646174)
            .put((byte) 1)
            .array();

        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementPackageFilePolicy.validateFile(
                "banner.mp4",
                bytes
            )
        );
    }

    @Test
    void rejectsEmptyMediaBox() {

        byte[] bytes = ByteBuffer.allocate(33)
            .putInt(16)
            .putInt(0x66747970)
            .putInt(0x69736f6d)
            .putInt(0)
            .putInt(9)
            .putInt(0x6d6f6f76)
            .put((byte) 1)
            .putInt(8)
            .putInt(0x6d646174)
            .array();

        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementPackageFilePolicy.validateFile(
                "banner.mp4",
                bytes
            )
        );
    }

    @Test
    void rejectsTruncatedMp4() {

        byte[] bytes = java.util.Arrays.copyOf(
            validFixture(), 33
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> AdvertisementPackageFilePolicy.validateFile(
                "banner.mp4",
                bytes
            )
        );
    }
}