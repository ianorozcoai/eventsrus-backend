package com.backend.eventsrus.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.backend.eventsrus.dto.InvitationFunnelDtos.TrackForm;
import com.backend.eventsrus.model.InvitationVisit;
import com.backend.eventsrus.repository.InvitationDraftRepository;
import com.backend.eventsrus.repository.InvitationRepository;
import com.backend.eventsrus.repository.InvitationVisitRepository;
import com.backend.eventsrus.repository.UserRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class InvitationFunnelServiceTest {

    private final InvitationVisitRepository visits = mock(InvitationVisitRepository.class);
    private final InvitationDraftRepository drafts = mock(InvitationDraftRepository.class);
    private final InvitationRepository invitations = mock(InvitationRepository.class);
    private final UserRepository users = mock(UserRepository.class);
    private final InvitationFunnelService service = new InvitationFunnelService(visits, drafts, invitations, users);

    @Test
    void trackKeepsFurthestStepTitleAndFlags() {
        InvitationVisit v = InvitationVisit.builder().visitorId("abcdefgh1234").furthestStep(2).title("Mika's birthday").build();
        when(visits.findByVisitorId("abcdefgh1234")).thenReturn(Optional.of(v));

        service.track(new TrackForm("abcdefgh1234", 1, "BIRTHDAY", "", true, null, null), "ph");

        assertThat(v.getFurthestStep()).isEqualTo(2);          // never goes backwards
        assertThat(v.getTitle()).isEqualTo("Mika's birthday"); // a blank title does not erase it
        assertThat(v.isGateShown()).isTrue();
        assertThat(v.getCountry()).isEqualTo("PH");
        assertThat(v.isPublished()).isFalse();
    }

    @Test
    void reportCountsEachStepAndListsPeopleWhoLeftBeforeSignIn() {
        InvitationVisit left = InvitationVisit.builder().visitorId("a").title("Ana's debut").type("DEBUT").furthestStep(1).gateShown(true).country("PH").build();
        InvitationVisit browsed = InvitationVisit.builder().visitorId("b").build();
        InvitationVisit paid = InvitationVisit.builder().visitorId("c").title("Ian's baptism").furthestStep(4).gateShown(true).signedIn(true).published(true).country("US").build();
        when(visits.findTop2000ByUpdatedAtAfterOrderByUpdatedAtDesc(any())).thenReturn(List.of(left, browsed, paid));
        when(drafts.findTop500ByInvitationTokenIsNullAndUpdatedAtAfterOrderByUpdatedAtDesc(any())).thenReturn(List.of());
        when(invitations.findTop500ByCreatedAtAfterOrderByCreatedAtDesc(any())).thenReturn(List.of());
        when(users.findAllById(any())).thenReturn(List.of());

        var r = service.report(30);

        assertThat(r.visitors()).isEqualTo(3);
        assertThat(r.started()).isEqualTo(2);
        assertThat(r.reachedSignIn()).isEqualTo(2);
        assertThat(r.signedIn()).isEqualTo(1);
        assertThat(r.published()).isEqualTo(1);
        assertThat(r.abroadVisitors()).isEqualTo(1);
        assertThat(r.leftBeforeSignIn()).hasSize(1);
        assertThat(r.leftBeforeSignIn().get(0).title()).isEqualTo("Ana's debut");
        assertThat(r.leftBeforeSignIn().get(0).reachedStep()).isEqualTo("Look");
        assertThat(r.countries()).extracting("country").containsExactlyInAnyOrder("PH", "US", null);
        var us = r.countries().stream().filter(c -> "US".equals(c.country())).findFirst().orElseThrow();
        assertThat(us.published()).isEqualTo(1);
    }
}
