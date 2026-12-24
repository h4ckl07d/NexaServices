package com.nexaservices.document;

import com.nexaservices.common.PageResponse;
import com.nexaservices.document.dto.DocumentResponse;
import com.nexaservices.security.AppUserPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

@RestController
@Validated
@RequestMapping("/api/v1")
public class DocumentController {
    private static final int MAX_PAGE_SIZE = 100;
    private static final Sort DEFAULT_SORT = Sort.by(Sort.Direction.DESC, "createdAt");

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping("/documents")
    @PreAuthorize("hasRole('CUSTOMER')")
    public PageResponse<DocumentResponse> listOwn(
            @AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam(defaultValue = "0") @Min(0) @Max(1_000_000) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(MAX_PAGE_SIZE) int size) {
        return documentService.listOwn(principal.getId(), PageRequest.of(page, size, DEFAULT_SORT));
    }

    @GetMapping("/documents/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public DocumentResponse getOwnMetadata(@PathVariable UUID id,
                                            @AuthenticationPrincipal AppUserPrincipal principal) {
        return documentService.getMetadata(id, principal.getId(), false);
    }

    @GetMapping("/documents/{reference}/download")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Resource> download(@PathVariable("reference") String pathReference,
                                             @RequestParam(value = "reference", required = false) String queryReference,
                                             @AuthenticationPrincipal AppUserPrincipal principal,
                                             HttpServletRequest request) {
        String effectiveReference = queryReference != null ? queryReference : pathReference;
        return downloadResource(effectiveReference, principal, request);
    }

    @GetMapping("/documents/download")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Resource> downloadByQuery(@RequestParam String reference,
                                                    @AuthenticationPrincipal AppUserPrincipal principal,
                                                    HttpServletRequest request) {
        return downloadResource(reference, principal, request);
    }

    private ResponseEntity<Resource> downloadResource(String reference,
                                                      AppUserPrincipal principal,
                                                      HttpServletRequest request) {
        DocumentService.DocumentDownload result = documentService.downloadByReference(
                reference, principal.getId(), request.getRemoteAddr());
        DocumentResponse metadata = result.metadata();
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(metadata.mimeType()))
                .contentLength(metadata.fileSize())
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename(metadata.displayName(), StandardCharsets.UTF_8).build().toString())
                .body(result.resource());
    }

    @PostMapping(value = "/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<DocumentResponse> uploadOwn(@AuthenticationPrincipal AppUserPrincipal principal,
            @RequestParam("file") MultipartFile file, @RequestParam(required = false) String displayName) {
        return ResponseEntity.status(201).body(documentService.upload(file, principal.getId(), displayName));
    }

    @DeleteMapping("/documents/{id}")
    @PreAuthorize("hasRole('CUSTOMER')")
    public ResponseEntity<Void> deleteOwn(@PathVariable UUID id,
            @AuthenticationPrincipal AppUserPrincipal principal) {
        documentService.deleteOwned(id, principal.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping(value = "/admin/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<DocumentResponse> upload(
            @RequestParam UUID ownerId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(required = false) String displayName) {
        return ResponseEntity.status(201).body(documentService.upload(file, ownerId, displayName));
    }

    @GetMapping("/admin/documents/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public DocumentResponse getAdminMetadata(@PathVariable UUID id) {
        return documentService.getMetadata(id, null, true);
    }

    @DeleteMapping("/admin/documents/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> delete(@PathVariable UUID id) {
        documentService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
