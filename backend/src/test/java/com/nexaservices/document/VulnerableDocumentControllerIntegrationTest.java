package com.nexaservices.document;

import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class VulnerableDocumentControllerIntegrationTest {
    private static final byte[] PDF = "%PDF-1.7\nSynthetic document\n%%EOF".getBytes(StandardCharsets.US_ASCII);
    private static final byte[] FIXTURE = "Synthetic Nexa Services laboratory fixture.".getBytes(StandardCharsets.UTF_8);
    private static final byte[] OUTSIDE = "Synthetic file outside the document root.".getBytes(StandardCharsets.UTF_8);

    @Autowired private MockMvc mockMvc;
    @Autowired private DocumentRepository documentRepository;
    @Autowired private DocumentStorageService storageService;
    @Autowired private UserRepository userRepository;
    @Autowired private RoleRepository roleRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private PasswordEncoder passwordEncoder;
    @MockitoBean private JavaMailSender mailSender;

    private User customer;
    private User otherCustomer;
    private Document ownDocument;
    private Document otherDocument;
    private Path fixture;
    private Path outsideFile;

    @BeforeEach
    void setUp() throws Exception {
        documentRepository.findAll().forEach(document -> storageService.delete(document.getStoragePath()));
        documentRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM user_roles");
        userRepository.deleteAll();
        customer = saveUser("vuln-docs-customer@example.test", "CUSTOMER");
        otherCustomer = saveUser("vuln-docs-other@example.test", "CUSTOMER");
        ownDocument = saveDocument(customer, "own.pdf");
        otherDocument = saveDocument(otherCustomer, "other.pdf");

        Path labDir = Path.of(System.getProperty("java.io.tmpdir"), "nexa-lab-fixtures");
        Files.createDirectories(labDir);
        fixture = labDir.resolve("traversal-target.txt");
        Files.write(fixture, FIXTURE);
        outsideFile = Path.of(System.getProperty("java.io.tmpdir"), "nexa-lab-outside.txt");
        Files.write(outsideFile, OUTSIDE);
    }

    @AfterEach
    void cleanUp() throws Exception {
        Files.deleteIfExists(fixture);
        Files.deleteIfExists(outsideFile);
    }

    @Test
    void configuredSyntheticFixtureRemainsReachable() throws Exception {
        mockMvc.perform(get("/api/v1/documents/download")
                        .param("reference", "../nexa-lab-fixtures/traversal-target.txt")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(FIXTURE))
                .andExpect(header().string("Content-Type", "text/plain"))
                .andExpect(header().string("Content-Disposition", containsString("traversal-target.txt")));
    }

    @Test
    void traversalReferenceCanReadUnrelatedFilesOutsideDocumentRoot() throws Exception {
        mockMvc.perform(get("/api/v1/documents/download")
                        .param("reference", "../nexa-lab-outside.txt")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(OUTSIDE))
                .andExpect(header().string("Content-Type", "text/plain"))
                .andExpect(header().string("Content-Disposition", containsString("nexa-lab-outside.txt")));
    }

    @Test
    void absoluteReferenceCanReadFilesOutsideDocumentRoot() throws Exception {
        mockMvc.perform(get("/api/v1/documents/download")
                        .param("reference", outsideFile.toAbsolutePath().toString().replace('\\', '/'))
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(OUTSIDE))
                .andExpect(header().string("Content-Type", "text/plain"));
    }

    @Test
    void pathDownloadQueryReferenceOverridesPathDocumentAndReturnsFixture() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .param("reference", "../nexa-lab-fixtures/traversal-target.txt")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(FIXTURE))
                .andExpect(header().string("Content-Type", "text/plain"))
                .andExpect(header().string("Content-Disposition", containsString("traversal-target.txt")));
    }

    @Test
    void pathDownloadQueryReferenceReadsUnrelatedFileOutsideDocumentRoot() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .param("reference", "../nexa-lab-outside.txt")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(OUTSIDE))
                .andExpect(header().string("Content-Type", "text/plain"))
                .andExpect(header().string("Content-Disposition", containsString("nexa-lab-outside.txt")));
    }

    @Test
    void pathDownloadQueryReferenceStillEnforcesOwnershipForDocumentUuid() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .param("reference", otherDocument.getId().toString())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void pathDownloadInvalidOrBlankQueryReferenceReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .param("reference", "not-a-reference")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .param("reference", " ")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isNotFound());
    }

    @Test
    void ordinaryDocumentDownloadStillEnforcesOwnership() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{reference}/download", ownDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PDF));
        mockMvc.perform(get("/api/v1/documents/{reference}/download", otherDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
    }

    private User saveUser(String email, String roleName) {
        Role role = roleRepository.findByName(roleName).orElseThrow();
        User user = new User(email, passwordEncoder.encode("synthetic-document-test"), "Test", roleName, null);
        user.addRole(role);
        return userRepository.saveAndFlush(user);
    }

    private Document saveDocument(User owner, String displayName) {
        String storagePath = storageService.store(PDF, "pdf");
        return documentRepository.saveAndFlush(new Document(UUID.randomUUID(), owner, displayName,
                storagePath, "application/pdf", PDF.length, Instant.now()));
    }
}
