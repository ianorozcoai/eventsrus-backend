package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/** A money-gift QR code (GCash, Maya, a bank QR...) shown to guests on a wedding invitation. */
@Entity
@Table(name = "invitation_gift_qrs")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class InvitationGiftQr extends BaseEntity {

    @Column(name = "invitation_id", nullable = false)
    private Long invitationId;

    @Column(nullable = false)
    private String label;

    @Column(name = "image_url", nullable = false)
    private String imageUrl;
}
