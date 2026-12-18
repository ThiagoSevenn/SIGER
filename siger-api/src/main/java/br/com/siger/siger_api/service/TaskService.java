
package br.com.siger.siger_api.service;

import br.com.siger.siger_api.dto.meeting.MeetingParticipationResponseDTO;
import br.com.siger.siger_api.dto.task.TaskDTO;
import br.com.siger.siger_api.enums.EnumTaskStatus;
import br.com.siger.siger_api.event.TaskAssignedEvent;
import br.com.siger.siger_api.filter.TaskFilter;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.TaskRepository;
import br.com.siger.siger_api.repository.UserRepository;
import br.com.siger.siger_api.utils.SecurityUtils;
import br.com.siger.siger_api.global.service.GenericBaseService;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@Service
public class TaskService extends GenericBaseService<TaskRepository, Task, Long> {

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private UserRepository userRepository;

    /**
     * Criação utilizada pelo GenericBaseController.
     * Publica evento quando a tarefa possui responsável.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Task create(Task entity) {
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());

        Task saved = super.create(entity);

        publishIfAssigned(saved, null);

        return saved;
    }

    /**
     * Atualização utilizada pelo GenericBaseController.
     * Publica evento somente quando o responsável muda.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public Task update(Long id, Task entity) {
        Task current = findById(id);

        Long previousAssigneeId = current != null
                ? assigneeId(current)
                : null;

        if (current != null) {
            entity.setCreatedAt(current.getCreatedAt());
        }

        entity.setUpdatedAt(LocalDateTime.now());

        Task saved = super.update(id, entity);

        publishIfAssigned(saved, previousAssigneeId);

        return saved;
    }

    /**
     * Criação a partir do DTO específico de tarefas.
     */
    @Transactional(rollbackFor = Exception.class)
    public Task createEntity(TaskDTO dto) {
        Task entity = toEntity(dto);
        return create(entity);
    }

    /**
     * Atualização a partir do DTO específico de tarefas.
     */
    @Transactional(rollbackFor = Exception.class)
    public Task updateEntity(Long id, TaskDTO dto) {
        Task entity = toEntity(dto);
        return update(id, entity);
    }

    @Transactional
    public Task updateStatus(Long id, EnumTaskStatus status) {
        Task task = findById(id);

        task.setStatus(status);
        task.setUpdatedAt(LocalDateTime.now());

        return repository.save(task);
    }

    @Transactional(readOnly = true)
    public Page<Task> search(TaskFilter filter, Pageable pageable) {
        return repository.search(filter, pageable);
    }

    /**
     * Publica TaskAssignedEvent somente se:
     * - existe um responsável;
     * - o responsável é diferente do anterior.
     */
    private void publishIfAssigned(Task task, Long previousAssigneeId) {
        Long newAssigneeId = assigneeId(task);

        if (newAssigneeId == null
                || Objects.equals(newAssigneeId, previousAssigneeId)) {
            return;
        }

        User currentUser = SecurityUtils.currentUser();

        eventPublisher.publishEvent(
                new TaskAssignedEvent(
                        task.getId(),
                        newAssigneeId,
                        currentUser.getId()
                )
        );
    }

    private Long assigneeId(Task task) {
        return task.getAssignee() != null
                ? task.getAssignee().getId()
                : null;
    }

    private Task toEntity(TaskDTO dto) {
        Meeting meeting = meetingRepository.findById(dto.meetingId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Reunião não encontrada"));

        User assignee = dto.assigneeId() != null
                ? userRepository.findById(dto.assigneeId())
                .orElseThrow(() ->
                        new EntityNotFoundException("Usuário não encontrado"))
                : null;

        return Task.builder()
                .title(dto.title())
                .description(dto.description())
                .status(dto.status())
                .dueDate(dto.dueDate())
                .meeting(meeting)
                .assignee(assignee)
                .build();
    }

    public List<Task> findAllByUser(
            List<MeetingParticipationResponseDTO> list) {

        List<Task> response = new ArrayList<>();

        for (MeetingParticipationResponseDTO meeting : list) {
            response.addAll(
                    repository.findAllTaskByMeetingId(
                            meeting.toEntity().getId()
                    )
            );
        }

        return response;
    }
}
