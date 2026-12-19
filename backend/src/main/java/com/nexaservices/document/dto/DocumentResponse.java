package com.nexaservices.document.dto;

import com.nexaservices.document.Document;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse(UUID id, String displayName, String mimeType,
                               Long fileSize, Instant createdAt) {
    public static DocumentResponse from(Document document) {
        return new DocumentResponse(document.getId(), document.getDisplayName(), document.getMimeType(),
                document.getFileSize(), document.getCreatedAt());
    }
}
