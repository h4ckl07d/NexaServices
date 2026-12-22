package com.nexaservices.document;

import com.nexaservices.common.PageResponse;
import com.nexaservices.document.dto.DocumentResponse;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface DocumentService {
    record DocumentDownload(DocumentResponse metadata, Resource resource) { }

    PageResponse<DocumentResponse> listOwn(UUID ownerId, Pageable pageable);
    DocumentResponse getMetadata(UUID documentId, UUID callerId, boolean admin);
    Resource download(UUID documentId, UUID callerId, String requestIp);
    DocumentDownload downloadByReference(String reference, UUID callerId, String requestIp);
    DocumentResponse upload(MultipartFile file, UUID ownerId, String displayName);
    void delete(UUID documentId);
    void deleteOwned(UUID documentId, UUID ownerId);
}
