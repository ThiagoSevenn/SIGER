package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.meeting.minutes.SummaryAiDTO;
import br.com.siger.siger_api.global.controller.GenericBaseController;
import br.com.siger.siger_api.model.MeetingMinutes;
import br.com.siger.siger_api.service.MeetingMinutesService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Ata da Reunião")
@RestController
@RequestMapping("/meeting/minutes")
public class MeetingMinutesController extends GenericBaseController<MeetingMinutesService, MeetingMinutes, Long> {

    @PutMapping("/{currentId:[0-9]+}/change-current/{newCurrentId:[0-9]+}")
    @Operation(description = "Alteração na Ata atual")
    public void updateCurrent(@PathVariable Long currentId, @PathVariable Long newCurrentId) {
        service.updateCurrent(currentId,newCurrentId);
    }

    @GetMapping("/findCurrent/{meetingId:[0-9]+}")
    @Operation(description = "Buscar a Ata atual")
    public ResponseEntity<?> findCurrentEntity(@PathVariable Long meetingId) {
        return ResponseEntity.ok(service.findCurrentEntity(meetingId));
    }

    @PostMapping("/summary/ai")
    @Operation(description = "Resumo de Ata por IA")
    public ResponseEntity<?> summaryAi(@RequestBody SummaryAiDTO request) {
        String summary = service.createSummaryAi(
                request.objectives(),
                request.notes(),
                request.decision()
        );
        return ResponseEntity.ok(service.parseMinutes(summary));
    }
}
