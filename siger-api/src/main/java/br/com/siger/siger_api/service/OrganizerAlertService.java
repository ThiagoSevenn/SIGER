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
import br.com.siger.siger_api.model.MeetingOrganizerAlert;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.repository.MeetingOrganizerAlertRepository;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;

/**
 * Avisa o organizador, 1 hora antes da reunião, quando nenhum participante confirmou presença.
 * A linha do próprio organizador na lista de participantes não conta como confirmação.
 */
@Service
public class OrganizerAlertService {

    private static final Logger log = LoggerFactory.getLogger(OrganizerAlertService.class);

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private final MeetingRepository meetingRepository;
    private final MeetingOrganizerAlertRepository alertRepository;
    private final NotificationRepository notificationRepository;
    private final ParticipantRepository participantRepository;
    private final EmailService emailService;
    private final NotificationPreferenceService preferenceService;
    private final TransactionTemplate transactionTemplate;
    private final Duration grace;

    /** Convidados da reunião (sem o organizador) e como cada um respondeu. */
    record Summary(int invited, int pending, int declined) {
    }

    public OrganizerAlertService(MeetingRepository meetingRepository,
                                 MeetingOrganizerAlertRepository alertRepository,
                                 NotificationRepository notificationRepository,
                                 ParticipantRepository participantRepository,
                                 EmailService emailService,
                                 NotificationPreferenceService preferenceService,
                                 TransactionTemplate transactionTemplate,
                                 @Value("${app.reminders.grace-minutes:10}") long graceMinutes) {
        this.meetingRepository = meetingRepository;
        this.alertRepository = alertRepository;
        this.notificationRepository = notificationRepository;
        this.participantRepository = participantRepository;
        this.emailService = emailService;
        this.preferenceService = preferenceService;
        this.transactionTemplate = transactionTemplate;
        this.grace = Duration.ofMinutes(graceMinutes);
    }

    /**
     * Alerta os organizadores das reuniões que começam em 1 hora sem nenhuma confirmação.
     * Cada reunião é tratada isoladamente: uma falha é registrada em log e não interrompe as demais.
     *
     * @return quantidade de organizadores alertados
     */
    public int processar() {
        return processar(LocalDateTime.now());
    }

    int processar(LocalDateTime now) {
        MeetingReminderService.Window window = MeetingReminderService.windowFor(EnumReminderType.H1, now, grace);

        List<Meeting> meetings = meetingRepository.findWithoutConfirmationForAlert(
                EnumMeetingStatus.NAO_INICIADO,
                EnumUserStatus.ATIVO,
                EnumParticipantParticipation.SIM,
                window.upperInclusive(),
                window.lowerExclusive());

        if (meetings.isEmpty()) {
            return 0;
        }

        // A notificação in-app é gravada sempre; a preferência do organizador controla apenas o e-mail.
        Set<Long> emailEnabled = preferenceService.filterEmailEnabled(EnumNotificationType.ORGANIZER_NO_CONFIRMATION,
                meetings.stream().map(m -> m.getUser().getId()).toList());

        int alerted = 0;
        for (Meeting meeting : meetings) {
            Summary summary;
            try {
                summary = summarize(meeting);
                registrar(meeting, summary, now);
                alerted++;
            } catch (Exception e) {
                log.error("Falha ao registrar alerta de falta de confirmação da reunião {}.", meeting.getId(), e);
                continue;
            }
            if (emailEnabled.contains(meeting.getUser().getId())) {
                enviarEmail(meeting, summary);
            } else {
                log.debug("E-mail de alerta da reunião {} não enviado: desativado nas preferências do organizador.",
                        meeting.getId());
            }
        }

        if (alerted > 0) {
            log.info("{} organizador(es) alertado(s) por falta de confirmação de presença.", alerted);
        }
        return alerted;
    }

    private Summary summarize(Meeting meeting) {
        Long organizerId = meeting.getUser().getId();

        List<Participant> invited = participantRepository.findByMeetingId(meeting.getId()).stream()
                .filter(p -> !p.getUser().getId().equals(organizerId))
                .toList();

        int pending = (int) invited.stream()
                .filter(p -> p.getParticipation() == EnumParticipantParticipation.TALVEZ).count();
        int declined = (int) invited.stream()
                .filter(p -> p.getParticipation() == EnumParticipantParticipation.NAO).count();

        return new Summary(invited.size(), pending, declined);
    }

    /**
     * Grava o controle de idempotência e a notificação in-app na mesma transação.
     * O e-mail é enviado depois do commit, para não manter transação aberta durante a chamada HTTP.
     */
    private void registrar(Meeting meeting, Summary summary, LocalDateTime now) {
        transactionTemplate.executeWithoutResult(status -> {
            alertRepository.saveAndFlush(MeetingOrganizerAlert.builder()
                    .meeting(meeting)
                    .meetingDate(meeting.getEstimatedMeetingDate())
                    .sentAt(now)
                    .build());

            notificationRepository.save(Notification.builder()
                    .user(meeting.getUser())
                    .meeting(meeting)
                    .type(EnumNotificationType.ORGANIZER_NO_CONFIRMATION)
                    .title("Nenhuma presença confirmada")
                    .message(buildMessage(meeting, summary))
                    .createdAt(now)
                    .build());
        });
    }

    private String buildMessage(Meeting meeting, Summary summary) {
        String base = "\"" + meeting.getTitle() + "\" - " + meeting.getEstimatedMeetingDate().format(DATE_TIME_FORMAT) + ". Começa em 1 hora e ";
        return summary.invited() == 0
                ? base + "nenhum participante foi convidado."
                : base + "nenhum participante confirmou presença (" + summary.pending() + " sem resposta, "
                        + summary.declined() + " recusaram).";
    }

    private void enviarEmail(Meeting meeting, Summary summary) {
        try {
            if (!emailService.sendOrganizerNoConfirmationAlert(meeting, summary.invited(), summary.pending(), summary.declined())) {
                log.warn("E-mail de alerta não enviado ao organizador da reunião {}.", meeting.getId());
            }
        } catch (Exception e) {
            log.error("Erro ao enviar e-mail de alerta ao organizador da reunião {}.", meeting.getId(), e);
        }
    }
}
