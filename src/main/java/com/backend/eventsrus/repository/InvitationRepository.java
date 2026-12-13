package com.backend.eventsrus.repository;

import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.model.Invitation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationRepository extends JpaRepository<Invitation, Long> {

    Optional<Invitation> findBySlug(String slug);

    Optional<Invitation> findByEditToken(String editToken);

    boolean existsBySlug(String slug);

    boolean existsByPaymentReference(String paymentReference);

    List<Invitation> findByPaymentStatusOrderByPaymentSubmittedAtAsc(InvitationPaymentStatus status);

    List<Invitation> findTop500ByCreatedAtAfterOrderByCreatedAtDesc(java.time.Instant since);
}
