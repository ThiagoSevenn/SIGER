package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.meeting.MeetingParticipationResponseDTO;
import br.com.siger.siger_api.dto.meeting.MeetingResponseDTO;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.filter.MeetingFilter;
import br.com.siger.siger_api.global.controller.GenericBaseController;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.MeetingService;
import br.com.siger.siger_api.service.UserAvailabilityService;
import br.com.siger.siger_api.service.scheduling.AvailabilityIntersection;
import br.com.siger.siger_api.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.DayOfWeek;
import java.util.List;

@Tag(name = "Reunião")
@RestController
@RequestMapping("/meeting")
public class MeetingController extends GenericBaseController<MeetingService, Meeting, Long> {

    @Autowired
    UserAvailabilityService  userAvailabilityService;

    @GetMapping("/search")
    @Operation(description = "Pesquisa por filtro, recebe page, size e campos da entidade filtro por parametros")
    public Page<Meeting> search(MeetingFilter filter, Pageable pageable) {
        return service.search(filter, pageable);
    }

    @PatchMapping("/cancel/{id:[0-9]+}")
    @Operation(description = "Cancelamento de uma reunião")
    public ResponseEntity<MeetingResponseDTO> cancel(@PathVariable Long id) {
        Meeting meeting = service.cancel(id);
        return ResponseEntity.ok(MeetingResponseDTO.fromEntity(meeting));
    }

    @GetMapping("/filter/{month}")
    @Operation(description = "Reuniões filtradas por mês")
    public ResponseEntity<List<MeetingResponseDTO>> findByMonth(@PathVariable Integer month) {

        if(month < 1 || month > 12){
            return ResponseEntity.badRequest().build();
        }

        List<Meeting> meetings = service.findByMonth(month);

        List<MeetingResponseDTO> response = meetings.stream()
                .map(MeetingResponseDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/filter/current-date")
    @Operation(description = "Reuniões filtradas pela data atual")
    public ResponseEntity<List<MeetingResponseDTO>> findAllFromToday() {

        List<Meeting> meetings = service.findFromToday();

        List<MeetingResponseDTO> response = meetings.stream()
                .map(MeetingResponseDTO::fromEntity)
                .toList();

        return ResponseEntity.ok(response);
    }

    @GetMapping("/my")
    @Operation(description = "Todas as reuniões de um determinado usuário")
    public ResponseEntity<List<MeetingParticipationResponseDTO>> findAllByUser() {
        User user = SecurityUtils.currentUser();
        List<MeetingParticipationResponseDTO> response;

        if (user.getType() == EnumUserType.ADMIN) {
            response = service.findAll()
                    .stream()
                    .map(meeting ->
                            MeetingParticipationResponseDTO.fromEntity(
                                    meeting,
                                    null
                            )
                    )
                    .toList();
        } else {
            response = service.findAllByUserId(user.getId());
        }

        return ResponseEntity.ok(response);
    }

    @GetMapping("/common-availability")
    @Operation(description = "Realiza o conflito entre os horários e retira os possíveis melhores horários")
    public ResponseEntity<List<AvailabilityIntersection.TimeRange>> findCommonAvailability(@RequestParam List<Long> userIds, @RequestParam DayOfWeek dayOfWeek) {

        List<AvailabilityIntersection.TimeRange> availability =
                userAvailabilityService.findCommonAvailability(
                        userIds,
                        dayOfWeek
                );

        return ResponseEntity.ok(availability);
    }

    @PostMapping("/best-time")
    @Operation(description = "Gera o melhor intervalo de horário possível para a reunião")
    public ResponseEntity<AvailabilityIntersection.TimeRange> findBestAvailability(@RequestBody List<AvailabilityIntersection.TimeRange> availableTimes) {
        AvailabilityIntersection.TimeRange best = userAvailabilityService.findBestAvailability(availableTimes);

        if (best == null) {
            return ResponseEntity.noContent().build();
        }

        return ResponseEntity.ok(best);
    }

    @PostMapping("/start/{id:[0-9]+}")
    @Operation(description = "Iniciar a reunião, marca o horário em que a reunião foi iniciada.")
    public ResponseEntity<Meeting> startMeeting(@PathVariable Long id){
        Meeting meeting = service.iniciar(id);
        return ResponseEntity.ok(meeting);
    }

    @PostMapping("/finalize/{id:[0-9]+}")
    @Operation(description = "Finalizar a reunião, marca o horário em que a reunião foi finalizada.")
    public ResponseEntity<Meeting> finalize(@PathVariable Long id) {
        Meeting meeting = service.finalize(id);
        return ResponseEntity.ok(meeting);
    }
}
