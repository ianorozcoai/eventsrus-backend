package com.backend.eventsrus.repository;

import com.backend.eventsrus.model.InvitationDraft;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationDraftRepository extends JpaRepository<InvitationDraft, Long> {

    List<InvitationDraft> findByUserIdOrderByUpdatedAtDesc(Long userId);

    Optional<InvitationDraft> findByIdAndUserId(Long id, Long userId);

    long countByUserId(Long userId);

    List<InvitationDraft> findByInvitationTokenIn(java.util.Collection<String> tokens);

    List<InvitationDraft> findTop500ByInvitationTokenIsNullAndUpdatedAtAfterOrderByUpdatedAtDesc(Instant since);
}
