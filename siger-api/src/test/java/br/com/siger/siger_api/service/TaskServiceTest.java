
package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import br.com.siger.siger_api.enums.EnumTaskStatus;
import br.com.siger.siger_api.event.TaskAssignedEvent;
import br.com.siger.siger_api.model.Task;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.TaskRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

@ExtendWith(MockitoExtension.class)
class TaskServiceTest {

    private static final Long CURRENT_USER_ID = 99L;
    private static final Long TASK_ID = 20L;

    @Mock
    private TaskRepository repository;

    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private TaskService service;

    @BeforeEach
    void authenticate() {
        // O Mockito não injeta automaticamente no campo repository
        // herdado de GenericBaseService.
        service.repository = repository;

        User current = user(CURRENT_USER_ID);

        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(
                        current,
                        null,
                        List.of()
                )
        );
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void createWithAssigneePublishesEvent() {
        when(repository.save(any(Task.class))).thenAnswer(invocation -> {
            Task task = invocation.getArgument(0);
            task.setId(TASK_ID);
            return task;
        });

        service.create(task(user(1L)));

        ArgumentCaptor<TaskAssignedEvent> event =
                ArgumentCaptor.forClass(TaskAssignedEvent.class);

        verify(eventPublisher).publishEvent(event.capture());

        assertThat(event.getValue()).isEqualTo(
                new TaskAssignedEvent(
                        TASK_ID,
                        1L,
                        CURRENT_USER_ID
                )
        );
    }

    @Test
    void createWithoutAssigneeDoesNotPublish() {
        when(repository.save(any(Task.class)))
                .thenAnswer(invocation -> {
                    Task task = invocation.getArgument(0);
                    task.setId(TASK_ID);
                    return task;
                });

        service.create(task(null));

        verify(eventPublisher, never())
                .publishEvent(any(Object.class));
    }

    @Test
    void updateKeepingTheSameAssigneeDoesNotPublish() {
        Task stored = task(user(1L));
        stored.setId(TASK_ID);

        when(repository.findById(TASK_ID))
                .thenReturn(Optional.of(stored));

        when(repository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        Task changes = task(user(1L));
        changes.setTitle("Novo título");
        changes.setStatus(EnumTaskStatus.CONCLUIDO);

        service.update(TASK_ID, changes);

        verify(eventPublisher, never())
                .publishEvent(any(Object.class));
    }

    @Test
    void updateChangingTheAssigneeNotifiesTheNewOne() {
        Task stored = task(user(1L));
        stored.setId(TASK_ID);

        when(repository.findById(TASK_ID))
                .thenReturn(Optional.of(stored));

        when(repository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.update(TASK_ID, task(user(2L)));

        ArgumentCaptor<TaskAssignedEvent> event =
                ArgumentCaptor.forClass(TaskAssignedEvent.class);

        verify(eventPublisher).publishEvent(event.capture());

        assertThat(event.getValue()).isEqualTo(
                new TaskAssignedEvent(
                        TASK_ID,
                        2L,
                        CURRENT_USER_ID
                )
        );
    }

    @Test
    void updateAssigningATaskThatHadNoAssigneePublishes() {
        Task stored = task(null);
        stored.setId(TASK_ID);

        when(repository.findById(TASK_ID))
                .thenReturn(Optional.of(stored));

        when(repository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.update(TASK_ID, task(user(2L)));

        verify(eventPublisher).publishEvent(
                new TaskAssignedEvent(
                        TASK_ID,
                        2L,
                        CURRENT_USER_ID
                )
        );
    }

    @Test
    void updateRemovingTheAssigneeDoesNotPublish() {
        Task stored = task(user(1L));
        stored.setId(TASK_ID);

        when(repository.findById(TASK_ID))
                .thenReturn(Optional.of(stored));

        when(repository.save(any(Task.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.update(TASK_ID, task(null));

        verify(eventPublisher, never())
                .publishEvent(any(Object.class));
    }

    private Task task(User assignee) {
        LocalDateTime now =
                LocalDateTime.of(2026, 9, 20, 10, 0);

        return Task.builder()
                .title("Preparar pauta")
                .description("Levantar os itens")
                .status(EnumTaskStatus.NAO_INICIADO)
                .dueDate(now.plusDays(3))
                .createdAt(now)
                .updatedAt(now)
                .assignee(assignee)
                .build();
    }

    private User user(Long id) {
        User user = User.builder()
                .name("Usuário " + id)
                .build();

        user.setId(id);

        return user;
    }
}
