package com.backend.eventsrus.controller;

import com.backend.eventsrus.dto.InvitationDtos.AdminInvitationRow;
import com.backend.eventsrus.dto.InvitationDtos.PaymentStatusForm;
import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.service.InvitationService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import com.backend.eventsrus.dto.InvitationFunnelDtos.FunnelReport;
import com.backend.eventsrus.service.InvitationFunnelService;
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
    private final InvitationFunnelService funnel;

    /** Same queue as the list above, plus the buyer's contact details for the admin Payments page. */
    @GetMapping("/payments")
    public java.util.List<com.backend.eventsrus.dto.InvitationFunnelDtos.PaymentRow> payments(
            @RequestParam(defaultValue = "SUBMITTED") InvitationPaymentStatus status) {
        return funnel.payments(status);
    }

    @GetMapping("/funnel")
    public FunnelReport funnel(@RequestParam(defaultValue = "30") int days) {
        return funnel.report(days <= 7 ? 7 : days <= 30 ? 30 : 90);
    }

    @GetMapping
    public List<AdminInvitationRow> list(@RequestParam(defaultValue = "SUBMITTED") InvitationPaymentStatus status) {
        return service.adminList(status);
    }

    @PatchMapping("/{id}/payment-status")
    public void setStatus(@PathVariable Long id, @Valid @RequestBody PaymentStatusForm form) {
        service.adminSetStatus(id, form.status());
    }
}
