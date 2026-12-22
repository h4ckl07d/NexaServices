package com.nexaservices.document;

import com.nexaservices.audit.AuditService;
import com.nexaservices.common.PageResponse;
import com.nexaservices.document.dto.DocumentResponse;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Shared document implementation retained as a non-bean base class. The lab's
 * only active {@link DocumentService} bean is {@link VulnerableDocumentService}.
 */
public class SecureDocumentService implements DocumentService {
    public static final long MAX_FILE_SIZE = 5L * 1024 * 1024;

    private static final Map<String, String> ALLOWED_TYPES = Map.of(
            "pdf", "application/pdf",
            "png", "image/png",
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
    );

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final DocumentStorageService storageService;
    private final AuditService auditService;

    public SecureDocumentService(DocumentRepository documentRepository, UserRepository userRepository,
                                 DocumentStorageService storageService, AuditService auditService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.storageService = storageService;
        this.auditService = auditService;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DocumentResponse> listOwn(UUID ownerId, Pageable pageable) {
        var page = documentRepository.findByOwner_Id(ownerId, pageable);
        return PageResponse.of(page.getContent().stream().map(DocumentResponse::from).toList(),
                page.getNumber(), page.getSize(), page.getTotalElements());
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getMetadata(UUID documentId, UUID callerId, boolean admin) {
        Document document = findDocument(documentId);
        enforceOwner(document, callerId, admin);
        return DocumentResponse.from(document);
    }

    @Override
    @Transactional
    public Resource download(UUID documentId, UUID callerId, String requestIp) {
        Document document = findDocument(documentId);
        enforceOwner(document, callerId, false);
        Resource resource = storageService.load(document.getStoragePath());
        auditService.record(callerId, "DOCUMENT_DOWNLOAD", "Downloaded document " + documentId, requestIp);
        return resource;
    }

    @Override
    @Transactional
    public DocumentDownload downloadByReference(String reference, UUID callerId, String requestIp) {
        UUID documentId;
        try {
            documentId = UUID.fromString(reference);
        } catch (RuntimeException ex) {
            throw ResourceNotFoundException.of("Document", reference);
        }
        DocumentResponse metadata = getMetadata(documentId, callerId, false);
        Resource resource = download(documentId, callerId, requestIp);
        return new DocumentDownload(metadata, resource);
    }

    @Override
    @Transactional
    public DocumentResponse upload(MultipartFile file, UUID ownerId, String requestedDisplayName) {
        ValidatedUpload upload = validate(file);
        User owner = userRepository.findById(ownerId)
                .orElseThrow(() -> ResourceNotFoundException.of("User", ownerId));
        String displayName = displayName(requestedDisplayName, upload.originalName());
        String storagePath = storageService.store(upload.content(), upload.extension());
        Document document = new Document(UUID.randomUUID(), owner, displayName, storagePath,
                upload.mimeType(), upload.content().length, Instant.now());
        try {
            return DocumentResponse.from(documentRepository.saveAndFlush(document));
        } catch (RuntimeException ex) {
            storageService.delete(storagePath);
            throw ex;
        }
    }

    @Override
    @Transactional
    public void delete(UUID documentId) {
        Document document = findDocument(documentId);
        storageService.delete(document.getStoragePath());
        documentRepository.delete(document);
    }

    @Override
    @Transactional
    public void deleteOwned(UUID documentId, UUID ownerId) {
        Document document = findDocument(documentId);
        enforceOwner(document, ownerId, false);
        storageService.delete(document.getStoragePath());
        documentRepository.delete(document);
    }

    private Document findDocument(UUID id) {
        return documentRepository.findById(id).orElseThrow(() -> ResourceNotFoundException.of("Document", id));
    }

    private void enforceOwner(Document document, UUID callerId, boolean admin) {
        if (!admin && !document.getOwner().getId().equals(callerId)) {
            throw new AccessDeniedException("Access denied");
        }
    }

    private ValidatedUpload validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidDocumentException("An upload file is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new DocumentTooLargeException();
        }
        String originalName = safeBasename(file.getOriginalFilename());
        int dot = originalName.lastIndexOf('.');
        if (dot <= 0 || dot == originalName.length() - 1) {
            throw new InvalidDocumentException("Unsupported document type");
        }
        String extension = originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
        String expectedMime = ALLOWED_TYPES.get(extension);
        if (expectedMime == null || !expectedMime.equalsIgnoreCase(file.getContentType())) {
            throw new InvalidDocumentException("Unsupported document type");
        }
        try {
            byte[] content = file.getBytes();
            if (!hasExpectedContent(extension, content)) {
                throw new InvalidDocumentException("File content does not match its declared type");
            }
            return new ValidatedUpload(originalName, extension, expectedMime, content);
        } catch (IOException ex) {
            throw new DocumentStorageException(ex);
        }
    }

    private String safeBasename(String originalFilename) {
        if (originalFilename == null || originalFilename.isBlank()) {
            throw new InvalidDocumentException("A filename with a supported extension is required");
        }
        String portable = originalFilename.replace('\\', '/');
        String basename = portable.substring(portable.lastIndexOf('/') + 1)
                .replaceAll("[\\p{Cntrl}]", "_").strip();
        if (basename.isBlank() || basename.length() > 255) {
            throw new InvalidDocumentException("Filename must be between 1 and 255 characters");
        }
        return basename;
    }

    private String displayName(String requestedName, String originalName) {
        String candidate = requestedName == null || requestedName.isBlank() ? originalName : requestedName;
        String safe = candidate.replace('\\', '/').replaceAll("[\\p{Cntrl}]", "_").strip();
        safe = safe.substring(safe.lastIndexOf('/') + 1);
        if (safe.isBlank() || safe.length() > 255) {
            throw new InvalidDocumentException("Display name must be between 1 and 255 characters");
        }
        return safe;
    }

    private boolean hasExpectedContent(String extension, byte[] content) {
        return switch (extension) {
            case "pdf" -> startsWith(content, "%PDF-".getBytes(StandardCharsets.US_ASCII));
            case "png" -> startsWith(content, new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10});
            case "jpg", "jpeg" -> content.length >= 3 && content[0] == (byte) 0xff
                    && content[1] == (byte) 0xd8 && content[2] == (byte) 0xff;
            case "docx" -> content.length >= 4 && content[0] == 'P' && content[1] == 'K'
                    && contains(content, "word/document.xml".getBytes(StandardCharsets.US_ASCII));
            default -> false;
        };
    }

    private boolean startsWith(byte[] content, byte[] signature) {
        return content.length >= signature.length
                && Arrays.equals(Arrays.copyOf(content, signature.length), signature);
    }

    private boolean contains(byte[] source, byte[] target) {
        outer: for (int i = 0; i <= source.length - target.length; i++) {
            for (int j = 0; j < target.length; j++) {
                if (source[i + j] != target[j]) continue outer;
            }
            return true;
        }
        return false;
    }

    private record ValidatedUpload(String originalName, String extension, String mimeType, byte[] content) { }
}
