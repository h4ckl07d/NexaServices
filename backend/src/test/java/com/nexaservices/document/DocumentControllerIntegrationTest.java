package com.nexaservices.document;

import com.nexaservices.security.AppUserPrincipal;
import com.nexaservices.user.Role;
import com.nexaservices.user.RoleRepository;
import com.nexaservices.user.User;
import com.nexaservices.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@ActiveProfiles("test")
@AutoConfigureMockMvc
class DocumentControllerIntegrationTest {
    private static final byte[] PDF = "%PDF-1.7\nSynthetic document\n%%EOF".getBytes();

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
    private User supportAgent;
    private User admin;
    private Document ownDocument;
    private Document secondOwnDocument;
    private Document otherDocument;

    @BeforeEach
    void setUp() {
        documentRepository.findAll().forEach(document -> storageService.delete(document.getStoragePath()));
        documentRepository.deleteAll();
        jdbcTemplate.update("DELETE FROM user_roles");
        userRepository.deleteAll();
        customer = saveUser("docs-customer@example.test", "CUSTOMER");
        otherCustomer = saveUser("docs-other@example.test", "CUSTOMER");
        supportAgent = saveUser("docs-agent@example.test", "SUPPORT_AGENT");
        admin = saveUser("docs-admin@example.test", "ADMIN");
        ownDocument = saveDocument(customer, "own-report.pdf");
        secondOwnDocument = saveDocument(customer, "own-policy.pdf");
        otherDocument = saveDocument(otherCustomer, "other-report.pdf");
    }

    @Test
    void customerCanOnlyListAndRetrieveOwnMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/documents").with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[*].id").isNotEmpty());
        mockMvc.perform(get("/api/v1/documents/{id}", ownDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value("own-report.pdf"));
        mockMvc.perform(get("/api/v1/documents/{id}", otherDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCanDownloadOwnFileButNotAnotherCustomersFile() throws Exception {
        mockMvc.perform(get("/api/v1/documents/{id}/download", ownDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isOk())
                .andExpect(content().bytes(PDF))
                .andExpect(header().string("Content-Type", "application/pdf"));
        mockMvc.perform(get("/api/v1/documents/{id}/download", otherDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
    }

    @Test
    void downloadByQueryReturnsNotFoundForMissingReferenceFile() throws Exception {
        mockMvc.perform(get("/api/v1/documents/download")
                        .param("reference", "../nexa-missing-file.txt")
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isNotFound())
                .andExpect(content().string(not(containsString("Synthetic"))));
    }

    @Test
    void adminUploadStoresSyntheticFileAtServerGeneratedNameAndExposesMetadata() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "../../client-name.pdf",
                "application/pdf", PDF);
        var upload = multipart("/api/v1/admin/documents")
                .file(file)
                .param("ownerId", customer.getId().toString())
                .with(user(AppUserPrincipal.from(admin)))
                .with(csrf());

        var result = mockMvc.perform(upload)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("client-name.pdf"))
                .andExpect(jsonPath("$.mimeType").value("application/pdf"))
                .andReturn();
        UUID id = UUID.fromString(com.jayway.jsonpath.JsonPath.read(result.getResponse().getContentAsString(), "$.id"));
        Document saved = documentRepository.findById(id).orElseThrow();
        org.assertj.core.api.Assertions.assertThat(saved.getOwner().getId()).isEqualTo(customer.getId());
        org.assertj.core.api.Assertions.assertThat(saved.getStoragePath()).matches("[0-9a-f-]{36}\\.pdf");
        org.assertj.core.api.Assertions.assertThat(saved.getStoragePath()).doesNotContain("client-name");
        org.assertj.core.api.Assertions.assertThat(storageService.load(saved.getStoragePath()).getContentAsByteArray())
                .containsExactly(PDF);

        mockMvc.perform(get("/api/v1/admin/documents/{id}", id).with(user(AppUserPrincipal.from(admin))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id.toString()));
    }

    @Test
    void rejectsInvalidAndMissingUploadsAndEnforcesFiveMegabyteLimit() throws Exception {
        MockMultipartFile invalid = new MockMultipartFile("file", "fake.exe", "application/pdf", PDF);
        mockMvc.perform(multipart("/api/v1/admin/documents").file(invalid)
                        .param("ownerId", customer.getId().toString())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf()))
                .andExpect(status().isBadRequest());

        mockMvc.perform(multipart("/api/v1/admin/documents")
                        .param("ownerId", customer.getId().toString())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf()))
                .andExpect(status().isBadRequest());

        MockMultipartFile oversized = new MockMultipartFile("file", "too-large.pdf", "application/pdf",
                new byte[(int) SecureDocumentService.MAX_FILE_SIZE + 1]);
        mockMvc.perform(multipart("/api/v1/admin/documents").file(oversized)
                        .param("ownerId", customer.getId().toString())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf()))
                .andExpect(status().isPayloadTooLarge());
    }

    @Test
    void customerAndSupportAgentCannotUploadOrDeleteAndSupportCannotReadDocuments() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "blocked.pdf", "application/pdf", PDF);
        mockMvc.perform(multipart("/api/v1/admin/documents").file(file)
                        .param("ownerId", customer.getId().toString())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(multipart("/api/v1/admin/documents").file(file)
                        .param("ownerId", customer.getId().toString())
                        .with(user(AppUserPrincipal.from(supportAgent))).with(csrf()))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/documents").with(user(AppUserPrincipal.from(supportAgent))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/admin/documents/{id}", ownDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))).with(csrf()))
                .andExpect(status().isForbidden());
    }

    @Test
    void adminCanDeleteDocumentAndFileAndNonAdminCannotUseAdminMetadata() throws Exception {
        mockMvc.perform(get("/api/v1/admin/documents/{id}", otherDocument.getId())
                        .with(user(AppUserPrincipal.from(customer))))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete("/api/v1/admin/documents/{id}", ownDocument.getId())
                        .with(user(AppUserPrincipal.from(admin))).with(csrf()))
                .andExpect(status().isNoContent());
        org.assertj.core.api.Assertions.assertThat(documentRepository.existsById(ownDocument.getId())).isFalse();
        org.assertj.core.api.Assertions.assertThatThrownBy(() -> storageService.load(ownDocument.getStoragePath()))
                .isInstanceOf(InvalidDocumentException.class);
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
