package com.backend.eventsrus.model;

import com.backend.eventsrus.common.BaseEntity;
import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.enums.InvitationType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.experimental.SuperBuilder;

/**
 * A paid digital invitation. The owner has no account; they manage it through the secret editToken.
 * shortcut: photoUrls is newline-separated and details is raw JSON text (debut roses/candles, wedding entourage),
 * both only ever read back whole. Move to child tables if they ever need querying.
 */
@Entity
@Table(name = "invitations")
@Getter
@Setter
@NoArgsConstructor
@SuperBuilder
public class Invitation extends BaseEntity {

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(name = "edit_token", nullable = false, unique = true)
    private String editToken;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InvitationType type;

    @Column(nullable = false)
    private String title;

    @Column(name = "honoree_name")
    private String honoreeName;

    @Column(name = "honoree_age")
    private Integer honoreeAge;

    private String theme;

    @Column(name = "event_at", nullable = false)
    private Instant eventAt;

    @Column(name = "venue_name")
    private String venueName;

    @Column(name = "venue_address")
    private String venueAddress;

    @Column(name = "map_url")
    private String mapUrl;

    @Column(columnDefinition = "TEXT")
    private String message;

    @Column(name = "dress_code")
    private String dressCode;

    @Column(name = "music_key")
    private String musicKey;

    @Column(name = "expected_guests")
    private Integer expectedGuests;

    @Column(name = "rsvp_enabled", nullable = false)
    private boolean rsvpEnabled;

    @Column(name = "rsvp_deadline")
    private LocalDate rsvpDeadline;

    @Column(name = "owner_name", nullable = false)
    private String ownerName;

    @Column(name = "owner_phone", nullable = false)
    private String ownerPhone;

    @Column(name = "owner_email")
    private String ownerEmail;

    @Column(name = "cover_photo_url")
    private String coverPhotoUrl;

    @Column(name = "photo_urls", columnDefinition = "TEXT")
    private String photoUrls;

    @Column(columnDefinition = "TEXT")
    private String details;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_status", nullable = false)
    private InvitationPaymentStatus paymentStatus;

    @Column(name = "payment_reference")
    private String paymentReference;

    @Column(name = "payment_screenshot_url")
    private String paymentScreenshotUrl;

    @Column(name = "payment_submitted_at")
    private Instant paymentSubmittedAt;
}
