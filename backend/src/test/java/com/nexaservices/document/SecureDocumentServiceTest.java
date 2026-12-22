package com.nexaservices.document;

import com.nexaservices.audit.AuditService;
import com.nexaservices.config.AppProperties;
import com.nexaservices.exception.ResourceNotFoundException;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.io.ByteArrayOutputStream;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecureDocumentServiceTest {
    private static final byte[] PDF = "%PDF-1.7\nSynthetic test document\n%%EOF".getBytes();

    @Mock private DocumentRepository documentRepository;
    @Mock private UserRepository userRepository;
    @Mock private AuditService auditService;
    @TempDir Path tempDir;

    private SecureDocumentService service;
    private DocumentStorageService storage;
    private User owner;
    private UUID anotherUser;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        properties.getDocument().setRoot(tempDir.toString());
        storage = new DocumentStorageService(properties);
        service = new SecureDocumentService(documentRepository, userRepository, storage, auditService);
        owner = new User("docs@example.test", "hash", "Test", "Owner", null);
        anotherUser = UUID.randomUUID();
    }

    @Test
    void validUploadUsesServerGeneratedNameAndPersistsMetadata() throws Exception {
        when(userRepository.findById(owner.getId())).thenReturn(Optional.of(owner));
        when(documentRepository.saveAndFlush(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        MockMultipartFile file = new MockMultipartFile("file", "../../private.pdf", "application/pdf", PDF);

        var response = service.upload(file, owner.getId(), null);

        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository).saveAndFlush(captor.capture());
        Document saved = captor.getValue();
        assertThat(response.displayName()).isEqualTo("private.pdf");
        assertThat(saved.getStoragePath()).matches("[0-9a-f-]{36}\\.pdf");
        assertThat(Path.of(saved.getStoragePath()).getNameCount()).isEqualTo(1);
        assertThat(Files.readAllBytes(tempDir.resolve(saved.getStoragePath()))).containsExactly(PDF);
        assertThat(response.fileSize()).isEqualTo((long) PDF.length);
    }

    @ParameterizedTest
    @MethodSource("allowedUploads")
    void acceptsAllFourAllowedContentTypes(MockMultipartFile file) {
        when(userRepository.findById(owner.getId())).thenReturn(Optional.of(owner));
        when(documentRepository.saveAndFlush(any(Document.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var response = service.upload(file, owner.getId(), null);

        assertThat(response.mimeType()).isEqualTo(file.getContentType());
    }

    static Stream<MockMultipartFile> allowedUploads() throws Exception {
        ByteArrayOutputStream docxBytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(docxBytes)) {
            zip.putNextEntry(new ZipEntry("word/document.xml"));
            zip.write("<document/>".getBytes());
            zip.closeEntry();
        }
        return Stream.of(
                new MockMultipartFile("file", "file.pdf", "application/pdf", PDF),
                new MockMultipartFile("file", "file.png", "image/png",
                        new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0}),
                new MockMultipartFile("file", "file.jpeg", "image/jpeg",
                        new byte[]{(byte) 0xff, (byte) 0xd8, (byte) 0xff, 0}),
                new MockMultipartFile("file", "file.docx",
                        "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                        docxBytes.toByteArray())
        );
    }

    @Test
    void rejectsUnsupportedExtensionAndMismatchedContentType() {
        assertThatThrownBy(() -> service.upload(
                new MockMultipartFile("file", "payload.exe", "application/pdf", PDF), owner.getId(), null))
                .isInstanceOf(InvalidDocumentException.class);
        assertThatThrownBy(() -> service.upload(
                new MockMultipartFile("file", "payload.pdf", "image/png", PDF), owner.getId(), null))
                .isInstanceOf(InvalidDocumentException.class);
        assertThatThrownBy(() -> service.upload(
                new MockMultipartFile("file", "payload.pdf", "application/pdf", "not a pdf".getBytes()),
                owner.getId(), null)).isInstanceOf(InvalidDocumentException.class);
    }

    @Test
    void rejectsFilesOverFiveMegabytesAndMissingFiles() {
        byte[] oversized = new byte[(int) SecureDocumentService.MAX_FILE_SIZE + 1];
        assertThatThrownBy(() -> service.upload(
                new MockMultipartFile("file", "large.pdf", "application/pdf", oversized), owner.getId(), null))
                .isInstanceOf(DocumentTooLargeException.class);
        assertThatThrownBy(() -> service.upload(null, owner.getId(), null))
                .isInstanceOf(InvalidDocumentException.class);
        assertThatThrownBy(() -> service.upload(
                new MockMultipartFile("file", "empty.pdf", "application/pdf", new byte[0]), owner.getId(), null))
                .isInstanceOf(InvalidDocumentException.class);
    }

    @Test
    void metadataAndDownloadEnforceOwnerAndAdminMetadataCanBypassOwnership() throws Exception {
        Document document = documentWithFile(owner, "owned.pdf", PDF);
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));

        assertThat(service.getMetadata(document.getId(), owner.getId(), false).id()).isEqualTo(document.getId());
        assertThatThrownBy(() -> service.getMetadata(document.getId(), anotherUser, false))
                .isInstanceOf(AccessDeniedException.class);
        assertThat(service.getMetadata(document.getId(), null, true).id()).isEqualTo(document.getId());
        Resource resource = service.download(document.getId(), owner.getId(), "127.0.0.1");
        assertThat(resource.getContentAsByteArray()).containsExactly(PDF);
        verify(auditService).record(owner.getId(), "DOCUMENT_DOWNLOAD",
                "Downloaded document " + document.getId(), "127.0.0.1");
        assertThatThrownBy(() -> service.download(document.getId(), anotherUser, "127.0.0.1"))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void downloadByReferenceRejectsTraversalPayloadBeforeOpeningAnyFile() {
        assertThatThrownBy(() -> service.downloadByReference("../outside.pdf", owner.getId(), "127.0.0.1"))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deletionRemovesStoredFileAndMetadata() throws Exception {
        Document document = documentWithFile(owner, "delete-me.pdf", PDF);
        when(documentRepository.findById(document.getId())).thenReturn(Optional.of(document));

        service.delete(document.getId());

        assertThat(Files.exists(tempDir.resolve(document.getStoragePath()))).isFalse();
        verify(documentRepository).delete(document);
    }

    @Test
    void storageRejectsEscapingPathsAndSymlinksThatResolveOutsideRoot() throws Exception {
        assertThatThrownBy(() -> storage.load("../outside.pdf"))
                .isInstanceOf(InvalidDocumentException.class);
        Path outside = tempDir.getParent().resolve("outside-synthetic.pdf");
        Files.write(outside, PDF);
        Path link = tempDir.resolve("linked.pdf");
        try {
            Files.createSymbolicLink(link, outside);
            assertThatThrownBy(() -> storage.load("linked.pdf"))
                    .isInstanceOf(InvalidDocumentException.class);
        } catch (UnsupportedOperationException | java.nio.file.FileSystemException ex) {
            // The platform may disallow symlink creation; traversal containment above remains covered.
        } finally {
            Files.deleteIfExists(link);
            Files.deleteIfExists(outside);
        }
    }

    private Document documentWithFile(User documentOwner, String name, byte[] contents) throws Exception {
        String storageName = storage.store(contents, "pdf");
        return new Document(UUID.randomUUID(), documentOwner, name, storageName, "application/pdf",
                contents.length, Instant.now());
    }
}
