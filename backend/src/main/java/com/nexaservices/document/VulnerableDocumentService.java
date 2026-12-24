package com.nexaservices.document;

import com.nexaservices.audit.AuditService;
import com.nexaservices.config.AppProperties;
import com.nexaservices.document.dto.DocumentResponse;
import com.nexaservices.user.UserRepository;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/**
 * Active lab implementation for scenario A. Path resolution from the download
 * reference is deliberately vulnerable: relative references are resolved
 * against the document root without containment, and absolute references are
 * also accepted. Any regular file readable by the backend process (for
 * example {@code ../../../etc/passwd}) can be downloaded.
 */
@Service
public class VulnerableDocumentService extends SecureDocumentService {
    private static final UUID TRAVERSAL_ID = UUID.fromString("00000000-0000-4000-8000-000000000042");

    private final AppProperties appProperties;

    public VulnerableDocumentService(DocumentRepository documentRepository,
                                     UserRepository userRepository,
                                     DocumentStorageService storageService,
                                     AuditService auditService,
                                     AppProperties appProperties) {
        super(documentRepository, userRepository, storageService, auditService);
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public DocumentDownload downloadByReference(String reference, UUID callerId, String requestIp) {
        Path candidate;
        try {
            if (reference == null || reference.isBlank()) {
                return super.downloadByReference(reference, callerId, requestIp);
            }
            Path supplied = Path.of(reference.replace('\\', '/'));
            if (supplied.isAbsolute()) {
                candidate = supplied.normalize();
            } else {
                Path root = Path.of(appProperties.getDocument().getRoot()).toAbsolutePath().normalize();
                candidate = root.resolve(supplied).normalize();
            }
        } catch (RuntimeException ex) {
            return super.downloadByReference(reference, callerId, requestIp);
        }

        if (!Files.isRegularFile(candidate)) {
            return super.downloadByReference(reference, callerId, requestIp);
        }

        try {
            byte[] content = Files.readAllBytes(candidate);
            Instant createdAt = Instant.ofEpochMilli(Files.getLastModifiedTime(candidate).toMillis());
            DocumentResponse metadata = new DocumentResponse(TRAVERSAL_ID, candidate.getFileName().toString(),
                    "text/plain", (long) content.length, createdAt);
            return new DocumentDownload(metadata, new ByteArrayResource(content));
        } catch (IOException ex) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
    }
}
