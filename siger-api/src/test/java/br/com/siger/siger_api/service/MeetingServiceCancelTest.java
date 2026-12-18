package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.event.MeetingCancelledEvent;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;

@ExtendWith(MockitoExtension.class)
class MeetingServiceCancelTest {

    @Mock
    private MeetingRepository repository;
    @Mock
    private ParticipantRepository participantRepository;
    @Mock
    private ApplicationEventPublisher eventPublisher;

    @InjectMocks
    private MeetingService service;

    @BeforeEach
    void authenticate() {
        // Mockito não injeta no campo genérico "repository" herdado de GenericBaseService.
        service.repository = repository;
        User current = User.builder().name("Organizador").build();
        current.setId(99L);
        SecurityContextHolder.getContext()
                .setAuthentication(new UsernamePasswordAuthenticationToken(current, null, List.of()));
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void cancelPublishesEventWithTheUserWhoCancelled() {
        Meeting meeting = meeting(EnumMeetingStatus.NAO_INICIADO);
        when(repository.findById(10L)).thenReturn(Optional.of(meeting));
        when(repository.save(any(Meeting.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Meeting result = service.cancel(10L);

        assertThat(result.getStatus()).isEqualTo(EnumMeetingStatus.CANCELADO);
        verify(eventPublisher).publishEvent(new MeetingCancelledEvent(10L, 99L));
    }

    @Test
    void doesNotPublishWhenTheMeetingCannotBeCancelled() {
        when(repository.findById(10L)).thenReturn(Optional.of(meeting(EnumMeetingStatus.CONCLUIDO)));

        assertThatThrownBy(() -> service.cancel(10L)).isInstanceOf(IllegalStateException.class);

        verify(eventPublisher, never()).publishEvent(any(Object.class));
    }

    private Meeting meeting(EnumMeetingStatus status) {
        Meeting meeting = Meeting.builder().title("Planejamento")
                .estimatedMeetingDate(LocalDateTime.of(2026, 9, 20, 14, 30)).status(status).build();
        meeting.setId(10L);
        return meeting;
    }
}
