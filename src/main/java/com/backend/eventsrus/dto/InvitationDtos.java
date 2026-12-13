package com.backend.eventsrus.dto;

import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.enums.InvitationType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

/** Request/response shapes for the invitation product, kept together so the feature reads in one place. */
public final class InvitationDtos {

    private InvitationDtos() {
    }

    /** The order form. Used for create and for owner edits (type cannot be changed after create). */
    public record InvitationForm(
            @NotNull InvitationType type,
            @NotBlank @Size(max = 160) String title,
            @Size(max = 160) String honoreeName,
            @Min(0) @Max(120) Integer honoreeAge,
            @Size(max = 60) String theme,
            @NotNull Instant eventAt,
            @Size(max = 200) String venueName,
            @Size(max = 300) String venueAddress,
            @Size(max = 500) String mapUrl,
            @Size(max = 2000) String message,
            @Size(max = 160) String dressCode,
            @Size(max = 60) String musicKey,
            @Min(1) @Max(5000) Integer expectedGuests,
            Boolean rsvpEnabled,
            LocalDate rsvpDeadline,
            @NotBlank @Size(max = 160) String ownerName,
            @NotBlank @Size(max = 40) String ownerPhone,
            @Size(max = 200) String ownerEmail,
            @Size(max = 6000) String details,
            @Size(max = 3000) String recaptchaToken) {
    }

    public record GiftForm(
            @NotBlank @Size(max = 160) String name,
            @Size(max = 300) String note,
            @Size(max = 500) String linkUrl) {
    }

    public record RsvpForm(
            @NotBlank @Size(max = 160) String guestName,
            @NotNull Boolean attending,
            @Min(1) @Max(20) Integer partySize,
            @Size(max = 500) String message) {
    }

    public record PledgeForm(@NotBlank String rsvpToken) {
    }

    public record PaymentStatusForm(@NotNull InvitationPaymentStatus status) {
    }

    /** What guests see about a gift: whether it is taken, never by whom. */
    public record PublicGift(Long id, String name, String note, String linkUrl, boolean taken) {
    }

    public record QrView(Long id, String label, String imageUrl) {
    }

    /** What the owner sees about a gift, including who picked it. */
    public record OwnerGift(Long id, String name, String note, String linkUrl, boolean taken, String takenBy) {
    }

    public record RsvpView(Long id, String guestName, boolean attending, int partySize, String message, Instant createdAt) {
    }

    /** Public page data. When held is true every other field is null: the page shows a "contact us" message. */
    public record PublicInvitation(
            boolean held,
            String slug,
            InvitationType type,
            String title,
            String honoreeName,
            Integer honoreeAge,
            String theme,
            Instant eventAt,
            String venueName,
            String venueAddress,
            String mapUrl,
            String message,
            String dressCode,
            String musicKey,
            boolean rsvpEnabled,
            LocalDate rsvpDeadline,
            String coverPhotoUrl,
            List<String> photoUrls,
            String details,
            List<PublicGift> gifts,
            List<QrView> giftQrs) {
    }

    public record OwnerInvitation(
            String editToken,
            PublicInvitation invitation,
            InvitationPaymentStatus paymentStatus,
            Integer expectedGuests,
            String ownerName,
            String ownerPhone,
            String ownerEmail,
            List<OwnerGift> gifts,
            List<RsvpView> rsvps,
            int attendingCount) {
    }

    public record RsvpResult(String rsvpToken) {
    }

    public record AdminInvitationRow(
            Long id,
            String slug,
            InvitationType type,
            String title,
            String ownerName,
            String ownerPhone,
            InvitationPaymentStatus paymentStatus,
            String paymentReference,
            String paymentScreenshotUrl,
            Instant paymentSubmittedAt) {
    }

    /** Saved answers of an unfinished invitation. state is the wizard's JSON; the server never reads inside it. */
    public record DraftForm(
            @NotBlank @Size(max = 20) String type,
            @Size(max = 160) String title,
            @Min(0) @Max(4) Integer step,
            @NotBlank @Size(max = 60000) String state,
            @Size(max = 64) String invitationToken) {
    }

    public record DraftView(Long id, String type, String title, int step, String state, String invitationToken, Instant updatedAt) {
    }

    /** One line of the dashboard. slug/paymentStatus/editToken are only set once the draft was published. */
    public record DraftRow(Long id, String type, String title, int step, Instant updatedAt, String slug, String editToken,
            InvitationPaymentStatus paymentStatus) {
    }
}
