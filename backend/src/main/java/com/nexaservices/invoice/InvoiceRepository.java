package com.nexaservices.invoice;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.UUID;

public interface InvoiceRepository extends JpaRepository<Invoice, UUID> {
    long countByStatus(InvoiceStatus status);
    Page<Invoice> findByOwner_Id(UUID ownerId, Pageable pageable);
    Page<Invoice> findByOwner_IdAndStatus(UUID ownerId, InvoiceStatus status, Pageable pageable);

    @Query("select i from Invoice i where i.owner.id = :ownerId and "
            + "(lower(i.reference) like lower(concat('%', :query, '%')) "
            + "or lower(coalesce(i.description, '')) like lower(concat('%', :query, '%'))) "
            + "and (:status is null or i.status = :status)")
    Page<Invoice> searchOwned(@Param("ownerId") UUID ownerId, @Param("query") String query,
                              @Param("status") InvoiceStatus status, Pageable pageable);

    Page<Invoice> findAllByStatus(InvoiceStatus status, Pageable pageable);

    @Query("select i from Invoice i where "
            + "(lower(i.reference) like lower(concat('%', :query, '%')) "
            + "or lower(coalesce(i.description, '')) like lower(concat('%', :query, '%'))) "
            + "and (:status is null or i.status = :status)")
    Page<Invoice> searchAll(@Param("query") String query, @Param("status") InvoiceStatus status,
                            Pageable pageable);
}
