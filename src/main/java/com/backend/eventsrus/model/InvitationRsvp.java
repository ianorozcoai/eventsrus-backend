package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A guest's answer. The token is handed back to that guest's browser so they can later pick a registry gift. */
@Entity
@Table(name = "invitation_rsvps")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class InvitationRsvp extends BaseEntity {

    @Column(name = "invitation_id", nullable = false)
    private Long invitationId;

    @Column(nullable = false, unique = true)
    private String token;

    @Column(name = "guest_name", nullable = false)
    private String guestName;

    @Column(nullable = false)
    private boolean attending;

    @Column(name = "party_size", nullable = false)
    private int partySize;

    private String message;
}
