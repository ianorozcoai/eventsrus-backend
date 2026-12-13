package com.backend.eventsrus.service;

import com.backend.eventsrus.dto.InvitationDtos.DraftForm;
import com.backend.eventsrus.dto.InvitationDtos.DraftRow;
import com.backend.eventsrus.dto.InvitationDtos.DraftView;
import com.backend.eventsrus.model.Invitation;
import com.backend.eventsrus.model.InvitationDraft;
import com.backend.eventsrus.repository.InvitationDraftRepository;
import com.backend.eventsrus.repository.InvitationRepository;
import com.backend.eventsrus.repository.UserRepository;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Saves an unfinished invitation against the signed-in account so it can be resumed from any device. */
@Service
@RequiredArgsConstructor
public class InvitationDraftService {

    private static final int MAX_DRAFTS = 20;

    private final InvitationDraftRepository drafts;
    private final InvitationRepository invitations;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public List<DraftRow> list(String email) {
        return drafts.findByUserIdOrderByUpdatedAtDesc(userId(email)).stream().map(d -> {
            Invitation inv = d.getInvitationToken() == null ? null : invitations.findByEditToken(d.getInvitationToken()).orElse(null);
            return new DraftRow(d.getId(), d.getType(), d.getTitle(), d.getStep(), d.getUpdatedAt(),
                    inv == null ? null : inv.getSlug(), inv == null ? null : inv.getEditToken(),
                    inv == null ? null : inv.getPaymentStatus());
        }).toList();
    }

    @Transactional(readOnly = true)
    public DraftView get(String email, Long id) {
        return view(owned(email, id));
    }

    @Transactional
    public DraftView create(String email, DraftForm form) {
        Long uid = userId(email);
        if (drafts.countByUserId(uid) >= MAX_DRAFTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "You can keep up to " + MAX_DRAFTS + " invitations. Delete one first.");
        }
        InvitationDraft d = InvitationDraft.builder().userId(uid).build();
        apply(d, form);
        return view(drafts.save(d));
    }

    @Transactional
    public DraftView update(String email, Long id, DraftForm form) {
        InvitationDraft d = owned(email, id);
        apply(d, form);
        return view(d);
    }

    @Transactional
    public void delete(String email, Long id) {
        drafts.delete(owned(email, id));
    }

    private void apply(InvitationDraft d, DraftForm f) {
        d.setType(f.type());
        d.setTitle(f.title());
        d.setStep(f.step() == null ? 0 : f.step());
        d.setState(f.state());
        if (f.invitationToken() != null) {
            d.setInvitationToken(f.invitationToken());
        }
    }

    private InvitationDraft owned(String email, Long id) {
        return drafts.findByIdAndUserId(id, userId(email))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
    }

    private Long userId(String email) {
        return users.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Please sign in")).getId();
    }

    private DraftView view(InvitationDraft d) {
        return new DraftView(d.getId(), d.getType(), d.getTitle(), d.getStep(), d.getState(), d.getInvitationToken(), d.getUpdatedAt());
    }
}
