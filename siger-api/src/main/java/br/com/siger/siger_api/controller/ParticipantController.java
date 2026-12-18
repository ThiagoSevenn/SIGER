package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.participant.ParticipantResponseDTO;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.filter.ParticipantFilter;
import br.com.siger.siger_api.global.controller.GenericBaseController;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.ParticipantService;
import br.com.siger.siger_api.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Participante")
@RestController
@RequestMapping("/participant")
public class ParticipantController extends GenericBaseController<ParticipantService, Participant, Long> {

    @GetMapping("/meeting/{meetingId:[0-9]+}")
    @Operation(description = "Listar participantes de uma reuniao")
    public ResponseEntity<List<ParticipantResponseDTO>> findByMeeting(@PathVariable Long meetingId) {
        List<ParticipantResponseDTO> participants = service.findByMeeting(meetingId)
                .stream()
                .map(ParticipantResponseDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(participants);
    }

    @GetMapping("/search")
    @Operation(description = "Pesquisa por filtro, recebe page, size e campos da entidade filtro por parametros")
    public Page<Participant> search(ParticipantFilter filter, Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping(value = "/confirmated/{id:[0-9]+}/{response}", produces = MediaType.TEXT_HTML_VALUE)
    @Operation(description = "Confirma ou Nega a presença do participante na reunião e devolve um html")
    public String responseConfirm(@PathVariable Long id, @PathVariable EnumParticipantParticipation response) {

        Participant participant = service.findById(id);

        if (participant.getParticipation() != EnumParticipantParticipation.TALVEZ) {
            return
                """
                    <!DOCTYPE html>
                    <html lang="pt-BR">
                    <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;">
                      <div style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;padding:40px 48px;text-align:center;max-width:400px;">
                        <div style="width:56px;height:56px;background:#fef9c3;border-radius:50%%;display:flex;align-items:center;justify-content:center;margin:0 auto 16px;font-size:28px;">⚠️</div>
                        <h2 style="margin:0 0 8px;font-size:20px;font-weight:600;color:#0f172a;">Resposta já registrada</h2>
                        <p style="margin:0;font-size:14px;color:#64748b;line-height:1.6;">Sua confirmação de presença já foi registrada anteriormente. Não é possível alterá-la.</p>
                      </div>
                    </body>
                    </html>
                """;
        }

        participant.setParticipation(response);

        service.update(id,participant);

        String icon   = response == EnumParticipantParticipation.SIM ? "✅" : "❌";
        String titulo = response == EnumParticipantParticipation.SIM ? "Presença confirmada!" : "Ausência registrada";
        String msg    = response == EnumParticipantParticipation.SIM
                ? "Ótimo! Sua presença foi confirmada. Até a reunião!"
                : "Tudo bem! Sua ausência foi registrada com sucesso.";
        String bg     = response == EnumParticipantParticipation.SIM ? "#dcfce7" : "#fee2e2";

        return
            """
                <!DOCTYPE html>
                <html lang="pt-BR">
                <body style="margin:0;padding:0;background:#f1f5f9;font-family:Arial,sans-serif;display:flex;align-items:center;justify-content:center;min-height:100vh;">
                  <div style="background:#fff;border-radius:12px;border:1px solid #e2e8f0;padding:40px 48px;text-align:center;max-width:400px;">
                    <div style="width:56px;height:56px;background:%s;border-radius:50%%;display:flex;align-items:center;justify-content:center;margin:0 auto 16px;font-size:28px;">%s</div>
                    <h2 style="margin:0 0 8px;font-size:20px;font-weight:600;color:#0f172a;">%s</h2>
                    <p style="margin:0;font-size:14px;color:#64748b;line-height:1.6;">%s</p>
                    <p style="margin:16px 0 0;font-size:12px;color:#94a3b8;">Você já pode fechar esta janela.</p>
                  </div>
                </body>
                </html>
            """.formatted(bg, icon, titulo, msg);
    }

    @GetMapping(value = "/confirmated/{meetingId:[0-9]+}")
    @Operation(description = "Confirma ou Nega a presença do participante na reunião")
    public ResponseEntity<Participant> confirm(@PathVariable Long meetingId) {
        User user = SecurityUtils.currentUser();
        Participant participant = service.findByUserIdAndMeetingId(user.getId(), meetingId);
        Long participantId = participant.getId();

        participant.setParticipation(
                (participant.getParticipation() == EnumParticipantParticipation.TALVEZ) ?
                        EnumParticipantParticipation.SIM :
                        ((participant.getParticipation() == EnumParticipantParticipation.NAO) ?
                                EnumParticipantParticipation.SIM :
                                EnumParticipantParticipation.NAO));

        return ResponseEntity.ok(service.update(participantId, participant));
    }


}
