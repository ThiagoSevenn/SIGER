package br.com.siger.siger_api.service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import org.springframework.transaction.support.TransactionTemplate;

import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.event.MeetingCancelledEvent;
import br.com.siger.siger_api.event.TaskAssignedEvent;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;
import br.com.siger.siger_api.repository.TaskRepository;
import br.com.siger.siger_api.repository.UserRepository;

/**
 * Gera as notificações de cancelamento de reunião e de atribuição de tarefa.
 *
 * <p>Roda depois do commit da operação principal ({@code AFTER_COMMIT}) e fora da thread do request ({@code @Async}):
 * a notificação só existe se a operação commitou, e o envio de e-mail não atrasa nem derruba o request original.
 * A notificação in-app é gravada em transação própria e o e-mail é enviado depois, fora dela. Cada destinatário
 * é tratado isoladamente: uma falha é registrada em log e não interrompe os demais.
 */
@Component
public class NotificationEventListener {

    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final MeetingRepository meetingRepository;
    private final ParticipantRepository participantRepository;
    private final TaskRepository taskRepository;
    private final UserRepository userRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationPreferenceService preferenceService;
    private final EmailService emailService;
    private final TransactionTemplate transactionTemplate;

    public NotificationEventListener(MeetingRepository meetingRepository,
                                     ParticipantRepository participantRepository,
                                     TaskRepository taskRepository,
                                     UserRepository userRepository,
                                     NotificationRepository notificationRepository,
                                     NotificationPreferenceService preferenceService,
                                     EmailService emailService,
                                     PlatformTransactionManager transactionManager) {
        this.meetingRepository = meetingRepository;
        this.participantRepository = participantRepository;
        this.taskRepository = taskRepository;
        this.userRepository = userRepository;
        this.notificationRepository = notificationRepository;
        this.preferenceService = preferenceService;
        this.emailService = emailService;
        // REQUIRES_NEW: em AFTER_COMMIT a transação original já terminou; é preciso abrir uma nova para gravar.
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    /**
     * Notifica os participantes de uma reunião cancelada, exceto quem cancelou, o organizador,
     * usuários inativos e quem já tinha recusado o convite (NAO).
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onMeetingCancelled(MeetingCancelledEvent event) {
        Meeting meeting = meetingRepository.findById(event.meetingId()).orElse(null);
        if (meeting == null) {
            log.warn("Reunião {} não encontrada ao notificar cancelamento.", event.meetingId());
            return;
        }

        Long organizerId = meeting.getUser() != null ? meeting.getUser().getId() : null;

        List<User> recipients = participantRepository.findByMeetingId(meeting.getId()).stream()
                .filter(p -> p.getUser() != null)
                .filter(p -> p.getParticipation() != EnumParticipantParticipation.NAO)
                .map(p -> p.getUser())
                .filter(u -> u.getStatus() == EnumUserStatus.ATIVO)
                .filter(u -> !u.getId().equals(event.cancelledByUserId()))
                .filter(u -> !u.getId().equals(organizerId))
                .toList();

        if (recipients.isEmpty()) {
            return;
        }

        Set<Long> emailEnabled = preferenceService.filterEmailEnabled(EnumNotificationType.MEETING_CANCELLED,
                recipients.stream().map(User::getId).toList());

        String message = "\"" + meeting.getTitle() + "\" - " + meeting.getEstimatedMeetingDate().format(DATE_TIME_FORMAT)
                + " foi cancelada.";

        int notified = 0;
        for (User user : recipients) {
            try {
                registrar(user, meeting, EnumNotificationType.MEETING_CANCELLED, "Reunião cancelada", message);
                notified++;
            } catch (Exception e) {
                log.error("Falha ao registrar notificação de cancelamento da reunião {} para o usuário {}.",
                        meeting.getId(), user.getId(), e);
                continue;
            }

            if (!emailEnabled.contains(user.getId())) {
                log.debug("E-mail de cancelamento da reunião {} não enviado ao usuário {}: desativado nas preferências.",
                        meeting.getId(), user.getId());
                continue;
            }
            try {
                if (!emailService.sendMeetingCancelled(user, meeting)) {
                    log.warn("E-mail de cancelamento da reunião {} não enviado ao usuário {}.", meeting.getId(), user.getId());
                }
            } catch (Exception e) {
                log.error("Erro ao enviar e-mail de cancelamento da reunião {} ao usuário {}.", meeting.getId(), user.getId(), e);
            }
        }

        log.info("{} participante(s) notificado(s) do cancelamento da reunião {}.", notified, meeting.getId());
    }

    /**
     * Notifica o novo responsável por uma tarefa. Não notifica auto-atribuição nem usuário inexistente ou inativo.
     */
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onTaskAssigned(TaskAssignedEvent event) {
        try {
            if (Objects.equals(event.assigneeId(), event.assignedByUserId())) {
                return;
            }

            Task task = taskRepository.findById(event.taskId()).orElse(null);
            if (task == null) {
                log.warn("Tarefa {} não encontrada ao notificar atribuição.", event.taskId());
                return;
            }

            // Recarrega o responsável do banco: não confia em nome/e-mail vindos do body do request.
            User assignee = userRepository.findById(event.assigneeId()).orElse(null);
            if (assignee == null || assignee.getStatus() != EnumUserStatus.ATIVO) {
                return;
            }

            String message = "\"" + task.getTitle() + "\""
                    + (task.getDueDate() != null ? " - prazo " + task.getDueDate().format(DATE_TIME_FORMAT) : "")
                    + ".";

            registrar(assignee, task.getMeeting(), EnumNotificationType.TASK_ASSIGNED, "Nova tarefa atribuída", message);

            if (!preferenceService.isEmailEnabled(assignee.getId(), EnumNotificationType.TASK_ASSIGNED)) {
                log.debug("E-mail de atribuição da tarefa {} não enviado ao usuário {}: desativado nas preferências.",
                        task.getId(), assignee.getId());
                return;
            }
            if (!emailService.sendTaskAssigned(assignee, task)) {
                log.warn("E-mail de atribuição da tarefa {} não enviado ao usuário {}.", task.getId(), assignee.getId());
            }
        } catch (Exception e) {
            log.error("Erro ao notificar atribuição da tarefa {} ao usuário {}.", event.taskId(), event.assigneeId(), e);
        }
    }

    private void registrar(User user, Meeting meeting, EnumNotificationType type, String title, String message) {
        transactionTemplate.executeWithoutResult(status -> notificationRepository.save(Notification.builder()
                .user(user)
                .meeting(meeting)
                .type(type)
                .title(title)
                .message(message)
                .createdAt(LocalDateTime.now())
                .build()));
    }
}
