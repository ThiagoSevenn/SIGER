package br.com.siger.siger_api.scheduler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.com.siger.siger_api.enums.EnumReminderType;
import br.com.siger.siger_api.service.MeetingReminderService;
import br.com.siger.siger_api.service.OrganizerAlertService;

@Component
public class MeetingReminderScheduler {

    private static final Logger log = LoggerFactory.getLogger(MeetingReminderScheduler.class);

    @Autowired
    private MeetingReminderService reminderService;

    @Autowired
    private OrganizerAlertService organizerAlertService;

    // Sem @Transactional: cada participante/reunião é gravado em transação própria (envio de e-mail é lento
    // e uma falha não pode desfazer o lote inteiro).
    @Scheduled(fixedRate = 60000) // roda a cada 1 minuto
    public void enviarLembretes() {
        for (EnumReminderType type : EnumReminderType.values()) {
            try {
                reminderService.processar(type);
            } catch (Exception e) {
                log.error("Erro ao processar lembretes de {}.", type.getDescription(), e);
            }
        }

        try {
            organizerAlertService.processar();
        } catch (Exception e) {
            log.error("Erro ao processar alertas de falta de confirmação ao organizador.", e);
        }
    }
}
