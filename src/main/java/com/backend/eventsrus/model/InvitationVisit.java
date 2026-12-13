package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A browser that opened the invitation wizard and how far it got. Only for the admin funnel report. */
@Entity
@Table(name = "invitation_visits")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class InvitationVisit extends BaseEntity {

    @Column(name = "visitor_id", nullable = false, unique = true, length = 40)
    private String visitorId;

    @Column(length = 20)
    private String type;

    @Column(length = 160)
    private String title;

    @Column(name = "furthest_step", nullable = false)
    private int furthestStep;

    @Column(name = "gate_shown", nullable = false)
    private boolean gateShown;

    @Column(name = "signed_in", nullable = false)
    private boolean signedIn;

    @Column(nullable = false)
    private boolean published;

    @Column(name = "invitation_slug", length = 80)
    private String invitationSlug;

    @Column(length = 2)
    private String country;
}
