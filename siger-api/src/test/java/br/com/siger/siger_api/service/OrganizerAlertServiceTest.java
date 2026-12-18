package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.MeetingOrganizerAlert;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingOrganizerAlertRepository;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
class OrganizerAlertServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 9, 20, 10, 0);
    private static final Duration GRACE = Duration.ofMinutes(10);

    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private MeetingOrganizerAlertRepository alertRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ParticipantRepository participantRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private NotificationPreferenceService preferenceService;

    private OrganizerAlertService service;

    @BeforeEach
    void setUp() {
        TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));
        service = new OrganizerAlertService(meetingRepository, alertRepository, notificationRepository,
                participantRepository, emailService, preferenceService, transactionTemplate, GRACE.toMinutes());
        // Default: ninguém desativou o e-mail.
        lenient().when(preferenceService.filterEmailEnabled(any(), anyCollection()))
                .thenAnswer(invocation -> new HashSet<>(invocation.<Collection<Long>>getArgument(1)));
    }

    @Test
    void queriesOnlyStartableMeetingsWithActiveOrganizerInTheOneHourWindow() {
        when(meetingRepository.findWithoutConfirmationForAlert(any(), any(), any(), any(), any()))
                .thenReturn(List.of());

        int alerted = service.processar(NOW);

        assertThat(alerted).isZero();
        verify(meetingRepository).findWithoutConfirmationForAlert(
                EnumMeetingStatus.NAO_INICIADO,
                EnumUserStatus.ATIVO,
                EnumParticipantParticipation.SIM,
                NOW.plusHours(1),
                NOW.plusHours(1).minusMinutes(10));
    }

    @Test
    void alertsTheOrganizerByInAppAndEmailIgnoringTheOrganizersOwnRow() {
        User organizer = user(99L, "Organizador");
        Meeting meeting = meeting(10L, organizer);
        stubMeetings(meeting);
        when(participantRepository.findByMeetingId(10L)).thenReturn(List.of(
                participant(organizer, EnumParticipantParticipation.TALVEZ),
                participant(user(1L, "Ana"), EnumParticipantParticipation.TALVEZ),
                participant(user(2L, "Bia"), EnumParticipantParticipation.TALVEZ),
                participant(user(3L, "Caio"), EnumParticipantParticipation.NAO)));
        when(emailService.sendOrganizerNoConfirmationAlert(any(), anyInt(), anyInt(), anyInt())).thenReturn(true);

        int alerted = service.processar(NOW);

        assertThat(alerted).isEqualTo(1);
        verify(emailService).sendOrganizerNoConfirmationAlert(meeting, 3, 2, 1);

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(notification.capture());
        assertThat(notification.getValue().getUser()).isSameAs(organizer);
        assertThat(notification.getValue().getMeeting()).isSameAs(meeting);
        assertThat(notification.getValue().getType()).isEqualTo(EnumNotificationType.ORGANIZER_NO_CONFIRMATION);
        assertThat(notification.getValue().getTitle()).isEqualTo("Nenhuma presença confirmada");
        assertThat(notification.getValue().getMessage())
                .contains("\"Planejamento\"", "20/09/2026 às 11:00", "2 sem resposta, 1 recusaram");
    }

    @Test
    void recordsAlertWithMeetingDateSnapshotForIdempotency() {
        Meeting meeting = meeting(10L, user(99L, "Organizador"));
        stubMeetings(meeting);
        when(participantRepository.findByMeetingId(10L)).thenReturn(List.of());
        when(emailService.sendOrganizerNoConfirmationAlert(any(), anyInt(), anyInt(), anyInt())).thenReturn(true);

        service.processar(NOW);

        ArgumentCaptor<MeetingOrganizerAlert> alert = ArgumentCaptor.forClass(MeetingOrganizerAlert.class);
        verify(alertRepository).saveAndFlush(alert.capture());
        assertThat(alert.getValue().getMeeting()).isSameAs(meeting);
        assertThat(alert.getValue().getMeetingDate()).isEqualTo(meeting.getEstimatedMeetingDate());
        assertThat(alert.getValue().getSentAt()).isEqualTo(NOW);
    }

    @Test
    void usesTheNoInviteesTextWhenOnlyTheOrganizerIsInTheMeeting() {
        User organizer = user(99L, "Organizador");
        Meeting meeting = meeting(10L, organizer);
        stubMeetings(meeting);
        when(participantRepository.findByMeetingId(10L))
                .thenReturn(List.of(participant(organizer, EnumParticipantParticipation.SIM)));
        when(emailService.sendOrganizerNoConfirmationAlert(any(), anyInt(), anyInt(), anyInt())).thenReturn(true);

        int alerted = service.processar(NOW);

        assertThat(alerted).isEqualTo(1);
        verify(emailService).sendOrganizerNoConfirmationAlert(meeting, 0, 0, 0);

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(notification.capture());
        assertThat(notification.getValue().getMessage()).contains("nenhum participante foi convidado");
    }

    @Test
    void skipsMeetingWhenAlertAlreadyRegisteredAndKeepsProcessingTheOthers() {
        User organizer = user(99L, "Organizador");
        Meeting duplicated = meeting(10L, organizer);
        Meeting other = meeting(11L, organizer);
        stubMeetings(duplicated, other);
        when(participantRepository.findByMeetingId(any())).thenReturn(List.of());
        when(alertRepository.saveAndFlush(any(MeetingOrganizerAlert.class)))
                .thenThrow(new DataIntegrityViolationException("uq_meeting_organizer_alert"))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(emailService.sendOrganizerNoConfirmationAlert(any(), anyInt(), anyInt(), anyInt())).thenReturn(true);

        int alerted = service.processar(NOW);

        assertThat(alerted).isEqualTo(1);
        verify(emailService, never()).sendOrganizerNoConfirmationAlert(same(duplicated), anyInt(), anyInt(), anyInt());
        verify(emailService).sendOrganizerNoConfirmationAlert(same(other), anyInt(), anyInt(), anyInt());
        verify(notificationRepository, times(1)).save(any(Notification.class));
    }

    @Test
    void emailFailureDoesNotLoseInAppNotificationNorStopOtherMeetings() {
        User organizer = user(99L, "Organizador");
        Meeting first = meeting(10L, organizer);
        Meeting second = meeting(11L, organizer);
        stubMeetings(first, second);
        when(participantRepository.findByMeetingId(any())).thenReturn(List.of());
        when(emailService.sendOrganizerNoConfirmationAlert(same(first), anyInt(), anyInt(), anyInt()))
                .thenThrow(new IllegalStateException("sendgrid fora do ar"));
        when(emailService.sendOrganizerNoConfirmationAlert(same(second), anyInt(), anyInt(), anyInt()))
                .thenReturn(false);

        int alerted = service.processar(NOW);

        assertThat(alerted).isEqualTo(2);
        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(emailService).sendOrganizerNoConfirmationAlert(same(second), anyInt(), anyInt(), anyInt());
    }

    @Test
    void recordsInAppNotificationButSkipsEmailWhenOrganizerDisabledThePreference() {
        Meeting meeting = meeting(10L, user(99L, "Organizador"));
        stubMeetings(meeting);
        when(participantRepository.findByMeetingId(10L)).thenReturn(List.of());
        when(preferenceService.filterEmailEnabled(eq(EnumNotificationType.ORGANIZER_NO_CONFIRMATION), anyCollection()))
                .thenReturn(Set.of());

        int alerted = service.processar(NOW);

        assertThat(alerted).isEqualTo(1);
        verify(notificationRepository).save(any(Notification.class));
        verify(emailService, never()).sendOrganizerNoConfirmationAlert(any(), anyInt(), anyInt(), anyInt());
    }

    private void stubMeetings(Meeting... meetings) {
        when(meetingRepository.findWithoutConfirmationForAlert(any(), any(), any(), any(), any()))
                .thenReturn(List.of(meetings));
    }

    private Meeting meeting(Long id, User organizer) {
        Meeting meeting = Meeting.builder().title("Planejamento").location("Sala 1")
                .estimatedMeetingDate(NOW.plusHours(1)).status(EnumMeetingStatus.NAO_INICIADO).user(organizer).build();
        meeting.setId(id);
        return meeting;
    }

    private User user(Long id, String name) {
        User user = User.builder().name(name).email(name.toLowerCase() + "@siger.com")
                .status(EnumUserStatus.ATIVO).build();
        user.setId(id);
        return user;
    }

    private Participant participant(User user, EnumParticipantParticipation participation) {
        return Participant.builder().user(user).participation(participation).build();
    }
}
