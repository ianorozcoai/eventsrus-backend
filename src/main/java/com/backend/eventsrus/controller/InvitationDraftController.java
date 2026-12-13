package com.backend.eventsrus.controller;

import com.backend.eventsrus.dto.InvitationDtos.DraftForm;
import com.backend.eventsrus.dto.InvitationDtos.DraftRow;
import com.backend.eventsrus.dto.InvitationDtos.DraftView;
import com.backend.eventsrus.service.InvitationDraftService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Signed-in "My invitations" dashboard: saved, unfinished and published invitations of one account. */
@RestController
@RequestMapping("/api/v1/invitation-drafts")
@RequiredArgsConstructor
public class InvitationDraftController {

    private final InvitationDraftService service;

    @GetMapping
    public List<DraftRow> list(Authentication auth) {
        return service.list(auth.getName());
    }

    @GetMapping("/{id}")
    public DraftView get(@PathVariable Long id, Authentication auth) {
        return service.get(auth.getName(), id);
    }

    @PostMapping
    public DraftView create(@Valid @RequestBody DraftForm form, Authentication auth) {
        return service.create(auth.getName(), form);
    }

    @PutMapping("/{id}")
    public DraftView update(@PathVariable Long id, @Valid @RequestBody DraftForm form, Authentication auth) {
        return service.update(auth.getName(), id, form);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable Long id, Authentication auth) {
        service.delete(auth.getName(), id);
    }
}
