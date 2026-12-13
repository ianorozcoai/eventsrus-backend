package com.backend.eventsrus.controller;

import com.backend.eventsrus.dto.InvitationDtos.GiftForm;
import com.backend.eventsrus.dto.InvitationDtos.InvitationForm;
import com.backend.eventsrus.dto.InvitationDtos.OwnerInvitation;
import com.backend.eventsrus.dto.InvitationDtos.PledgeForm;
import com.backend.eventsrus.dto.InvitationDtos.PublicInvitation;
import com.backend.eventsrus.dto.InvitationDtos.RsvpForm;
import com.backend.eventsrus.dto.InvitationDtos.RsvpResult;
import com.backend.eventsrus.dto.InvitationFunnelDtos.TrackForm;
import com.backend.eventsrus.service.InvitationFunnelService;
import com.backend.eventsrus.service.InvitationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/**
 * Public API for the paid invitation product (no login). Guests use /{slug}; the owner uses the secret
 * /manage/{token}. The whole /api/v1/invitations/** tree is permitAll in SecurityConfig.
 */
@RestController
@RequestMapping("/api/v1/invitations")
@RequiredArgsConstructor
public class InvitationController {

    private final InvitationService service;
    private final InvitationFunnelService funnel;

    /** Anonymous progress ping from the wizard (admin funnel report). The country comes from the web server's relay. */
    @PostMapping("/track")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void track(@Valid @RequestBody TrackForm form,
            @RequestHeader(value = "X-Visitor-Country", required = false) String country) {
        funnel.track(form, country);
    }

    @PostMapping
    public OwnerInvitation create(@Valid @RequestBody InvitationForm form) {
        return service.create(form);
    }

    // ---- guests ----

    @GetMapping("/{slug}")
    public PublicInvitation get(@PathVariable String slug) {
        return service.getPublic(slug);
    }

    @PostMapping("/{slug}/rsvp")
    public RsvpResult rsvp(@PathVariable String slug, @Valid @RequestBody RsvpForm form) {
        return service.rsvp(slug, form);
    }

    @PostMapping("/{slug}/gifts/{giftId}/pledge")
    public PublicInvitation pledge(@PathVariable String slug, @PathVariable Long giftId,
            @Valid @RequestBody PledgeForm form) {
        return service.pledge(slug, giftId, form.rsvpToken());
    }

    // ---- owner (secret token) ----

    @GetMapping("/manage/{token}")
    public OwnerInvitation owner(@PathVariable String token) {
        return service.getOwner(token);
    }

    @PutMapping("/manage/{token}")
    public OwnerInvitation update(@PathVariable String token, @Valid @RequestBody InvitationForm form) {
        return service.update(token, form);
    }

    @PostMapping(value = "/manage/{token}/photos", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OwnerInvitation addPhoto(@PathVariable String token, @RequestParam MultipartFile file,
            @RequestParam(defaultValue = "false") boolean cover) {
        return service.addPhoto(token, file, cover);
    }

    @DeleteMapping("/manage/{token}/photos")
    public OwnerInvitation removePhoto(@PathVariable String token, @RequestParam String url) {
        return service.removePhoto(token, url);
    }

    @PostMapping(value = "/manage/{token}/payment", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OwnerInvitation payment(@PathVariable String token, @RequestParam(required = false) String reference,
            @RequestParam MultipartFile screenshot) {
        return service.submitPayment(token, reference, screenshot);
    }

    @PostMapping("/manage/{token}/gifts")
    public OwnerInvitation addGift(@PathVariable String token, @Valid @RequestBody GiftForm form) {
        return service.addGift(token, form);
    }

    @DeleteMapping("/manage/{token}/gifts/{giftId}")
    public OwnerInvitation removeGift(@PathVariable String token, @PathVariable Long giftId) {
        return service.removeGift(token, giftId);
    }

    @PostMapping(value = "/manage/{token}/qrs", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public OwnerInvitation addQr(@PathVariable String token, @RequestParam String label,
            @RequestParam MultipartFile image) {
        return service.addQr(token, label, image);
    }

    @DeleteMapping("/manage/{token}/qrs/{qrId}")
    public OwnerInvitation removeQr(@PathVariable String token, @PathVariable Long qrId) {
        return service.removeQr(token, qrId);
    }
}
