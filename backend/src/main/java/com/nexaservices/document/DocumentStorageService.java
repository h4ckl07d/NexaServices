package com.nexaservices.document;

import com.nexaservices.config.AppProperties;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/** Only opens server-generated storage names below the configured document root. */
@Service
public class DocumentStorageService {
    private final Path configuredRoot;

    public DocumentStorageService(AppProperties appProperties) {
        this.configuredRoot = Path.of(appProperties.getDocument().getRoot()).toAbsolutePath().normalize();
    }

    public String store(byte[] content, String extension) {
        String storageName = UUID.randomUUID() + "." + extension;
        try {
            Path root = canonicalRoot();
            Path target = containedPath(root, storageName);
            Files.write(target, content, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
            return storageName;
        } catch (IOException ex) {
            throw new DocumentStorageException(ex);
        }
    }

    public Resource load(String storageName) {
        try {
            Path root = canonicalRoot();
            Path target = containedPath(root, storageName).toRealPath();
            if (!target.startsWith(root) || !Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
                throw new InvalidDocumentException("Document file is unavailable");
            }
            return new FileSystemResource(target);
        } catch (InvalidDocumentException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
    }

    public void delete(String storageName) {
        try {
            Path root = canonicalRoot();
            Path target = containedPath(root, storageName);
            if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                Path realTarget = target.toRealPath();
                if (!realTarget.startsWith(root) || !Files.isRegularFile(realTarget, LinkOption.NOFOLLOW_LINKS)) {
                    throw new InvalidDocumentException("Document file is unavailable");
                }
                Files.delete(realTarget);
            }
        } catch (InvalidDocumentException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            throw new DocumentStorageException(ex);
        }
    }

    /** Exposed for containment checks and deterministic unit tests. */
    Path containedPath(Path canonicalRoot, String storageName) {
        if (storageName == null || storageName.isBlank()) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
        Path supplied = Path.of(storageName);
        if (supplied.isAbsolute() || supplied.getNameCount() != 1) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
        Path resolved = canonicalRoot.resolve(supplied).normalize();
        if (!resolved.startsWith(canonicalRoot) || resolved.equals(canonicalRoot)) {
            throw new InvalidDocumentException("Document file is unavailable");
        }
        return resolved;
    }

    private Path canonicalRoot() throws IOException {
        Files.createDirectories(configuredRoot);
        return configuredRoot.toRealPath();
    }
}
