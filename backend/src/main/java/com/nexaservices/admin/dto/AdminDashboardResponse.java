package com.nexaservices.admin.dto;

public record AdminDashboardResponse(
        long totalUsers, long activeUsers, long inactiveUsers,
        long customers, long supportAgents, long administrators,
        long totalInvoices, long draftInvoices, long issuedInvoices, long paidInvoices, long overdueInvoices,
        long totalDocuments, long totalTickets, long openTickets, long inProgressTickets,
        long resolvedTickets, long closedTickets) {
}
