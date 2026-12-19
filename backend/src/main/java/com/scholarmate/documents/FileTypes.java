package com.scholarmate.documents;

import java.util.Arrays;
import java.util.Optional;

/**
 * Works out a file's type from its first bytes. The name and the type the browser sends are
 * ignored: both are easy to fake, so a script renamed to marks.pdf is still refused.
 */
public final class FileTypes {

    public static final String PDF = "application/pdf";
    public static final String JPEG = "image/jpeg";
    public static final String PNG = "image/png";

    /** How many leading bytes {@link #detect} needs. */
    public static final int HEADER_LENGTH = 8;

    private static final byte[] PDF_MAGIC = {'%', 'P', 'D', 'F', '-'};
    private static final byte[] JPEG_MAGIC = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF};
    private static final byte[] PNG_MAGIC = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'};

    private FileTypes() {
    }

    /** The type of a PDF, JPEG or PNG file; empty for anything else. */
    public static Optional<String> detect(byte[] header) {
        if (startsWith(header, PDF_MAGIC)) {
            return Optional.of(PDF);
        }
        if (startsWith(header, JPEG_MAGIC)) {
            return Optional.of(JPEG);
        }
        if (startsWith(header, PNG_MAGIC)) {
            return Optional.of(PNG);
        }
        return Optional.empty();
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        return data.length >= prefix.length && Arrays.equals(data, 0, prefix.length, prefix, 0, prefix.length);
    }
}
