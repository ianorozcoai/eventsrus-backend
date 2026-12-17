package com.backend.eventsrus.service;

import com.backend.eventsrus.dto.InvitationDtos.AdminInvitationRow;
import com.backend.eventsrus.dto.InvitationDtos.GiftForm;
import com.backend.eventsrus.dto.InvitationDtos.InvitationForm;
import com.backend.eventsrus.dto.InvitationDtos.OwnerGift;
import com.backend.eventsrus.dto.InvitationDtos.OwnerInvitation;
import com.backend.eventsrus.dto.InvitationDtos.PublicGift;
import com.backend.eventsrus.dto.InvitationDtos.PublicInvitation;
import com.backend.eventsrus.dto.InvitationDtos.QrView;
import com.backend.eventsrus.dto.InvitationDtos.RsvpForm;
import com.backend.eventsrus.dto.InvitationDtos.RsvpResult;
import com.backend.eventsrus.dto.InvitationDtos.RsvpView;
import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.enums.InvitationType;
import com.backend.eventsrus.exception.InvalidFileTypeException;
import com.backend.eventsrus.model.Invitation;
import com.backend.eventsrus.model.InvitationGift;
import com.backend.eventsrus.model.InvitationGiftQr;
import com.backend.eventsrus.model.InvitationRsvp;
import com.backend.eventsrus.repository.InvitationGiftQrRepository;
import com.backend.eventsrus.repository.InvitationGiftRepository;
import com.backend.eventsrus.repository.InvitationRepository;
import com.backend.eventsrus.repository.InvitationRsvpRepository;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class InvitationService {

    private static final Set<String> IMAGE_TYPES = Set.of("image/png", "image/jpeg", "image/webp");
    private static final int MAX_PHOTOS = 6;
    private static final int MAX_QRS = 5;
    private static final int MAX_GIFTS = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final InvitationRepository invitations;
    private final InvitationRsvpRepository rsvps;
    private final InvitationGiftRepository gifts;
    private final InvitationGiftQrRepository qrs;
    private final S3UploadService s3;
    private final RecaptchaVerificationService recaptcha;
    private final AdminNotificationEmailService adminEmails;
    private final com.backend.eventsrus.repository.InvitationDraftRepository drafts;
    private final com.backend.eventsrus.repository.UserRepository users;

    @org.springframework.beans.factory.annotation.Value("${invitation.recaptcha-required:true}")
    private boolean recaptchaRequired;

    // ---- create / owner edit ------------------------------------------------------------------

    @Transactional
    public OwnerInvitation create(InvitationForm form) {
        String token = form.recaptchaToken();
        boolean noToken = token == null || token.isBlank();
        if (recaptchaRequired && (noToken || !recaptcha.verify(token))) {
            throw bad("We could not confirm you are not a robot. Please reload the page and try again.");
        }
        Invitation inv = Invitation.builder()
                .slug(newSlug(form.title(), form.eventAt()))
                .editToken(HexFormat.of().formatHex(randomBytes(24)))
                .paymentStatus(InvitationPaymentStatus.UNPAID)
                .build();
        apply(inv, form);
        return ownerView(invitations.save(inv));
    }

    @Transactional
    public OwnerInvitation update(String token, InvitationForm form) {
        Invitation inv = byToken(token);
        if (inv.getType() != form.type()) {
            throw bad("The event type cannot be changed after it is created");
        }
        apply(inv, form);
        return ownerView(inv);
    }

    @Transactional(readOnly = true)
    public OwnerInvitation getOwner(String token) {
        return ownerView(byToken(token));
    }

    @Transactional
    public OwnerInvitation addPhoto(String token, MultipartFile file, boolean cover) {
        Invitation inv = byToken(token);
        String url = uploadImage(file, "invitations/" + inv.getId() + "/photo");
        if (cover) {
            inv.setCoverPhotoUrl(url);
        } else {
            List<String> photos = photoList(inv);
            if (photos.size() >= MAX_PHOTOS) {
                throw bad("You can add up to " + MAX_PHOTOS + " photos");
            }
            photos.add(url);
            inv.setPhotoUrls(String.join("\n", photos));
        }
        return ownerView(inv);
    }

    @Transactional
    public OwnerInvitation removePhoto(String token, String url) {
        Invitation inv = byToken(token);
        if (url.equals(inv.getCoverPhotoUrl())) {
            inv.setCoverPhotoUrl(null);
        } else {
            List<String> photos = photoList(inv);
            if (photos.remove(url)) {
                inv.setPhotoUrls(photos.isEmpty() ? null : String.join("\n", photos));
            }
        }
        return ownerView(inv);
    }

    /** Buyer sends the GCash screenshot and reference number: the public link goes live right away. */
    @Transactional
    public OwnerInvitation submitPayment(String token, String reference, MultipartFile screenshot) {
        Invitation inv = byToken(token);
        String ref = reference == null ? "" : reference.replaceAll("\\s", "");
        if (!ref.isEmpty() && ref.length() > 40) {
            throw bad("That reference number is too long");
        }
        if (inv.getPaymentStatus() != InvitationPaymentStatus.UNPAID && inv.getPaymentStatus() != InvitationPaymentStatus.HELD) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Payment was already submitted for this invitation");
        }
        // The reference is optional now (the screenshot is the proof); when given, one reference can be used only once.
        if (!ref.isEmpty() && !ref.equals(inv.getPaymentReference()) && invitations.existsByPaymentReference(ref)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That reference number was already used. Contact us if this is a mistake");
        }
        boolean resubmission = inv.getPaymentStatus() == InvitationPaymentStatus.HELD;
        inv.setPaymentScreenshotUrl(uploadImage(screenshot, "invitations/" + inv.getId() + "/payment"));
        inv.setPaymentReference(ref.isEmpty() ? null : ref);
        inv.setPaymentSubmittedAt(Instant.now());
        inv.setPaymentStatus(InvitationPaymentStatus.SUBMITTED);
        emailAdminAfterCommit(inv, resubmission);
        return ownerView(inv);
    }

    /** Tells the admin inbox a payment is waiting. Sent only if the save really committed, and never fails the buyer's request. */
    private void emailAdminAfterCommit(Invitation inv, boolean resubmission) {
        AdminNotificationEmailService.InvitationPaymentNotice notice;
        try {
            String account = drafts.findByInvitationTokenIn(List.of(inv.getEditToken())).stream().findFirst()
                    .map(d -> d.getUserId()).flatMap(users::findById).map(u -> u.getEmail()).orElse(null);
            String celebrant = inv.getHonoreeName() == null ? null
                    : inv.getHonoreeName() + (inv.getHonoreeAge() != null && inv.getType() == InvitationType.BIRTHDAY
                            ? " (turning " + inv.getHonoreeAge() + ")" : "");
            String venue = java.util.stream.Stream.of(inv.getVenueName(), inv.getVenueAddress())
                    .filter(s -> s != null && !s.isBlank()).collect(Collectors.joining(", "));
            notice = new AdminNotificationEmailService.InvitationPaymentNotice(
                    inv.getType().name(), inv.getTitle(), celebrant, inv.getEventAt(), venue, inv.getTheme(),
                    inv.getSlug(), inv.getOwnerName(), inv.getOwnerPhone(), inv.getOwnerEmail(), account,
                    inv.getPaymentReference(), inv.getPaymentScreenshotUrl(), inv.getPaymentSubmittedAt(), resubmission);
        } catch (RuntimeException e) {
            return; // the payment itself is saved; a failed email must never break it
        }
        if (org.springframework.transaction.support.TransactionSynchronizationManager.isSynchronizationActive()) {
            org.springframework.transaction.support.TransactionSynchronizationManager.registerSynchronization(
                    new org.springframework.transaction.support.TransactionSynchronization() {
                        @Override
                        public void afterCommit() {
                            adminEmails.notifyInvitationPaymentPending(notice);
                        }
                    });
        } else {
            adminEmails.notifyInvitationPaymentPending(notice);
        }
    }

    @Transactional
    public OwnerInvitation addGift(String token, GiftForm form) {
        Invitation inv = requireWedding(byToken(token));
        if (gifts.countByInvitationId(inv.getId()) >= MAX_GIFTS) {
            throw bad("You can add up to " + MAX_GIFTS + " gifts");
        }
        gifts.save(InvitationGift.builder().invitationId(inv.getId()).name(form.name().trim())
                .note(blankToNull(form.note())).linkUrl(requireHttp(form.linkUrl())).build());
        return ownerView(inv);
    }

    @Transactional
    public OwnerInvitation removeGift(String token, Long giftId) {
        Invitation inv = byToken(token);
        gifts.findById(giftId).filter(g -> g.getInvitationId().equals(inv.getId())).ifPresent(gifts::delete);
        return ownerView(inv);
    }

    @Transactional
    public OwnerInvitation addQr(String token, String label, MultipartFile image) {
        Invitation inv = requireWedding(byToken(token));
        if (label == null || label.isBlank() || label.length() > 80) {
            throw bad("Give the QR code a name such as GCash, Maya or BPI");
        }
        if (qrs.countByInvitationId(inv.getId()) >= MAX_QRS) {
            throw bad("You can add up to " + MAX_QRS + " QR codes");
        }
        qrs.save(InvitationGiftQr.builder().invitationId(inv.getId()).label(label.trim())
                .imageUrl(uploadImage(image, "invitations/" + inv.getId() + "/qr")).build());
        return ownerView(inv);
    }

    @Transactional
    public OwnerInvitation removeQr(String token, Long qrId) {
        Invitation inv = byToken(token);
        qrs.findById(qrId).filter(q -> q.getInvitationId().equals(inv.getId())).ifPresent(qrs::delete);
        return ownerView(inv);
    }

    // ---- guests -------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public PublicInvitation getPublic(String slug) {
        Invitation inv = invitations.findBySlug(slug)
                .filter(i -> i.getPaymentStatus() != InvitationPaymentStatus.UNPAID)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        return publicView(inv);
    }

    @Transactional
    public RsvpResult rsvp(String slug, RsvpForm form) {
        Invitation inv = live(slug);
        if (!inv.isRsvpEnabled()) {
            throw bad("This invitation is not taking RSVPs");
        }
        InvitationRsvp saved = rsvps.save(InvitationRsvp.builder()
                .invitationId(inv.getId())
                .token(HexFormat.of().formatHex(randomBytes(16)))
                .guestName(form.guestName().trim())
                .attending(form.attending())
                .partySize(form.attending() && form.partySize() != null ? form.partySize() : 1)
                .message(blankToNull(form.message()))
                .build());
        return new RsvpResult(saved.getToken());
    }

    /** A guest who said yes picks a registry gift. The pick is hidden from other guests and shown only to the owner. */
    @Transactional
    public PublicInvitation pledge(String slug, Long giftId, String rsvpToken) {
        Invitation inv = live(slug);
        InvitationRsvp rsvp = rsvps.findByTokenAndInvitationId(rsvpToken, inv.getId())
                .filter(InvitationRsvp::isAttending)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "RSVP yes first to pick a gift"));
        if (gifts.claim(giftId, inv.getId(), rsvp.getId(), Instant.now()) == 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "That gift was just taken. Please pick another");
        }
        return publicView(inv);
    }

    // ---- admin --------------------------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<AdminInvitationRow> adminList(InvitationPaymentStatus status) {
        return invitations.findByPaymentStatusOrderByPaymentSubmittedAtAsc(status).stream()
                .map(i -> new AdminInvitationRow(i.getId(), i.getSlug(), i.getType(), i.getTitle(), i.getOwnerName(),
                        i.getOwnerPhone(), i.getPaymentStatus(), i.getPaymentReference(), i.getPaymentScreenshotUrl(),
                        i.getPaymentSubmittedAt()))
                .toList();
    }

    @Transactional
    public void adminSetStatus(Long id, InvitationPaymentStatus status) {
        if (status == InvitationPaymentStatus.UNPAID) {
            throw bad("Use SUBMITTED, VERIFIED or HELD");
        }
        invitations.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"))
                .setPaymentStatus(status);
    }

    // ---- helpers ------------------------------------------------------------------------------

    private void apply(Invitation inv, InvitationForm f) {
        inv.setType(f.type());
        inv.setTitle(f.title().trim());
        inv.setHonoreeName(blankToNull(f.honoreeName()));
        inv.setHonoreeAge(f.honoreeAge());
        inv.setTheme(blankToNull(f.theme()));
        inv.setEventAt(f.eventAt());
        inv.setVenueName(blankToNull(f.venueName()));
        inv.setVenueAddress(blankToNull(f.venueAddress()));
        inv.setMapUrl(requireHttp(f.mapUrl()));
        inv.setMessage(blankToNull(f.message()));
        inv.setDressCode(blankToNull(f.dressCode()));
        inv.setMusicKey(blankToNull(f.musicKey()));
        inv.setExpectedGuests(f.expectedGuests());
        inv.setRsvpEnabled(f.rsvpEnabled() == null || f.rsvpEnabled());
        inv.setRsvpDeadline(f.rsvpDeadline());
        inv.setOwnerName(f.ownerName().trim());
        inv.setOwnerPhone(f.ownerPhone().trim());
        inv.setOwnerEmail(blankToNull(f.ownerEmail()));
        inv.setDetails(blankToNull(f.details()));
    }

    private OwnerInvitation ownerView(Invitation inv) {
        Map<Long, String> names = rsvps.findByInvitationIdOrderByCreatedAtDesc(inv.getId()).stream()
                .collect(Collectors.toMap(InvitationRsvp::getId, InvitationRsvp::getGuestName));
        List<OwnerGift> ownerGifts = gifts.findByInvitationIdOrderByIdAsc(inv.getId()).stream()
                .map(g -> new OwnerGift(g.getId(), g.getName(), g.getNote(), g.getLinkUrl(), g.getTakenByRsvpId() != null,
                        g.getTakenByRsvpId() == null ? null : names.get(g.getTakenByRsvpId())))
                .toList();
        List<InvitationRsvp> all = rsvps.findByInvitationIdOrderByCreatedAtDesc(inv.getId());
        List<RsvpView> views = all.stream()
                .map(r -> new RsvpView(r.getId(), r.getGuestName(), r.isAttending(), r.getPartySize(), r.getMessage(), r.getCreatedAt()))
                .toList();
        int attending = all.stream().filter(InvitationRsvp::isAttending).mapToInt(InvitationRsvp::getPartySize).sum();
        return new OwnerInvitation(inv.getEditToken(), publicView(inv), inv.getPaymentStatus(), inv.getExpectedGuests(),
                inv.getOwnerName(), inv.getOwnerPhone(), inv.getOwnerEmail(), ownerGifts, views, attending);
    }

    private PublicInvitation publicView(Invitation inv) {
        if (inv.getPaymentStatus() == InvitationPaymentStatus.HELD) {
            return new PublicInvitation(true, inv.getSlug(), null, null, null, null, null, null, null, null, null, null,
                    null, null, false, null, null, List.of(), null, List.of(), List.of());
        }
        List<PublicGift> publicGifts = gifts.findByInvitationIdOrderByIdAsc(inv.getId()).stream()
                .map(g -> new PublicGift(g.getId(), g.getName(), g.getNote(), g.getLinkUrl(), g.getTakenByRsvpId() != null))
                .toList();
        List<QrView> qrViews = qrs.findByInvitationIdOrderByIdAsc(inv.getId()).stream()
                .map(q -> new QrView(q.getId(), q.getLabel(), q.getImageUrl()))
                .toList();
        return new PublicInvitation(false, inv.getSlug(), inv.getType(), inv.getTitle(), inv.getHonoreeName(),
                inv.getHonoreeAge(), inv.getTheme(), inv.getEventAt(), inv.getVenueName(), inv.getVenueAddress(),
                inv.getMapUrl(), inv.getMessage(), inv.getDressCode(), inv.getMusicKey(), inv.isRsvpEnabled(),
                inv.getRsvpDeadline(), inv.getCoverPhotoUrl(), photoList(inv), inv.getDetails(), publicGifts, qrViews);
    }

    private Invitation byToken(String token) {
        return invitations.findByEditToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
    }

    /** A live invitation: paid link submitted and not held. */
    private Invitation live(String slug) {
        return invitations.findBySlug(slug)
                .filter(i -> i.getPaymentStatus() == InvitationPaymentStatus.SUBMITTED
                        || i.getPaymentStatus() == InvitationPaymentStatus.VERIFIED)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
    }

    private Invitation requireWedding(Invitation inv) {
        if (inv.getType() != InvitationType.WEDDING) {
            throw bad("The gift registry and gift QR codes are for wedding invitations");
        }
        return inv;
    }

    private String uploadImage(MultipartFile file, String keyPrefix) {
        if (file == null || file.isEmpty()) {
            throw new InvalidFileTypeException("An image is required");
        }
        if (file.getContentType() == null || !IMAGE_TYPES.contains(file.getContentType())) {
            throw new InvalidFileTypeException("Only PNG, JPEG or WebP images are allowed");
        }
        return s3.upload(file, keyPrefix, S3UploadService.Visibility.PUBLIC).url();
    }

    /** Letters and numbers only: the title plus the event date, e.g. mikasbirthday20270123. A number is added if it is taken. */
    private String newSlug(String title, Instant eventAt) {
        String plain = java.text.Normalizer.normalize(title, java.text.Normalizer.Form.NFD).toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        String base = (plain.isEmpty() ? "invitation" : plain.substring(0, Math.min(plain.length(), 50)))
                + eventAt.atZone(java.time.ZoneId.of("Asia/Manila")).format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd"));
        String slug = base;
        for (int n = 2; invitations.existsBySlug(slug); n++) {
            slug = base + n;
        }
        return slug;
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RANDOM.nextBytes(b);
        return b;
    }

    private static List<String> photoList(Invitation inv) {
        if (inv.getPhotoUrls() == null || inv.getPhotoUrls().isBlank()) {
            return new ArrayList<>();
        }
        return Arrays.stream(inv.getPhotoUrls().split("\n")).filter(s -> !s.isBlank()).collect(Collectors.toCollection(ArrayList::new));
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    /** Links shown to guests must be http(s): blocks javascript: URLs in the map and gift links. */
    private static String requireHttp(String url) {
        String u = blankToNull(url);
        if (u != null && !u.regionMatches(true, 0, "https://", 0, 8) && !u.regionMatches(true, 0, "http://", 0, 7)) {
            throw bad("Links must start with http:// or https://");
        }
        return u;
    }

    private static ResponseStatusException bad(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
