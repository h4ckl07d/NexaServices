package com.nexaservices.document;

import com.nexaservices.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Column(name = "storage_path", nullable = false, length = 500)
    private String storagePath;

    @Column(name = "mime_type", length = 100)
    private String mimeType;

    @Column(name = "file_size")
    private Long fileSize;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Document() { }

    public Document(UUID id, User owner, String displayName, String storagePath,
                    String mimeType, long fileSize, Instant createdAt) {
        this.id = id;
        this.owner = owner;
        this.displayName = displayName;
        this.storagePath = storagePath;
        this.mimeType = mimeType;
        this.fileSize = fileSize;
        this.createdAt = createdAt;
    }

    public UUID getId() { return id; }
    public User getOwner() { return owner; }
    public String getDisplayName() { return displayName; }
    public String getStoragePath() { return storagePath; }
    public String getMimeType() { return mimeType; }
    public Long getFileSize() { return fileSize; }
    public Instant getCreatedAt() { return createdAt; }
}
