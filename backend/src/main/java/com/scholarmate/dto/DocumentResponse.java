package com.scholarmate.dto;

import com.scholarmate.entity.StudentDocument;

import java.time.Instant;

public record DocumentResponse(Long id, String title, String fileName, String contentType, long sizeBytes,
                               Instant uploadedAt) {

    public static DocumentResponse from(StudentDocument d) {
        return new DocumentResponse(d.getId(), d.getTitle(), d.getOriginalFilename(), d.getContentType(),
                d.getSizeBytes(), d.getUploadedAt());
    }
}
