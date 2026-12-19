package com.scholarmate.documents;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FileTypesTest {

    @Test
    @DisplayName("Recognises PDF, JPEG and PNG by their first bytes")
    void recognises() {
        assertEquals(Optional.of(FileTypes.PDF), FileTypes.detect("%PDF-1.7\n".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.of(FileTypes.JPEG), FileTypes.detect(new byte[] {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0}));
        assertEquals(Optional.of(FileTypes.PNG),
                FileTypes.detect(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n'}));
    }

    @Test
    @DisplayName("Refuses anything else, whatever it is called")
    void refuses() {
        assertEquals(Optional.empty(), FileTypes.detect("<script>alert(1)</script>".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.empty(), FileTypes.detect("MZ\u0090\u0000".getBytes(StandardCharsets.ISO_8859_1)));
        assertEquals(Optional.empty(), FileTypes.detect("%PD".getBytes(StandardCharsets.US_ASCII)));
        assertEquals(Optional.empty(), FileTypes.detect(new byte[0]));
    }
}
