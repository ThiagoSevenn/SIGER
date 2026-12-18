package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.transaction.PlatformTransactionManager;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumTaskStatus;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.event.MeetingCancelledEvent;
import br.com.siger.siger_api.event.TaskAssignedEvent;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;
import br.com.siger.siger_api.repository.TaskRepository;
import br.com.siger.siger_api.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class NotificationEventListenerTest {

    private static final LocalDateTime MEETING_DATE = LocalDateTime.of(2026, 9, 20, 14, 30);

    @Mock
    private MeetingRepository meetingRepository;
    @Mock
    private ParticipantRepository participantRepository;
    @Mock
    private TaskRepository taskRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private NotificationPreferenceService preferenceService;
    @Mock
    private EmailService emailService;

    private NotificationEventListener listener;

    private final User organizer = user(99L, EnumUserStatus.ATIVO);
    private final Meeting meeting = meeting(10L, organizer);

    @BeforeEach
    void setUp() {
        listener = new NotificationEventListener(meetingRepository, participantRepository, taskRepository,
                userRepository, notificationRepository, preferenceService, emailService,
                mock(PlatformTransactionManager.class));
        // Default: ninguém desativou o e-mail.
        lenient().when(preferenceService.filterEmailEnabled(any(), anyCollection()))
                .thenAnswer(invocation -> new HashSet<>(invocation.<Collection<Long>>getArgument(1)));
        lenient().when(preferenceService.isEmailEnabled(any(), any())).thenReturn(true);
    }

    // ---------- Cancelamento ----------

    @Test
    void cancellationNotifiesOnlyEligibleParticipants() {
        User canceller = user(50L, EnumUserStatus.ATIVO);
        User confirmed = user(1L, EnumUserStatus.ATIVO);
        User pending = user(2L, EnumUserStatus.ATIVO);
        User inactive = user(3L, EnumUserStatus.INATIVO);
        User declined = user(4L, EnumUserStatus.ATIVO);
        stubMeetingParticipants(
                participant(organizer, EnumParticipantParticipation.SIM),
                participant(canceller, EnumParticipantParticipation.SIM),
                participant(confirmed, EnumParticipantParticipation.SIM),
                participant(pending, EnumParticipantParticipation.TALVEZ),
                participant(inactive, EnumParticipantParticipation.SIM),
                participant(declined, EnumParticipantParticipation.NAO));
        when(emailService.sendMeetingCancelled(any(), any())).thenReturn(true);

        listener.onMeetingCancelled(new MeetingCancelledEvent(10L, 50L));

        ArgumentCaptor<Notification> notifications = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository, times(2)).save(notifications.capture());
        assertThat(notifications.getAllValues()).extracting(n -> n.getUser().getId()).containsExactly(1L, 2L);
        Notification first = notifications.getAllValues().get(0);
        assertThat(first.getType()).isEqualTo(EnumNotificationType.MEETING_CANCELLED);
        assertThat(first.getTitle()).isEqualTo("Reunião cancelada");
        assertThat(first.getMeeting()).isSameAs(meeting);
        assertThat(first.getMessage()).isEqualTo("\"Planejamento\" - 20/09/2026 às 14:30 foi cancelada.");

        verify(emailService).sendMeetingCancelled(confirmed, meeting);
        verify(emailService).sendMeetingCancelled(pending, meeting);
        verify(emailService, times(2)).sendMeetingCancelled(any(), any());
    }

    @Test
    void cancellationSkipsDeclinedParticipantExplicitly() {
        User declined = user(4L, EnumUserStatus.ATIVO);
        stubMeetingParticipants(participant(declined, EnumParticipantParticipation.NAO));

        listener.onMeetingCancelled(new MeetingCancelledEvent(10L, 99L));

        verifyNoInteractions(notificationRepository, emailService);
    }

    @Test
    void cancellationRecordsInAppButSkipsEmailWhenPreferenceIsDisabled() {
        User optedOut = user(1L, EnumUserStatus.ATIVO);
        User optedIn = user(2L, EnumUserStatus.ATIVO);
        stubMeetingParticipants(
                participant(optedOut, EnumParticipantParticipation.SIM),
                participant(optedIn, EnumParticipantParticipation.SIM));
        when(preferenceService.filterEmailEnabled(eq(EnumNotificationType.MEETING_CANCELLED), anyCollection()))
                .thenReturn(Set.of(2L));
        when(emailService.sendMeetingCancelled(any(), any())).thenReturn(true);

        listener.onMeetingCancelled(new MeetingCancelledEvent(10L, 99L));

        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(emailService, never()).sendMeetingCancelled(same(optedOut), any());
        verify(emailService).sendMeetingCancelled(same(optedIn), any());
    }

    @Test
    void cancellationEmailFailureDoesNotStopOtherRecipients() {
        User first = user(1L, EnumUserStatus.ATIVO);
        User second = user(2L, EnumUserStatus.ATIVO);
        stubMeetingParticipants(
                participant(first, EnumParticipantParticipation.SIM),
                participant(second, EnumParticipantParticipation.SIM));
        when(emailService.sendMeetingCancelled(same(first), any())).thenThrow(new IllegalStateException("sendgrid fora do ar"));
        when(emailService.sendMeetingCancelled(same(second), any())).thenReturn(false);

        assertThatCode(() -> listener.onMeetingCancelled(new MeetingCancelledEvent(10L, 99L))).doesNotThrowAnyException();

        verify(notificationRepository, times(2)).save(any(Notification.class));
        verify(emailService).sendMeetingCancelled(same(second), any());
    }

    @Test
    void cancellationNotificationFailureForOneRecipientDoesNotStopTheOthers() {
        User first = user(1L, EnumUserStatus.ATIVO);
        User second = user(2L, EnumUserStatus.ATIVO);
        stubMeetingParticipants(
                participant(first, EnumParticipantParticipation.SIM),
                participant(second, EnumParticipantParticipation.SIM));
        lenient().when(notificationRepository.save(argThat(n -> n != null && n.getUser() == first)))
                .thenThrow(new IllegalStateException("banco indisponível"));
        when(emailService.sendMeetingCancelled(any(), any())).thenReturn(true);

        assertThatCode(() -> listener.onMeetingCancelled(new MeetingCancelledEvent(10L, 99L))).doesNotThrowAnyException();

        verify(emailService, never()).sendMeetingCancelled(same(first), any());
        verify(emailService).sendMeetingCancelled(same(second), any());
    }

    // ---------- Atribuição de tarefa ----------

    @Test
    void taskAssignmentNotifiesTheAssigneeByInAppAndEmail() {
        User assignee = user(1L, EnumUserStatus.ATIVO);
        Task task = task(20L, meeting, LocalDateTime.of(2026, 10, 1, 18, 0));
        when(taskRepository.findById(20L)).thenReturn(Optional.of(task));
        when(userRepository.findById(1L)).thenReturn(Optional.of(assignee));
        when(emailService.sendTaskAssigned(any(), any())).thenReturn(true);

        listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 99L));

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(notification.capture());
        assertThat(notification.getValue().getUser()).isSameAs(assignee);
        assertThat(notification.getValue().getMeeting()).isSameAs(meeting);
        assertThat(notification.getValue().getType()).isEqualTo(EnumNotificationType.TASK_ASSIGNED);
        assertThat(notification.getValue().getTitle()).isEqualTo("Nova tarefa atribuída");
        assertThat(notification.getValue().getMessage()).isEqualTo("\"Preparar pauta\" - prazo 01/10/2026 às 18:00.");
        verify(emailService).sendTaskAssigned(assignee, task);
    }

    @Test
    void taskWithoutMeetingOrDueDateStillNotifies() {
        User assignee = user(1L, EnumUserStatus.ATIVO);
        Task task = task(20L, null, null);
        when(taskRepository.findById(20L)).thenReturn(Optional.of(task));
        when(userRepository.findById(1L)).thenReturn(Optional.of(assignee));
        when(emailService.sendTaskAssigned(any(), any())).thenReturn(true);

        listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 99L));

        ArgumentCaptor<Notification> notification = ArgumentCaptor.forClass(Notification.class);
        verify(notificationRepository).save(notification.capture());
        assertThat(notification.getValue().getMeeting()).isNull();
        assertThat(notification.getValue().getMessage()).isEqualTo("\"Preparar pauta\".");
    }

    @Test
    void selfAssignmentDoesNotNotify() {
        listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 1L));

        verifyNoInteractions(taskRepository, userRepository, notificationRepository, emailService);
    }

    @Test
    void inactiveOrMissingAssigneeIsNotNotified() {
        when(taskRepository.findById(20L)).thenReturn(Optional.of(task(20L, meeting, null)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(user(1L, EnumUserStatus.INATIVO)));
        when(userRepository.findById(2L)).thenReturn(Optional.empty());

        listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 99L));
        listener.onTaskAssigned(new TaskAssignedEvent(20L, 2L, 99L));

        verifyNoInteractions(notificationRepository, emailService);
    }

    @Test
    void taskAssignmentRecordsInAppButSkipsEmailWhenPreferenceIsDisabled() {
        User assignee = user(1L, EnumUserStatus.ATIVO);
        when(taskRepository.findById(20L)).thenReturn(Optional.of(task(20L, meeting, null)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(assignee));
        when(preferenceService.isEmailEnabled(1L, EnumNotificationType.TASK_ASSIGNED)).thenReturn(false);

        listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 99L));

        verify(notificationRepository).save(any(Notification.class));
        verify(emailService, never()).sendTaskAssigned(any(), any());
    }

    @Test
    void taskAssignmentEmailFailureDoesNotPropagate() {
        User assignee = user(1L, EnumUserStatus.ATIVO);
        when(taskRepository.findById(20L)).thenReturn(Optional.of(task(20L, meeting, null)));
        when(userRepository.findById(1L)).thenReturn(Optional.of(assignee));
        when(emailService.sendTaskAssigned(any(), any())).thenThrow(new IllegalStateException("sendgrid fora do ar"));

        assertThatCode(() -> listener.onTaskAssigned(new TaskAssignedEvent(20L, 1L, 99L))).doesNotThrowAnyException();

        verify(notificationRepository).save(any(Notification.class));
    }

    private void stubMeetingParticipants(Participant... participants) {
        when(meetingRepository.findById(10L)).thenReturn(Optional.of(meeting));
        when(participantRepository.findByMeetingId(10L)).thenReturn(List.of(participants));
    }

    private Meeting meeting(Long id, User organizer) {
        Meeting meeting = Meeting.builder().title("Planejamento").location("Sala 1")
                .estimatedMeetingDate(MEETING_DATE).status(EnumMeetingStatus.CANCELADO).user(organizer).build();
        meeting.setId(id);
        return meeting;
    }

    private Task task(Long id, Meeting meeting, LocalDateTime dueDate) {
        Task task = Task.builder().title("Preparar pauta").description("Levantar os itens")
                .status(EnumTaskStatus.NAO_INICIADO).dueDate(dueDate).meeting(meeting).build();
        task.setId(id);
        return task;
    }

    private User user(Long id, EnumUserStatus status) {
        User user = User.builder().name("Usuário " + id).email("user" + id + "@siger.com").status(status).build();
        user.setId(id);
        return user;
    }

    private Participant participant(User user, EnumParticipantParticipation participation) {
        return Participant.builder().user(user).meeting(meeting).participation(participation).build();
    }
}
