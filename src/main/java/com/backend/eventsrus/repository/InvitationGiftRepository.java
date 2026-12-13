package com.backend.eventsrus.repository;

import com.backend.eventsrus.model.InvitationGift;
import java.time.Instant;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InvitationGiftRepository extends JpaRepository<InvitationGift, Long> {

    List<InvitationGift> findByInvitationIdOrderByIdAsc(Long invitationId);

    long countByInvitationId(Long invitationId);

    /** Atomic claim: only one guest can win a gift, even if two tap at the same moment. Returns 1 if claimed. */
    @Modifying(clearAutomatically = true)
    @Query("update InvitationGift g set g.takenByRsvpId = :rsvpId, g.takenAt = :now "
            + "where g.id = :giftId and g.invitationId = :invitationId and g.takenByRsvpId is null")
    int claim(@Param("giftId") Long giftId, @Param("invitationId") Long invitationId,
            @Param("rsvpId") Long rsvpId, @Param("now") Instant now);
}
