package com.nexaservices.ticket;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TicketStatusPolicyTest {
    private final TicketStatusPolicy policy = new TicketStatusPolicy();

    @Test
    void supportsForwardProgressAndResolvedReopen() {
        assertThat(policy.permits(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, false)).isTrue();
        assertThat(policy.permits(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, false)).isTrue();
        assertThat(policy.permits(TicketStatus.RESOLVED, TicketStatus.IN_PROGRESS, false)).isTrue();
    }

    @Test
    void requiresAdminToCloseResolvedTicket() {
        assertThat(policy.permits(TicketStatus.RESOLVED, TicketStatus.CLOSED, false)).isFalse();
        assertThat(policy.permits(TicketStatus.RESOLVED, TicketStatus.CLOSED, true)).isTrue();
    }

    @Test
    void doesNotAllowSkippedStatesOrReopeningClosedTickets() {
        assertThat(policy.permits(TicketStatus.OPEN, TicketStatus.RESOLVED, true)).isFalse();
        assertThat(policy.permits(TicketStatus.IN_PROGRESS, TicketStatus.CLOSED, true)).isFalse();
        assertThat(policy.permits(TicketStatus.CLOSED, TicketStatus.OPEN, true)).isFalse();
    }
}
