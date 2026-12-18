package br.com.siger.siger_api.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Set;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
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
import br.com.siger.siger_api.repository.MeetingReminderRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;

@Service
public class MeetingReminderService {

    private static final Logger log = LoggerFactory.getLogger(MeetingReminderService.class);

    private static final List<EnumParticipantParticipation> ELIGIBLE_PARTICIPATIONS =
            List.of(EnumParticipantParticipation.SIM, EnumParticipantParticipation.TALVEZ);

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final ParticipantRepository participantRepository;
    private final MeetingReminderRepository reminderRepository;
    private final NotificationRepository notificationRepository;
    private final EmailService emailService;
    private final NotificationPreferenceService preferenceService;
    private final TransactionTemplate transactionTemplate;
    private final Duration grace;

    public MeetingReminderService(ParticipantRepository participantRepository,
                                  MeetingReminderRepository reminderRepository,
                                  NotificationRepository notificationRepository,
                                  EmailService emailService,
                                  NotificationPreferenceService preferenceService,
                                  TransactionTemplate transactionTemplate,
                                  @Value("${app.reminders.grace-minutes:10}") long graceMinutes) {
        this.participantRepository = participantRepository;
        this.reminderRepository = reminderRepository;
        this.notificationRepository = notificationRepository;
        this.emailService = emailService;
        this.preferenceService = preferenceService;
        this.transactionTemplate = transactionTemplate;
        this.grace = Duration.ofMinutes(graceMinutes);
    }

    /**
     * Janela de reuniões cujo lembrete do tipo informado está devido agora: o horário do lembrete
     * (meetingDate - antecedência) já passou, mas há no máximo {@code grace} de atraso.
     * Lembretes mais atrasados que isso são descartados (ex.: reunião criada 5h antes não gera o de 24h).
     *
     * @param lowerExclusive limite inferior (exclusivo) de meetingDate
     * @param upperInclusive limite superior (inclusivo) de meetingDate
     */
    public record Window(LocalDateTime lowerExclusive, LocalDateTime upperInclusive) {
    }

    public static Window windowFor(EnumReminderType type, LocalDateTime now, Duration grace) {
        LocalDateTime upper = now.plus(type.getLead());
        return new Window(upper.minus(grace), upper);
    }

    /**
     * Envia os lembretes devidos de um tipo. Cada participante é processado isoladamente:
     * uma falha é registrada em log e não interrompe os demais.
     *
     * @return quantidade de participantes notificados
     */
    public int processar(EnumReminderType type) {
        return processar(type, LocalDateTime.now());
    }

    int processar(EnumReminderType type, LocalDateTime now) {
        Window window = windowFor(type, now, grace);

        List<Participant> eligible = participantRepository.findEligibleForReminder(
                EnumMeetingStatus.NAO_INICIADO,
                EnumUserStatus.ATIVO,
                ELIGIBLE_PARTICIPATIONS,
                type,
                window.upperInclusive(),
                window.lowerExclusive());

        if (eligible.isEmpty()) {
            return 0;
        }

        // A notificação in-app é gravada para todos; a preferência controla apenas o e-mail.
        Set<Long> emailEnabled = preferenceService.filterEmailEnabled(EnumNotificationType.MEETING_REMINDER,
                eligible.stream().map(p -> p.getUser().getId()).toList());

        int notified = 0;
        for (Participant participant : eligible) {
            try {
                registrar(participant, type, now);
                notified++;
            } catch (Exception e) {
                log.error("Falha ao registrar lembrete {} do participante {} (reunião {}).",
                        type, participant.getId(), participant.getMeeting().getId(), e);
                continue;
            }
            if (emailEnabled.contains(participant.getUser().getId())) {
                enviarEmail(participant, type);
            } else {
                log.debug("E-mail de lembrete {} do participante {} não enviado: desativado nas preferências.",
                        type, participant.getId());
            }
        }

        if (notified > 0) {
            log.info("{} lembrete(s) de {} processado(s).", notified, type.getDescription());
        }
        return notified;
    }

    /**
     * Grava o controle de idempotência e a notificação in-app na mesma transação.
     * O e-mail é enviado depois do commit, para não manter transação aberta durante a chamada HTTP.
     */
    private void registrar(Participant participant, EnumReminderType type, LocalDateTime now) {
        Meeting meeting = participant.getMeeting();

        transactionTemplate.executeWithoutResult(status -> {
            reminderRepository.saveAndFlush(MeetingReminder.builder()
                    .participant(participant)
                    .reminderType(type)
                    .meetingDate(meeting.getEstimatedMeetingDate())
                    .sentAt(now)
                    .build());

            notificationRepository.save(Notification.builder()
                    .user(participant.getUser())
                    .meeting(meeting)
                    .type(EnumNotificationType.MEETING_REMINDER)
                    .title("Reunião em " + type.getDescription())
                    .message(buildMessage(participant, meeting))
                    .createdAt(now)
                    .build());
        });
    }

    private String buildMessage(Participant participant, Meeting meeting) {
        String base = "\"" + meeting.getTitle() + "\" - " + meeting.getEstimatedMeetingDate().format(DATE_TIME_FORMAT) + ".";
        return participant.getParticipation() == EnumParticipantParticipation.TALVEZ
                ? base + " Você ainda não confirmou sua presença."
                : base + " Sua presença está confirmada.";
    }

    private void enviarEmail(Participant participant, EnumReminderType type) {
        try {
            if (!emailService.sendReminder(participant, type)) {
                log.warn("E-mail de lembrete {} não enviado ao participante {}.", type, participant.getId());
            }
        } catch (Exception e) {
            log.error("Erro ao enviar e-mail de lembrete {} ao participante {}.", type, participant.getId(), e);
        }
    }
}
