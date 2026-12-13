package com.backend.eventsrus.repository;

import com.backend.eventsrus.model.InvitationRsvp;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRsvpRepository extends JpaRepository<InvitationRsvp, Long> {

    List<InvitationRsvp> findByInvitationIdOrderByCreatedAtDesc(Long invitationId);

    Optional<InvitationRsvp> findByTokenAndInvitationId(String token, Long invitationId);
}
