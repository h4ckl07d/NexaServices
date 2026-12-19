package com.nexaservices.audit;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class AuditServiceTest {

    @Test
    void recordsAnAuditLogThroughTheRepository() {
        AuditLogRepository repository = mock(AuditLogRepository.class);
        var service = new AuditService(repository);
        UUID actorId = UUID.randomUUID();

        service.record(actorId, "PROFILE_UPDATED", "Updated profile", "127.0.0.1");

        ArgumentCaptor<AuditLog> entry = ArgumentCaptor.forClass(AuditLog.class);
        verify(repository).save(entry.capture());
        assertThat(entry.getValue().getActorId()).isEqualTo(actorId);
        assertThat(entry.getValue().getEventType()).isEqualTo("PROFILE_UPDATED");
        assertThat(entry.getValue().getDescription()).isEqualTo("Updated profile");
        assertThat(entry.getValue().getIpAddress()).isEqualTo("127.0.0.1");
    }
}
