package com.backend.eventsrus.repository;

import com.backend.eventsrus.model.InvitationVisit;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InvitationVisitRepository extends JpaRepository<InvitationVisit, Long> {

    Optional<InvitationVisit> findByVisitorId(String visitorId);

    List<InvitationVisit> findTop2000ByUpdatedAtAfterOrderByUpdatedAtDesc(Instant since);
}
