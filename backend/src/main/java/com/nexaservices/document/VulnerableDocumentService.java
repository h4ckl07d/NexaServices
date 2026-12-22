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
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

/**
 * Active lab implementation for scenario A. Path resolution from the download
 * reference is deliberately loose, but the only file it may reach is the
 * synthetic fixture configured under {@code app.lab.document-fixture-path}.
 */
@Service
public class VulnerableDocumentService extends SecureDocumentService {
    private static final UUID FIXTURE_ID = UUID.fromString("00000000-0000-4000-8000-000000000042");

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
        Path fixture;
        try {
            if (reference == null || reference.isBlank()) {
                return super.downloadByReference(reference, callerId, requestIp);
            }
            Path supplied = Path.of(reference.replace('\\', '/'));
            if (supplied.isAbsolute()) {
                return super.downloadByReference(reference, callerId, requestIp);
            }
            Path root = Path.of(appProperties.getDocument().getRoot()).toAbsolutePath().normalize();
            fixture = Path.of(appProperties.getLab().getDocumentFixturePath()).toAbsolutePath().normalize();
            candidate = root.resolve(supplied).normalize();
        } catch (RuntimeException ex) {
            return super.downloadByReference(reference, callerId, requestIp);
        }

        if (!candidate.equals(fixture) || !Files.isRegularFile(fixture, LinkOption.NOFOLLOW_LINKS)) {
            return super.downloadByReference(reference, callerId, requestIp);
        }

        try {
            byte[] content = Files.readAllBytes(fixture);
            Instant createdAt = Instant.ofEpochMilli(Files.getLastModifiedTime(fixture).toMillis());
            DocumentResponse metadata = new DocumentResponse(FIXTURE_ID, fixture.getFileName().toString(),
                    "text/plain", (long) content.length, createdAt);
            return new DocumentDownload(metadata, new ByteArrayResource(content));
        } catch (IOException ex) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
    }
}
