package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.NotificationRepository;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationRepository repository;

    @InjectMocks
    private NotificationService service;

    @Test
    void marksOwnNotificationAsRead() {
        User owner = user(1L);
        Notification notification = Notification.builder().user(owner).build();
        notification.setId(5L);
        when(repository.findById(5L)).thenReturn(Optional.of(notification));
        when(repository.save(any(Notification.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Notification result = service.markAsRead(5L, owner);

        assertThat(result.getReadAt()).isNotNull();
        verify(repository).save(notification);
    }

    @Test
    void keepsOriginalReadDateWhenAlreadyRead() {
        User owner = user(1L);
        LocalDateTime readAt = LocalDateTime.of(2026, 9, 1, 8, 0);
        Notification notification = Notification.builder().user(owner).readAt(readAt).build();
        when(repository.findById(5L)).thenReturn(Optional.of(notification));

        Notification result = service.markAsRead(5L, owner);

        assertThat(result.getReadAt()).isEqualTo(readAt);
        verify(repository, never()).save(any(Notification.class));
    }

    @Test
    void doesNotAllowMarkingAnotherUsersNotification() {
        Notification notification = Notification.builder().user(user(1L)).build();
        when(repository.findById(5L)).thenReturn(Optional.of(notification));

        assertThatThrownBy(() -> service.markAsRead(5L, user(2L)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN));
        verify(repository, never()).save(any(Notification.class));
    }

    @Test
    void failsWithNotFoundWhenNotificationDoesNotExist() {
        when(repository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.markAsRead(5L, user(1L)))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND));
    }

    private User user(Long id) {
        User user = User.builder().name("Usuário " + id).build();
        user.setId(id);
        return user;
    }
}
