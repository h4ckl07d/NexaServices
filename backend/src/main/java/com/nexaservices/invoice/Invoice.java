package com.nexaservices.invoice;

import com.nexaservices.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "invoices")
public class Invoice {
    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_id", nullable = false)
    private User owner;

    @Column(nullable = false, unique = true, length = 100)
    private String reference;

    @Column(columnDefinition = "text")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 50)
    private InvoiceStatus status;

    @Column(name = "issued_at")
    private LocalDate issuedAt;

    @Column(name = "due_at")
    private LocalDate dueAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Invoice() { }

    public Invoice(UUID id, User owner, String reference, String description, BigDecimal amount,
                   InvoiceStatus status, LocalDate issuedAt, LocalDate dueAt,
                   Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.owner = owner;
        this.reference = reference;
        this.description = description;
        this.amount = amount;
        this.status = status;
        this.issuedAt = issuedAt;
        this.dueAt = dueAt;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() { return id; }
    public User getOwner() { return owner; }
    public String getReference() { return reference; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public InvoiceStatus getStatus() { return status; }
    public LocalDate getIssuedAt() { return issuedAt; }
    public LocalDate getDueAt() { return dueAt; }
    public Instant getCreatedAt() { return createdAt; }
}
