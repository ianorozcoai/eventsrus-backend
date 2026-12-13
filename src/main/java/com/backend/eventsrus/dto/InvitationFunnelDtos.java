package com.backend.eventsrus.dto;

import com.backend.eventsrus.enums.InvitationPaymentStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;

/** Shapes for the invitation funnel: the tracker the wizard calls, and the admin report built from it. */
public final class InvitationFunnelDtos {

    private InvitationFunnelDtos() {
    }

    /** What the wizard reports. Only the title is accepted as text: no phone, email or name fields. */
    public record TrackForm(
            @NotBlank @Pattern(regexp = "[A-Za-z0-9-]{8,40}") String visitorId,
            Integer step,
            @Size(max = 20) String type,
            @Size(max = 160) String title,
            Boolean gate,
            Boolean signedIn,
            @Size(max = 80) String slug) {
    }

    public record VisitRow(String title, String type, String reachedStep, boolean sawSignIn, String country,
            Instant lastSeen) {
    }

    public record DraftRow(String title, String type, String reachedStep, String name, String email, Instant lastSeen) {
    }

    public record InvitationRow(String title, String type, String slug, String ownerName, String ownerPhone,
            InvitationPaymentStatus status, Instant createdAt, String country) {
    }

    /** A payment waiting for (or given) an admin decision, with every way to reach the buyer. accountEmail is the Google account they signed in with. */
    public record PaymentRow(Long id, String slug, String type, String title, String ownerName, String ownerPhone,
            String ownerEmail, String accountEmail, InvitationPaymentStatus status, String paymentReference,
            String paymentScreenshotUrl, Instant paymentSubmittedAt) {
    }

    /** One country's funnel. country is a two-letter code, or null when we could not tell. */
    public record CountryRow(String country, long visitors, long started, long reachedSignIn, long signedIn,
            long published, long paid) {
    }

    public record FunnelReport(
            int days,
            long visitors,
            long started,
            long reachedSignIn,
            long signedIn,
            long published,
            long abroadVisitors,
            long draftsNotPublished,
            long draftsAtPublishStep,
            long awaitingCheck,
            long verified,
            long held,
            List<VisitRow> leftBeforeSignIn,
            List<DraftRow> signedInNotPublished,
            List<InvitationRow> invitations,
            List<CountryRow> countries) {
    }
}
