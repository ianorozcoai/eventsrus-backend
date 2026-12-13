package com.backend.eventsrus.controller;

import com.backend.eventsrus.dto.InvitationDtos.AdminInvitationRow;
import com.backend.eventsrus.dto.InvitationDtos.PaymentStatusForm;
import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.service.InvitationService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Admin queue for checking invitation payments (covered by the /api/v1/admin/** ADMIN rule). */
@RestController
@RequestMapping("/api/v1/admin/invitations")
@RequiredArgsConstructor
public class AdminInvitationController {

    private final InvitationService service;

    @GetMapping
    public List<AdminInvitationRow> list(@RequestParam(defaultValue = "SUBMITTED") InvitationPaymentStatus status) {
        return service.adminList(status);
    }

    @PatchMapping("/{id}/payment-status")
    public void setStatus(@PathVariable Long id, @Valid @RequestBody PaymentStatusForm form) {
        service.adminSetStatus(id, form.status());
    }
}
