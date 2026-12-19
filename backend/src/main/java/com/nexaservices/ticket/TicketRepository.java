package com.nexaservices.ticket;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TicketRepository extends JpaRepository<Ticket, UUID> {
    long countByStatus(TicketStatus status);
    Page<Ticket> findByCustomer_Id(UUID customerId, Pageable pageable);
    Page<Ticket> findByAgent_Id(UUID agentId, Pageable pageable);
    Optional<Ticket> findByIdAndAgent_Id(UUID id, UUID agentId);
    Optional<Ticket> findByIdAndCustomer_Id(UUID id, UUID customerId);
}
