package com.backend.eventsrus.service;

import com.backend.eventsrus.model.User;
import com.backend.eventsrus.util.SignupSource;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * Emails a fixed admin inbox whenever a brand-new planner account is
 * created (see UserService#createFromGoogle) or an existing account
 * finishes vendor onboarding for the first time (see
 * UserService#becomeVendor) - "new vendor" deliberately means a completed
 * onboarding, not just someone who picked the vendor door at signup, since
 * the admin vendors page already tracks that half-finished state on its
 * own "Incomplete Sign-ups" tab.
 *
 * enabled is only ever true in Railway's production environment -
 * app.admin-notifications-enabled has no default of true in any properties
 * file committed to this repo (see application.properties), so local/dev
 * runs never send real email no matter which profile is active.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AdminNotificationEmailService {

    private final JavaMailSender mailSender;

    @Value("${app.admin-notification-email}")
    private String adminEmail;

    @Value("${app.admin-notifications-enabled}")
    private boolean enabled;

    // @Async so a slow/unreachable SMTP server can never add latency to, or
    // fail, the signup/onboarding request that triggered it - the calling
    // transaction has already committed by the time this runs.
    @Async
    public void notifyNewPlanner(User user) {
        send("New planner signed up on EventsRUs (" + SignupSource.label(user.getSignupSource()) + ")",
                "A new planner account was just created.\n\n"
                        + "Name: " + displayName(user) + "\n"
                        + "Email: " + user.getEmail() + "\n"
                        + "Signed up from: " + SignupSource.label(user.getSignupSource()));
    }

    @Async
    public void notifyNewVendor(User user) {
        send("New vendor signed up on EventsRUs (" + SignupSource.label(user.getSignupSource()) + ")",
                "An account just finished vendor onboarding.\n\n"
                        + "Name: " + displayName(user) + "\n"
                        + "Email: " + user.getEmail() + "\n"
                        + "Signed up from: " + SignupSource.label(user.getSignupSource()));
    }

    // PayPal's own retry/dunning schedule handles the subscription itself
    // (it fires BILLING.SUBSCRIPTION.SUSPENDED/CANCELLED later if retries
    // are exhausted - see PayPalWebhookService) - this is just an early
    // heads-up so support can proactively follow up before that happens.
    @Async
    public void notifyPaymentFailed(User vendor) {
        send("PayPal subscription payment failed",
                "A vendor's subscription renewal payment failed.\n\n"
                        + "Name: " + displayName(vendor) + "\n"
                        + "Email: " + vendor.getEmail());
    }

    // A user reported a message, review, storefront or person (see
    // ModerationService). Only a heads-up: nothing is hidden or removed
    // until the admin looks at it.
    @Async
    // Takes plain text (not the entity) because this runs on another thread,
    // where the report's lazy user relations could no longer be loaded.
    public void notifyNewReport(
            String contentType, Long contentId, String reason, String details, String reportedName,
            String reporterName) {
        send("New report on EventsRUs: " + reason,
                "A user reported something.\n\n"
                        + "Type: " + contentType + " (id " + contentId + ")\n"
                        + "Reason: " + reason + "\n"
                        + "Details: " + (details != null ? details : "(none)") + "\n"
                        + "Reported user: " + reportedName + "\n"
                        + "Reported by: " + reporterName + "\n\n"
                        + "Nothing has been hidden or removed. See the full list at GET /api/v1/admin/reports.");
    }

    /** Everything the admin needs to understand an invitation payment without opening the admin page. Plain values (not entities) because the email is built on another thread. */
    public record InvitationPaymentNotice(
            String eventType, String title, String celebrant, Instant eventAt, String venue,
            String theme, String slug, String buyerName, String buyerPhone, String buyerEmail,
            String googleAccountEmail, String paymentReference, String screenshotUrl,
            Instant submittedAt, boolean resubmission) {
    }

    private static final String SITE = "https://eventsrus.app";
    private static final ZoneId MANILA = ZoneId.of("Asia/Manila");
    private static final DateTimeFormatter WHEN = DateTimeFormatter.ofPattern("EEEE, MMMM d, yyyy 'at' h:mm a", Locale.ENGLISH);

    // shortcut: same prices as the admin Payments page (web), kept in two places, move to one setting if prices change often.
    static String expectedPrice(String eventType) {
        return "DEBUT".equals(eventType) || "WEDDING".equals(eventType) ? "PHP 499" : "PHP 99";
    }

    // Sent right after a buyer uploads a payment screenshot (also when a held buyer sends a new one).
    // The invitation is already live for guests at this point; the admin decides Verify or Hold.
    @Async
    public void notifyInvitationPaymentPending(InvitationPaymentNotice n) {
        String type = capitalize(n.eventType());
        String price = expectedPrice(n.eventType());
        String subject = (n.resubmission() ? "New payment screenshot to check: " : "New invitation to verify: ")
                + type + " \"" + n.title() + "\" (" + price + ")";
        String body = (n.resubmission()
                ? "A buyer whose invitation was ON HOLD just sent a NEW payment screenshot. Please check it again.\n"
                : "A buyer just paid for a new digital invitation and sent a GCash screenshot. Please check it.\n")
                + "The invitation is already live for guests until you decide. Open the admin page and click Verify or Hold.\n\n"
                + "WHAT THE INVITATION IS\n"
                + "Event type: " + type + "\n"
                + "Title: " + n.title() + "\n"
                + (blank(n.celebrant()) ? "" : "Celebrant: " + n.celebrant() + "\n")
                + "Event date: " + n.eventAt().atZone(MANILA).format(WHEN) + " (Manila time)\n"
                + (blank(n.venue()) ? "" : "Venue: " + n.venue() + "\n")
                + (blank(n.theme()) ? "" : "Theme: " + n.theme() + "\n")
                + "\nWHO BOUGHT IT (contact them if the payment looks wrong)\n"
                + "Name: " + n.buyerName() + "\n"
                + "Mobile number: " + n.buyerPhone() + "\n"
                + "Email they typed: " + (blank(n.buyerEmail()) ? "(none given)" : n.buyerEmail()) + "\n"
                + "Google account email: " + (blank(n.googleAccountEmail()) ? "(not found)" : n.googleAccountEmail()) + "\n"
                + "\nPAYMENT TO CHECK\n"
                + "Amount to look for: " + price + " (GCash)\n"
                + "Reference number: " + (blank(n.paymentReference()) ? "(none, screenshot only)" : n.paymentReference()) + "\n"
                + "Screenshot: " + n.screenshotUrl() + "\n"
                + "Sent at: " + n.submittedAt().atZone(MANILA).format(WHEN) + " (Manila time)\n"
                + "\nLINKS\n"
                + "Check and verify: " + SITE + "/admin/invitation-payments\n"
                + "Guest link (public now): " + SITE + "/invitation/" + n.slug() + "\n";
        send(subject, body);
    }

    private static boolean blank(String s) {
        return s == null || s.isBlank();
    }

    private static String capitalize(String enumName) {
        return enumName == null || enumName.isEmpty() ? "" : enumName.charAt(0) + enumName.substring(1).toLowerCase(Locale.ENGLISH);
    }

    private String displayName(User user) {
        if (user.getFirstName() == null) {
            return user.getEmail();
        }
        return user.getLastName() != null ? user.getFirstName() + " " + user.getLastName() : user.getFirstName();
    }

    private void send(String subject, String body) {
        if (!enabled) {
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setTo(adminEmail);
            message.setSubject(subject);
            message.setText(body);
            mailSender.send(message);
        } catch (Exception e) {
            // Never let a notification failure surface anywhere - this
            // runs after the real work is already done.
            log.error("Failed to send admin notification email ('{}')", subject, e);
        }
    }
}
