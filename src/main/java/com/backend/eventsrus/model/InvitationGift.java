package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A registry item. takenByRsvpId is private: only the invitation owner may see who picked it. */
@Entity
@Table(name = "invitation_gifts")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class InvitationGift extends BaseEntity {

    @Column(name = "invitation_id", nullable = false)
    private Long invitationId;

    @Column(nullable = false)
    private String name;

    private String note;

    @Column(name = "link_url")
    private String linkUrl;

    @Column(name = "taken_by_rsvp_id")
    private Long takenByRsvpId;

    @Column(name = "taken_at")
    private Instant takenAt;
}
