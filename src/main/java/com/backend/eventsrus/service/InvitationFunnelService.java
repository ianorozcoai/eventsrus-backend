package com.backend.eventsrus.service;

import com.backend.eventsrus.dto.InvitationFunnelDtos.CountryRow;
import com.backend.eventsrus.dto.InvitationFunnelDtos.DraftRow;
import com.backend.eventsrus.dto.InvitationFunnelDtos.FunnelReport;
import com.backend.eventsrus.dto.InvitationFunnelDtos.InvitationRow;
import com.backend.eventsrus.dto.InvitationFunnelDtos.PaymentRow;
import com.backend.eventsrus.dto.InvitationFunnelDtos.TrackForm;
import com.backend.eventsrus.dto.InvitationFunnelDtos.VisitRow;
import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.model.InvitationDraft;
import com.backend.eventsrus.model.InvitationVisit;
import com.backend.eventsrus.model.User;
import com.backend.eventsrus.repository.InvitationDraftRepository;
import com.backend.eventsrus.repository.InvitationRepository;
import com.backend.eventsrus.repository.InvitationVisitRepository;
import com.backend.eventsrus.repository.UserRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Records how far each browser gets in the invitation wizard and builds the admin funnel report.
 * shortcut: the tracker endpoint is open and has no rate limit, so someone could fill the table with fake
 * visitors. Add a per-IP limit if the numbers ever look inflated.
 */
@Service
@RequiredArgsConstructor
public class InvitationFunnelService {

    static final String[] STEPS = {"Details", "Look", "Extras", "Preview", "Publish"};
    private static final Set<String> TYPES = Set.of("BIRTHDAY", "BAPTISM", "DEBUT", "WEDDING");

    private final InvitationVisitRepository visits;
    private final InvitationDraftRepository drafts;
    private final InvitationRepository invitations;
    private final UserRepository users;

    @Transactional
    public void track(TrackForm f, String country) {
        InvitationVisit v = visits.findByVisitorId(f.visitorId())
                .orElseGet(() -> InvitationVisit.builder().visitorId(f.visitorId()).build());
        if (f.step() != null) {
            v.setFurthestStep(Math.max(v.getFurthestStep(), Math.min(Math.max(f.step(), 0), STEPS.length - 1)));
        }
        if (f.type() != null && TYPES.contains(f.type())) {
            v.setType(f.type());
        }
        if (f.title() != null && !f.title().isBlank()) {
            v.setTitle(f.title().trim());
        }
        if (Boolean.TRUE.equals(f.gate())) {
            v.setGateShown(true);
        }
        if (Boolean.TRUE.equals(f.signedIn())) {
            v.setSignedIn(true);
        }
        if (f.slug() != null && !f.slug().isBlank()) {
            v.setPublished(true);
            v.setInvitationSlug(f.slug());
        }
        if (country != null && country.matches("[A-Za-z]{2}") && v.getCountry() == null) {
            v.setCountry(country.toUpperCase());
        }
        visits.save(v);
    }

    @Transactional(readOnly = true)
    public FunnelReport report(int days) {
        Instant since = Instant.now().minus(Duration.ofDays(days));
        List<InvitationVisit> vs = visits.findTop2000ByUpdatedAtAfterOrderByUpdatedAtDesc(since);

        long started = vs.stream().filter(v -> hasTitle(v) || v.getFurthestStep() >= 1).count();
        long reached = vs.stream().filter(v -> v.isGateShown() || v.isSignedIn()).count();
        long signedIn = vs.stream().filter(InvitationVisit::isSignedIn).count();
        long published = vs.stream().filter(InvitationVisit::isPublished).count();
        long abroad = vs.stream().filter(v -> v.getCountry() != null && !"PH".equals(v.getCountry())).count();

        List<VisitRow> left = vs.stream()
                .filter(v -> !v.isSignedIn() && hasTitle(v))
                .map(v -> new VisitRow(v.getTitle(), v.getType(), STEPS[v.getFurthestStep()], v.isGateShown(),
                        v.getCountry(), v.getUpdatedAt()))
                .toList();

        List<InvitationDraft> ds = drafts.findTop500ByInvitationTokenIsNullAndUpdatedAtAfterOrderByUpdatedAtDesc(since);
        Map<Long, User> owners = new HashMap<>();
        users.findAllById(ds.stream().map(InvitationDraft::getUserId).collect(Collectors.toSet()))
                .forEach(u -> owners.put(u.getId(), u));
        List<DraftRow> draftRows = ds.stream().map(d -> {
            User u = owners.get(d.getUserId());
            String name = u == null ? "" : ((u.getFirstName() == null ? "" : u.getFirstName()) + " "
                    + (u.getLastName() == null ? "" : u.getLastName())).trim();
            return new DraftRow(d.getTitle(), d.getType(), STEPS[Math.min(Math.max(d.getStep(), 0), STEPS.length - 1)],
                    name, u == null ? null : u.getEmail(), d.getUpdatedAt());
        }).toList();

        var inv = invitations.findTop500ByCreatedAtAfterOrderByCreatedAtDesc(since);
        Map<String, String> countryBySlug = new HashMap<>();
        vs.stream().filter(v -> v.getInvitationSlug() != null && v.getCountry() != null)
                .forEach(v -> countryBySlug.put(v.getInvitationSlug(), v.getCountry()));
        Map<String, InvitationPaymentStatus> statusBySlug = new HashMap<>();
        inv.forEach(i -> statusBySlug.put(i.getSlug(), i.getPaymentStatus()));
        List<InvitationRow> invRows = inv.stream()
                .map(i -> new InvitationRow(i.getTitle(), i.getType().name(), i.getSlug(), i.getOwnerName(),
                        i.getOwnerPhone(), i.getPaymentStatus(), i.getCreatedAt(), countryBySlug.get(i.getSlug())))
                .toList();

        // null key = country unknown (no Cloudflare header, e.g. before the site was behind Cloudflare).
        Map<String, List<InvitationVisit>> byCountry = new HashMap<>();
        for (InvitationVisit v : vs) {
            byCountry.computeIfAbsent(v.getCountry() == null ? "" : v.getCountry(), k -> new java.util.ArrayList<>()).add(v);
        }
        List<CountryRow> countries = byCountry.entrySet().stream().map(e -> {
            List<InvitationVisit> g = e.getValue();
            return new CountryRow(e.getKey().isEmpty() ? null : e.getKey(), g.size(),
                    g.stream().filter(v -> hasTitle(v) || v.getFurthestStep() >= 1).count(),
                    g.stream().filter(v -> v.isGateShown() || v.isSignedIn()).count(),
                    g.stream().filter(InvitationVisit::isSignedIn).count(),
                    g.stream().filter(InvitationVisit::isPublished).count(),
                    g.stream().filter(v -> v.isPublished()
                            && statusBySlug.get(v.getInvitationSlug()) == InvitationPaymentStatus.VERIFIED).count());
        }).sorted((a, b) -> Long.compare(b.visitors(), a.visitors())).toList();

        return new FunnelReport(days, vs.size(), started, reached, signedIn, published, abroad, ds.size(),
                ds.stream().filter(d -> d.getStep() >= STEPS.length - 1).count(),
                inv.stream().filter(i -> i.getPaymentStatus() == InvitationPaymentStatus.SUBMITTED).count(),
                inv.stream().filter(i -> i.getPaymentStatus() == InvitationPaymentStatus.VERIFIED).count(),
                inv.stream().filter(i -> i.getPaymentStatus() == InvitationPaymentStatus.HELD).count(),
                left, draftRows, invRows, countries);
    }

    /** The payments in one status, oldest first, each with the buyer's contact details (including the Google account email). */
    @Transactional(readOnly = true)
    public List<PaymentRow> payments(InvitationPaymentStatus status) {
        var list = invitations.findByPaymentStatusOrderByPaymentSubmittedAtAsc(status);
        Map<String, Long> userByToken = new HashMap<>();
        drafts.findByInvitationTokenIn(list.stream().map(i -> i.getEditToken()).toList())
                .forEach(d -> userByToken.put(d.getInvitationToken(), d.getUserId()));
        Map<Long, String> emailById = new HashMap<>();
        users.findAllById(userByToken.values()).forEach(u -> emailById.put(u.getId(), u.getEmail()));
        return list.stream().map(i -> new PaymentRow(i.getId(), i.getSlug(), i.getType().name(), i.getTitle(),
                i.getOwnerName(), i.getOwnerPhone(), i.getOwnerEmail(),
                emailById.get(userByToken.get(i.getEditToken())), i.getPaymentStatus(), i.getPaymentReference(),
                i.getPaymentScreenshotUrl(), i.getPaymentSubmittedAt())).toList();
    }

    private static boolean hasTitle(InvitationVisit v) {
        return v.getTitle() != null && !v.getTitle().isBlank();
    }
}
