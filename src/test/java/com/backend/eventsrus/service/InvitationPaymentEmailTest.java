package com.backend.eventsrus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.backend.eventsrus.enums.InvitationPaymentStatus;
import com.backend.eventsrus.enums.InvitationType;
import com.backend.eventsrus.model.Invitation;
import com.backend.eventsrus.model.InvitationDraft;
import com.backend.eventsrus.model.User;
import com.backend.eventsrus.repository.InvitationDraftRepository;
import com.backend.eventsrus.repository.InvitationGiftQrRepository;
import com.backend.eventsrus.repository.InvitationGiftRepository;
import com.backend.eventsrus.repository.InvitationRepository;
import com.backend.eventsrus.repository.InvitationRsvpRepository;
import com.backend.eventsrus.repository.UserRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockMultipartFile;

/** The admin email that fires when a buyer sends a payment screenshot. */
class InvitationPaymentEmailTest {

    private final InvitationRepository invitations = mock(InvitationRepository.class);
    private final InvitationDraftRepository drafts = mock(InvitationDraftRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final S3UploadService s3 = mock(S3UploadService.class, RETURNS_DEEP_STUBS);
    private final AdminNotificationEmailService adminEmails = mock(AdminNotificationEmailService.class);
    private InvitationService service;

    private final MockMultipartFile shot = new MockMultipartFile("screenshot", "pay.png", "image/png", new byte[] {1, 2, 3});

    private Invitation invitation(InvitationPaymentStatus status) {
        return Invitation.builder().id(5L).slug("mikasbirthday20270123").editToken("tok").type(InvitationType.BIRTHDAY)
                .title("Mika's birthday").honoreeName("Mika").honoreeAge(7).eventAt(Instant.parse("2027-01-23T07:00:00Z"))
                .venueName("Sunshine Garden").venueAddress("Quezon City").ownerName("Jamie Cruz").ownerPhone("09170000001")
                .paymentStatus(status).build();
    }

    @BeforeEach
    void setUp() {
        service = new InvitationService(invitations, mock(InvitationRsvpRepository.class), mock(InvitationGiftRepository.class),
                mock(InvitationGiftQrRepository.class), s3, mock(RecaptchaVerificationService.class), adminEmails, drafts, users);
        when(s3.upload(any(), anyString(), any()).url()).thenReturn("https://cdn.example/pay.jpg");
    }

    @Test
    void emailsTheAdminWithTheBuyerAndGoogleAccountWhenAPaymentIsSent() {
        Invitation inv = invitation(InvitationPaymentStatus.UNPAID);
        when(invitations.findByEditToken("tok")).thenReturn(Optional.of(inv));
        InvitationDraft draft = mock(InvitationDraft.class);
        when(draft.getUserId()).thenReturn(9L);
        when(drafts.findByInvitationTokenIn(List.of("tok"))).thenReturn(List.of(draft));
        User user = mock(User.class);
        when(user.getEmail()).thenReturn("jamie.google@gmail.com");
        when(users.findById(9L)).thenReturn(Optional.of(user));

        service.submitPayment("tok", "", shot);

        ArgumentCaptor<AdminNotificationEmailService.InvitationPaymentNotice> captor =
                ArgumentCaptor.forClass(AdminNotificationEmailService.InvitationPaymentNotice.class);
        verify(adminEmails).notifyInvitationPaymentPending(captor.capture());
        AdminNotificationEmailService.InvitationPaymentNotice n = captor.getValue();
        assertThat(n.eventType()).isEqualTo("BIRTHDAY");
        assertThat(n.celebrant()).isEqualTo("Mika (turning 7)");
        assertThat(n.venue()).isEqualTo("Sunshine Garden, Quezon City");
        assertThat(n.buyerName()).isEqualTo("Jamie Cruz");
        assertThat(n.buyerPhone()).isEqualTo("09170000001");
        assertThat(n.googleAccountEmail()).isEqualTo("jamie.google@gmail.com");
        assertThat(n.screenshotUrl()).isEqualTo("https://cdn.example/pay.jpg");
        assertThat(n.resubmission()).isFalse();
    }

    @Test
    void marksAResubmissionWhenTheInvitationWasOnHold() {
        when(invitations.findByEditToken("tok")).thenReturn(Optional.of(invitation(InvitationPaymentStatus.HELD)));
        when(drafts.findByInvitationTokenIn(any())).thenReturn(List.of());

        service.submitPayment("tok", "", shot);

        ArgumentCaptor<AdminNotificationEmailService.InvitationPaymentNotice> captor =
                ArgumentCaptor.forClass(AdminNotificationEmailService.InvitationPaymentNotice.class);
        verify(adminEmails).notifyInvitationPaymentPending(captor.capture());
        assertThat(captor.getValue().resubmission()).isTrue();
        assertThat(captor.getValue().googleAccountEmail()).isNull();
    }

    @Test
    void sendsNothingWhenThePaymentIsRejected() {
        when(invitations.findByEditToken("tok")).thenReturn(Optional.of(invitation(InvitationPaymentStatus.VERIFIED)));

        try {
            service.submitPayment("tok", "", shot);
        } catch (org.springframework.web.server.ResponseStatusException expected) {
            // already submitted: 409
        }

        verify(adminEmails, never()).notifyInvitationPaymentPending(any());
    }
}
