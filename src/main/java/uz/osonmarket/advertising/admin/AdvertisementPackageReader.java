package uz.osonmarket.advertising.admin;

import java.io.*;
import java.util.*;
import java.util.zip.*;

final class AdvertisementPackageReader {

    private static final int MAX_ARCHIVE = 30 * 1024 * 1024;
    private static final int MAX_TOTAL = 50 * 1024 * 1024;
    private static final int MAX_FILE = 25 * 1024 * 1024;
    private static final int MAX_ENTRIES = 100;

    private static final Set<String> EXTENSIONS = Set.of(
        "html", "css", "js", "png",
        "jpg", "jpeg", "webp", "mp4"
    );

    private AdvertisementPackageReader() {}

    static Map<String, byte[]> read(byte[] archive) {

        if (archive == null
                || archive.length == 0
                || archive.length > MAX_ARCHIVE) {
            throw invalid();
        }

        Map<String, byte[]> files = new LinkedHashMap<>();
        Set<String> names = new HashSet<>();

        int total = 0;
        int count = 0;

        try (var zip = new ZipInputStream(
                new ByteArrayInputStream(archive))) {

            ZipEntry entry;
            byte[] buffer = new byte[8192];

            while ((entry = zip.getNextEntry()) != null) {

                if (++count > MAX_ENTRIES) {
                    throw invalid();
                }

                String name = entry.getName();

                if (entry.isDirectory()
                        && name.endsWith("/")) {
                    name = name.substring(
                        0, name.length() - 1
                    );
                }

                validatePath(name);

                if (!names.add(
                        name.toLowerCase(Locale.ROOT))) {
                    throw invalid();
                }

                if (entry.isDirectory()) {
                    if (zip.read() != -1) {
                        throw invalid();
                    }
                    zip.closeEntry();
                    continue;
                }

                int dot = name.lastIndexOf('.');

                if (dot < 0 || !EXTENSIONS.contains(
                        name.substring(dot + 1)
                            .toLowerCase(Locale.ROOT))) {
                    throw invalid();
                }

                if (entry.getSize() > MAX_FILE) {
                    throw invalid();
                }

                var output = new ByteArrayOutputStream();

                int length;

                while ((length = zip.read(buffer)) != -1) {

                    if (length > MAX_FILE - output.size()
                            || length > MAX_TOTAL - total) {
                        throw invalid();
                    }

                    output.write(buffer, 0, length);
                    total += length;
                }

                if (output.size() == 0) {
                    throw invalid();
                }

                files.put(name, output.toByteArray());

                zip.closeEntry();
            }

        } catch (IOException ex) {
            throw invalid();
        }

        if (!files.containsKey("index.html")) {
            throw invalid();
        }

        for (String name : files.keySet()) {
            int slash = name.indexOf('/');

            while (slash >= 0) {
                String parent = name.substring(0, slash);

                if (files.keySet().stream()
                        .anyMatch(parent::equalsIgnoreCase)) {
                    throw invalid();
                }

                slash = name.indexOf('/', slash + 1);
            }
        }

        return Collections.unmodifiableMap(files);
    }

    private static void validatePath(String name) {

        if (name == null
                || name.isBlank()
                || name.length() > 240
                || name.startsWith("/")
                || name.contains("\\")
                || name.contains(":")) {
            throw invalid();
        }

        String[] parts = name.split("/", -1);

        if (parts.length > 8) {
            throw invalid();
        }

        for (String part : parts) {

            if (!part.matches(
                    "[A-Za-z0-9_-][A-Za-z0-9._-]{0,99}")
                    || part.endsWith(".")) {
                throw invalid();
            }

            String base = part.split("\\.", 2)[0]
                .toUpperCase(Locale.ROOT);

            if (base.matches(
                    "CON|PRN|AUX|NUL|COM[0-9]|LPT[0-9]")) {
                throw invalid();
            }
        }
    }

    private static IllegalArgumentException invalid() {
        return new IllegalArgumentException(
            "Invalid advertisement package"
        );
    }
}