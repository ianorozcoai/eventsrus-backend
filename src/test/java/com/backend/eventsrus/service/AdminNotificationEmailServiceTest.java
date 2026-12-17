package com.backend.eventsrus.service;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.backend.eventsrus.enums.Role;
import com.backend.eventsrus.enums.SignupIntent;
import com.backend.eventsrus.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

/**
 * enabled mirrors app.admin-notifications-enabled, which has no default of
 * true anywhere in this repo - only Railway's production environment sets
 * it, so local/dev runs must never actually send mail. That's the one
 * behavior this test suite exists to lock in.
 */
@ExtendWith(MockitoExtension.class)
class AdminNotificationEmailServiceTest {

    @Mock
    private JavaMailSender mailSender;

    private AdminNotificationEmailService service;

    private static final User PLANNER = User.builder()
            .email("new.planner@example.com").firstName("Jamie").lastName("Cruz")
            .role(Role.PLANNER).signupIntent(SignupIntent.PLANNER).build();

    @BeforeEach
    void setUp() {
        service = new AdminNotificationEmailService(mailSender);
        ReflectionTestUtils.setField(service, "adminEmail", "admin.eventsrus@gmail.com");
    }

    @Test
    void sendsNothingWhenDisabled() {
        ReflectionTestUtils.setField(service, "enabled", false);

        service.notifyNewPlanner(PLANNER);

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void sendsToTheFixedAdminAddressWhenEnabled() {
        ReflectionTestUtils.setField(service, "enabled", true);

        service.notifyNewPlanner(PLANNER);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(sent.getTo()).containsExactly("admin.eventsrus@gmail.com");
        org.assertj.core.api.Assertions.assertThat(sent.getText()).contains("new.planner@example.com");
    }

    @Test
    void emailSaysWhereTheAccountSignedUpFrom() {
        ReflectionTestUtils.setField(service, "enabled", true);
        User fromAndroid = User.builder().email("a@example.com").firstName("A").lastName("B")
                .role(Role.PLANNER).signupIntent(SignupIntent.PLANNER).signupSource("ANDROID").build();

        service.notifyNewPlanner(fromAndroid);

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getSubject()).contains("Android app");
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getText()).contains("Signed up from: Android app");
    }

    private static AdminNotificationEmailService.InvitationPaymentNotice notice(boolean resubmission) {
        return new AdminNotificationEmailService.InvitationPaymentNotice(
                "BIRTHDAY", "Mika's birthday", "Mika (turning 7)", java.time.Instant.parse("2027-01-23T07:00:00Z"),
                "Sunshine Garden, Quezon City", "Unicorn party", "mikasbirthday20270123", "Jamie Cruz", "09170000001",
                "jamie@example.com", "jamie.google@gmail.com", null, "https://cdn.example/pay.jpg",
                java.time.Instant.parse("2026-12-17T02:00:00Z"), resubmission);
    }

    @Test
    void invitationPaymentEmailDescribesTheInvitationAndTheBuyer() {
        ReflectionTestUtils.setField(service, "enabled", true);

        service.notifyInvitationPaymentPending(notice(false));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        SimpleMailMessage sent = captor.getValue();
        org.assertj.core.api.Assertions.assertThat(sent.getTo()).containsExactly("admin.eventsrus@gmail.com");
        org.assertj.core.api.Assertions.assertThat(sent.getSubject())
                .isEqualTo("New invitation to verify: Birthday \"Mika's birthday\" (PHP 99)");
        org.assertj.core.api.Assertions.assertThat(sent.getText()).contains(
                "Event type: Birthday", "Title: Mika's birthday", "Celebrant: Mika (turning 7)",
                "Saturday, January 23, 2027 at 3:00 PM (Manila time)", "Venue: Sunshine Garden, Quezon City",
                "Name: Jamie Cruz", "Mobile number: 09170000001", "Email they typed: jamie@example.com",
                "Google account email: jamie.google@gmail.com", "Amount to look for: PHP 99 (GCash)",
                "Reference number: (none, screenshot only)", "Screenshot: https://cdn.example/pay.jpg",
                "https://eventsrus.app/admin/invitation-payments", "https://eventsrus.app/invitation/mikasbirthday20270123");
    }

    @Test
    void invitationPaymentEmailSaysWhenAHeldBuyerSentANewScreenshot() {
        ReflectionTestUtils.setField(service, "enabled", true);

        service.notifyInvitationPaymentPending(notice(true));

        ArgumentCaptor<SimpleMailMessage> captor = ArgumentCaptor.forClass(SimpleMailMessage.class);
        verify(mailSender).send(captor.capture());
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getSubject()).startsWith("New payment screenshot to check:");
        org.assertj.core.api.Assertions.assertThat(captor.getValue().getText()).contains("ON HOLD");
    }

    @Test
    void weddingAndDebutPaymentsExpectP499() {
        org.assertj.core.api.Assertions.assertThat(AdminNotificationEmailService.expectedPrice("WEDDING")).isEqualTo("PHP 499");
        org.assertj.core.api.Assertions.assertThat(AdminNotificationEmailService.expectedPrice("DEBUT")).isEqualTo("PHP 499");
        org.assertj.core.api.Assertions.assertThat(AdminNotificationEmailService.expectedPrice("BAPTISM")).isEqualTo("PHP 99");
    }

    @Test
    void invitationPaymentEmailIsSkippedWhenDisabled() {
        ReflectionTestUtils.setField(service, "enabled", false);

        service.notifyInvitationPaymentPending(notice(false));

        verify(mailSender, never()).send(any(SimpleMailMessage.class));
    }

    @Test
    void neverThrowsEvenWhenSendingFails() {
        ReflectionTestUtils.setField(service, "enabled", true);
        org.mockito.Mockito.doThrow(new org.springframework.mail.MailSendException("smtp down"))
                .when(mailSender).send(any(SimpleMailMessage.class));

        service.notifyNewVendor(PLANNER);
    }
}
