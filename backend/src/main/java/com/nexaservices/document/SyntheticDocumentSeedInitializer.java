package com.nexaservices.document;

import com.nexaservices.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.util.Map;

/**
 * Creates the physical files for the stable synthetic document records loaded by
 * Flyway. Existing files are never overwritten, so restarts preserve local edits.
 */
@Component
public class SyntheticDocumentSeedInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SyntheticDocumentSeedInitializer.class);

    private static final Map<String, Long> SEEDED_PDF_SIZES = Map.of(
            "seed-50000000-0000-4000-8000-000000000001.pdf", 184_320L,
            "seed-50000000-0000-4000-8000-000000000002.pdf", 97_280L,
            "seed-50000000-0000-4000-8000-000000000003.pdf", 245_760L,
            "seed-50000000-0000-4000-8000-000000000004.pdf", 81_920L,
            "seed-50000000-0000-4000-8000-000000000005.pdf", 307_200L,
            "seed-50000000-0000-4000-8000-000000000006.pdf", 112_640L);

    private final DocumentRepository documentRepository;
    private final Path documentRoot;

    public SyntheticDocumentSeedInitializer(DocumentRepository documentRepository,
                                            AppProperties appProperties) {
        this.documentRepository = documentRepository;
        this.documentRoot = Path.of(appProperties.getDocument().getRoot()).toAbsolutePath().normalize();
    }

    @Override
    public void run(ApplicationArguments args) {
        try {
            Files.createDirectories(documentRoot);
            int created = 0;
            for (Document document : documentRepository.findAll()) {
                String storageName = document.getStoragePath();
                Long expectedSize = SEEDED_PDF_SIZES.get(storageName);
                if (expectedSize == null) {
                    continue;
                }
                Path target = documentRoot.resolve(storageName).normalize();
                if (!target.startsWith(documentRoot) || !target.getFileName().toString().equals(storageName)
                        || Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
                    continue;
                }
                Files.write(target, syntheticPdf(expectedSize),
                        StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE);
                created++;
            }
            if (created > 0) {
                log.info("Created {} synthetic lab document file(s) under {}", created, documentRoot);
            }
        } catch (IOException | RuntimeException ex) {
            log.warn("Unable to create synthetic lab document files under {}", documentRoot, ex);
        }
    }

    private byte[] syntheticPdf(long size) {
        byte[] header = "%PDF-1.7\nSynthetic Nexa Services lab document\n".getBytes(StandardCharsets.US_ASCII);
        byte[] trailer = "%%EOF\n".getBytes(StandardCharsets.US_ASCII);
        byte[] content = new byte[(int) size];
        Arrays.fill(content, (byte) ' ');
        System.arraycopy(header, 0, content, 0, Math.min(header.length, content.length));
        int trailerStart = Math.max(header.length, content.length - trailer.length);
        System.arraycopy(trailer, 0, content, trailerStart, Math.min(trailer.length, content.length - trailerStart));
        return content;
    }
}
