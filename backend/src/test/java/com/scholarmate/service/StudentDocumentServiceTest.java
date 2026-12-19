package com.scholarmate.service;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StudentDocumentServiceTest {

    @Test
    @DisplayName("Keeps only a safe file name from what the browser sends")
    void cleanFileName() {
        assertEquals("marks.pdf", StudentDocumentService.cleanFileName("C:\\Users\\Priya\\marks.pdf"));
        assertEquals("passwd", StudentDocumentService.cleanFileName("../../etc/passwd"));
        assertEquals("income cert.pdf", StudentDocumentService.cleanFileName("income \"cert\u0007\".pdf"));
        assertEquals("document", StudentDocumentService.cleanFileName(null));
        assertEquals("document", StudentDocumentService.cleanFileName("   "));
    }
}
