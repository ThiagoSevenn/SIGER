package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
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
import br.com.siger.siger_api.enums.EnumReminderType;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.MeetingReminder;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingReminderRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
class MeetingReminderServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 9, 20, 10, 0);
    private static final Duration GRACE = Duration.ofMinutes(10);

    @Mock
    private ParticipantRepository participantRepository;
    @Mock
    private MeetingReminderRepository reminderRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private NotificationPreferenceService preferenceService;

    private MeetingReminderService service;

    @BeforeEach
    void setUp() {
        TransactionTemplate transactionTemplate = new TransactionTemplate(mock(PlatformTransactionManager.class));
        service = new MeetingReminderService(participantRepository, reminderRepository, notificationRepository,
                emailService, preferenceService, transactionTemplate, GRACE.toMinutes());
        // Default: ninguém desativou o e-mail.
        lenient().when(preferenceService.filterEmailEnabled(any(), anyCollection()))
                .thenAnswer(invocation -> new HashSet<>(invocation.<Collection<Long>>getArgument(1)));
    }

    @Test
    void windowForUsesLeadTimeAndGraceAsBounds() {
        MeetingReminderService.Window h24 = MeetingReminderService.windowFor(EnumReminderType.H24, NOW, GRACE);
        assertThat(h24.upperInclusive()).isEqualTo(NOW.plusHours(24));
        assertThat(h24.lowerExclusive()).isEqualTo(NOW.plusHours(24).minusMinutes(10));

        MeetingReminderService.Window h1 = MeetingReminderService.windowFor(EnumReminderType.H1, NOW, GRACE);
        assertThat(h1.upperInclusive()).isEqualTo(NOW.plusHours(1));
        assertThat(h1.lowerExclusive()).isEqualTo(NOW.plusMinutes(50));
    }

    @Test
    void queriesOnlyEligibleMeetingsParticipationsAndUsers() {
        when(participantRepository.findEligibleForReminder(any(), any(), any(), any(), any(), any()))
                .thenReturn(List.of());

        service.processar(EnumReminderType.H24, NOW);

        ArgumentCaptor<Collection<EnumParticipantParticipation>> participations = ArgumentCaptor.forClass(Collection.class);
        verify(participantRepository).findEligibleForReminder(
                eq(EnumMeetingStatus.NAO_INICIADO),
                eq(EnumUserStatus.ATIVO),
                participations.capture(),
                eq(EnumReminderType.H24),
                eq(NOW.plusHours(24)),
                eq(NOW.plusHours(24).minusMinutes(10)));
        assertThat(participations.getValue())
                .containsExactlyInAnyOrder(EnumParticipantParticipation.SIM, EnumParticipantParticipation.TALVEZ);
    }

    @Test
    void notifiesEachEligibleParticipantByInAppAndEmail() {
        Participant confirmed = participant(1L, EnumParticipantParticipation.SIM);
        Participant pending = participant(2L, EnumParticipantParticipation.TALVEZ);
        stubEligible(EnumReminderType.H1, confirmed, pending);
        when(emailService.sendReminder(any(), eq(EnumReminderType.H1))).thenReturn(true);

        int notified = service.processar(EnumReminderType.H1, NOW);

        assertThat(notified).isEqualTo(2);
        verify(reminderRepository, org.mockito.Mockito.times(2)).saveAndFlush(any(MeetingReminder.class));
        verify(emailService).sendReminder(confirmed, EnumReminderType.H1);
        verify(emailService).sendReminder(pending, EnumReminderType.H1);

        ArgumentCaptor<Notification> notifications = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, org.mockito.Mockito.times(2)).save(notifications.capture());
        assertThat(notifications.getAllValues()).extracting(Notification::getTitle)
                .containsOnly("Reunião em 1 hora");
        assertThat(notifications.getAllValues().get(0).getMessage()).contains("Sua presença está confirmada");
        assertThat(notifications.getAllValues().get(1).getMessage()).contains("ainda não confirmou");
    }

    @Test
    void recordsReminderWithMeetingDateSnapshotForIdempotency() {
        Participant participant = participant(1L, EnumParticipantParticipation.SIM);
        stubEligible(EnumReminderType.H24, participant);
        when(emailService.sendReminder(any(), any())).thenReturn(true);

        service.processar(EnumReminderType.H24, NOW);

        ArgumentCaptor<MeetingReminder> reminder = ArgumentCaptor.forClass(MeetingReminder.class);
        verify(reminderRepository).saveAndFlush(reminder.capture());
        assertThat(reminder.getValue().getReminderType()).isEqualTo(EnumReminderType.H24);
        assertThat(reminder.getValue().getMeetingDate()).isEqualTo(participant.getMeeting().getEstimatedMeetingDate());
        assertThat(reminder.getValue().getParticipant()).isSameAs(participant);
    }

    @Test
    void skipsParticipantWhenReminderAlreadyRegistered() {
        Participant duplicated = participant(1L, EnumParticipantParticipation.SIM);
        Participant other = participant(2L, EnumParticipantParticipation.TALVEZ);
        stubEligible(EnumReminderType.H24, duplicated, other);
        when(reminderRepository.saveAndFlush(any(MeetingReminder.class)))
                .thenThrow(new DataIntegrityViolationException("uq_meeting_reminder"))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(emailService.sendReminder(any(), any())).thenReturn(true);

        int notified = service.processar(EnumReminderType.H24, NOW);

        assertThat(notified).isEqualTo(1);
        verify(emailService, never()).sendReminder(eq(duplicated), any());
        verify(emailService).sendReminder(eq(other), any());
        verify(notificationRepository, org.mockito.Mockito.times(1)).save(any(Notification.class));
    }

    @Test
    void emailFailureDoesNotStopOtherParticipantsNorLoseInAppNotification() {
        Participant first = participant(1L, EnumParticipantParticipation.SIM);
        Participant second = participant(2L, EnumParticipantParticipation.TALVEZ);
        stubEligible(EnumReminderType.H24, first, second);
        when(emailService.sendReminder(eq(first), any())).thenThrow(new IllegalStateException("sendgrid fora do ar"));
        when(emailService.sendReminder(eq(second), any())).thenReturn(false);

        int notified = service.processar(EnumReminderType.H24, NOW);

        assertThat(notified).isEqualTo(2);
        verify(notificationRepository, org.mockito.Mockito.times(2)).save(any(Notification.class));
        verify(emailService).sendReminder(eq(second), any());
    }

    @Test
    void recordsInAppNotificationButSkipsEmailWhenPreferenceIsDisabled() {
        Participant optedOut = participant(1L, EnumParticipantParticipation.SIM);
        Participant optedIn = participant(2L, EnumParticipantParticipation.TALVEZ);
        stubEligible(EnumReminderType.H24, optedOut, optedIn);
        when(preferenceService.filterEmailEnabled(eq(EnumNotificationType.MEETING_REMINDER), anyCollection()))
                .thenReturn(Set.of(2L));
        when(emailService.sendReminder(any(), any())).thenReturn(true);

        int notified = service.processar(EnumReminderType.H24, NOW);

        assertThat(notified).isEqualTo(2);
        verify(notificationRepository, org.mockito.Mockito.times(2)).save(any(Notification.class));
        verify(emailService, never()).sendReminder(eq(optedOut), any());
        verify(emailService).sendReminder(eq(optedIn), any());
    }

    private void stubEligible(EnumReminderType type, Participant... participants) {
        when(participantRepository.findEligibleForReminder(any(), any(), any(), eq(type), any(), any()))
                .thenReturn(List.of(participants));
    }

    private Participant participant(Long id, EnumParticipantParticipation participation) {
        User user = User.builder().name("Usuário " + id).email("user" + id + "@siger.com")
                .status(EnumUserStatus.ATIVO).build();
        user.setId(id);

        User organizer = User.builder().name("Organizador").build();
        organizer.setId(99L);

        Meeting meeting = Meeting.builder().title("Planejamento").location("Sala 1")
                .estimatedMeetingDate(NOW.plusHours(1)).status(EnumMeetingStatus.NAO_INICIADO).user(organizer).build();
        meeting.setId(10L);

        Participant participant = Participant.builder().user(user).meeting(meeting)
                .participation(participation).build();
        participant.setId(id);
        return participant;
    }
}
