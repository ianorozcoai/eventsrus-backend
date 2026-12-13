package com.backend.eventsrus.repository;

import com.backend.eventsrus.model.InvitationGiftQr;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationGiftQrRepository extends JpaRepository<InvitationGiftQr, Long> {

    List<InvitationGiftQr> findByInvitationIdOrderByIdAsc(Long invitationId);

    long countByInvitationId(Long invitationId);
}
