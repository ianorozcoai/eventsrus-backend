package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** An invitation the signed-in user has started but maybe not published. state is raw JSON written by the web wizard. */
@Entity
@Table(name = "invitation_drafts")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class InvitationDraft extends BaseEntity {

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(nullable = false)
    private String type;

    private String title;

    @Column(nullable = false)
    private int step;

    @Column(nullable = false)
    private String state;

    @Column(name = "invitation_token")
    private String invitationToken;
}
