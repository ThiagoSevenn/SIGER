package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.meeting.MeetingParticipationResponseDTO;
import br.com.siger.siger_api.dto.task.TaskDTO;
import br.com.siger.siger_api.enums.EnumTaskStatus;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.filter.TaskFilter;
import br.com.siger.siger_api.global.controller.GenericBaseController;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.MeetingService;
import br.com.siger.siger_api.service.TaskService;
import br.com.siger.siger_api.utils.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Tag(name = "Tarefas")
@RestController
@RequestMapping("/task")
public class TaskController extends GenericBaseController<TaskService ,Task, Long> {

    @Autowired
    private MeetingService meetingService;

    @GetMapping("/search")
    @Operation(description = "Pesquisa por filtro, recebe page, size e campos da entidade filtro por parametros")
    public Page<Task> search(TaskFilter filter, Pageable pageable) {
        return service.search(filter, pageable);
    }

    @GetMapping("/meeting/me")
    @Operation(description = "Pesquisar apenas as tasks que o usuário participa")
    public ResponseEntity<List<Task>> findAllByUser() {
        User user = SecurityUtils.currentUser();
        List<MeetingParticipationResponseDTO> response;

        if (user.getType() == EnumUserType.ADMIN) {
            response = meetingService.findAll()
                    .stream()
                    .map(meeting ->
                            MeetingParticipationResponseDTO.fromEntity(
                                    meeting,
                                    null
                            )
                    )
                    .toList();
        } else {
            response = meetingService.findAllByUserId(user.getId());
        }

        return ResponseEntity.ok(service.findAllByUser(response));
    }

    @PostMapping("/create")
    @Operation(description = "Inclusão de entidade")
    public ResponseEntity<Task> insert(@Valid @RequestBody TaskDTO entity) {
        Task newEntity = service.createEntity(entity);
        return ResponseEntity.status(HttpStatus.CREATED).body(newEntity);
    }

    @PutMapping("/update/{id:[0-9]+}")
    @Operation(description = "Alteração de entidade")
    public ResponseEntity<Task> update(@PathVariable Long id, @Valid @RequestBody TaskDTO entity) {
        Task savedEntity = service.updateEntity(id, entity);
        return ResponseEntity.ok(savedEntity);
    }

    @PutMapping("/status/{id:[0-9]+}")
    @Operation(description = "Alteração de status da entidade")
    public ResponseEntity<Task> update(@PathVariable Long id, @Valid @RequestBody EnumTaskStatus status) {
        Task savedEntity = service.updateStatus(id, status);
        return ResponseEntity.ok(savedEntity);
    }
}
