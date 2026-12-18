package br.com.siger.siger_api.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.dto.notification.NotificationPreferenceItemDTO;
import br.com.siger.siger_api.dto.notification.NotificationPreferenceResponseDTO;
import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.model.NotificationPreference;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.NotificationPreferenceRepository;

@ExtendWith(MockitoExtension.class)
class NotificationPreferenceServiceTest {

    @Mock
    private NotificationPreferenceRepository repository;

    @InjectMocks
    private NotificationPreferenceService service;

    @Test
    void participantGetsFourTypesAllEnabledByDefault() {
        User participant = user(1L, EnumUserType.PARTICIPANTE);
        when(repository.findByUserId(1L)).thenReturn(List.of());

        List<NotificationPreference> result = service.findForUser(participant);

        assertThat(result).extracting(NotificationPreference::getType).containsExactly(
                EnumNotificationType.MEETING_REMINDER,
                EnumNotificationType.MEETING_INVITE,
                EnumNotificationType.MEETING_CANCELLED,
                EnumNotificationType.TASK_ASSIGNED);
        assertThat(result).extracting(NotificationPreference::getEmailEnabled).containsOnly(true);
    }

    @Test
    void organizerAndAdminAlsoGetTheNoConfirmationAlert() {
        when(repository.findByUserId(any())).thenReturn(List.of());

        for (EnumUserType type : List.of(EnumUserType.ORGANIZADOR, EnumUserType.ADMIN)) {
            List<NotificationPreference> result = service.findForUser(user(2L, type));

            assertThat(result).hasSize(5);
            assertThat(result.get(4).getType()).isEqualTo(EnumNotificationType.ORGANIZER_NO_CONFIRMATION);
            assertThat(result).extracting(NotificationPreference::getEmailEnabled).containsOnly(true);
        }
    }

    @Test
    void mergesStoredPreferencesWithDefaults() {
        User user = user(1L, EnumUserType.ORGANIZADOR);
        when(repository.findByUserId(1L)).thenReturn(List.of(
                stored(user, EnumNotificationType.MEETING_REMINDER, false)));

        List<NotificationPreference> result = service.findForUser(user);

        assertThat(result).filteredOn(p -> p.getType() == EnumNotificationType.MEETING_REMINDER)
                .extracting(NotificationPreference::getEmailEnabled).containsExactly(false);
        assertThat(result).filteredOn(p -> p.getType() != EnumNotificationType.MEETING_REMINDER)
                .extracting(NotificationPreference::getEmailEnabled).containsOnly(true);
    }

    @Test
    void inviteIsNeverEditableAndAlwaysEnabled() {
        User user = user(1L, EnumUserType.PARTICIPANTE);
        when(repository.findByUserId(1L)).thenReturn(List.of());

        NotificationPreferenceResponseDTO invite = service.findForUser(user).stream()
                .map(NotificationPreferenceResponseDTO::fromEntity)
                .filter(p -> p.type() == EnumNotificationType.MEETING_INVITE)
                .findFirst().orElseThrow();

        assertThat(invite.editable()).isFalse();
        assertThat(invite.emailEnabled()).isTrue();
        assertThat(service.isEmailEnabled(1L, EnumNotificationType.MEETING_INVITE)).isTrue();
        verify(repository, never()).findByUserIdAndType(any(), eq(EnumNotificationType.MEETING_INVITE));
    }

    @Test
    void isEmailEnabledDefaultsToTrueAndHonorsStoredValue() {
        User user = user(1L, EnumUserType.PARTICIPANTE);
        when(repository.findByUserIdAndType(1L, EnumNotificationType.TASK_ASSIGNED)).thenReturn(Optional.empty());
        when(repository.findByUserIdAndType(1L, EnumNotificationType.MEETING_REMINDER))
                .thenReturn(Optional.of(stored(user, EnumNotificationType.MEETING_REMINDER, false)));

        assertThat(service.isEmailEnabled(1L, EnumNotificationType.TASK_ASSIGNED)).isTrue();
        assertThat(service.isEmailEnabled(1L, EnumNotificationType.MEETING_REMINDER)).isFalse();
    }

    @Test
    void updateCreatesNewRowsAndUpdatesExistingOnes() {
        User user = user(1L, EnumUserType.ORGANIZADOR);
        NotificationPreference existing = stored(user, EnumNotificationType.MEETING_REMINDER, true);
        when(repository.findByUserId(1L)).thenReturn(List.of(existing));

        List<NotificationPreference> result = service.updateForUser(user, List.of(
                new NotificationPreferenceItemDTO(EnumNotificationType.MEETING_REMINDER, false),
                new NotificationPreferenceItemDTO(EnumNotificationType.TASK_ASSIGNED, false)));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<NotificationPreference>> saved = ArgumentCaptor.forClass(List.class);
        verify(repository).saveAll(saved.capture());
        assertThat(saved.getValue()).hasSize(2);
        assertThat(saved.getValue().get(0)).isSameAs(existing);
        assertThat(existing.getEmailEnabled()).isFalse();
        NotificationPreference created = saved.getValue().get(1);
        assertThat(created.getId()).isNull();
        assertThat(created.getUser()).isSameAs(user);
        assertThat(created.getType()).isEqualTo(EnumNotificationType.TASK_ASSIGNED);
        assertThat(created.getEmailEnabled()).isFalse();
        assertThat(created.getUpdatedAt()).isNotNull();

        // Resposta: lista completa pós-atualização.
        assertThat(result).hasSize(5);
        assertThat(result).filteredOn(p -> !p.getEmailEnabled()).extracting(NotificationPreference::getType)
                .containsExactlyInAnyOrder(EnumNotificationType.MEETING_REMINDER, EnumNotificationType.TASK_ASSIGNED);
    }

    @Test
    void rejectsRepeatedType() {
        assertBadRequest(user(1L, EnumUserType.ADMIN), "Tipo de notificação repetido: MEETING_REMINDER",
                new NotificationPreferenceItemDTO(EnumNotificationType.MEETING_REMINDER, false),
                new NotificationPreferenceItemDTO(EnumNotificationType.MEETING_REMINDER, true));
    }

    @Test
    void rejectsEmptyOrMissingList() {
        assertBadRequest(user(1L, EnumUserType.ADMIN), "Informe ao menos uma preferência");
        assertThatThrownBy(() -> service.updateForUser(user(1L, EnumUserType.ADMIN), null))
                .isInstanceOfSatisfying(ResponseStatusException.class,
                        e -> assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void rejectsItemWithoutEmailEnabled() {
        assertBadRequest(user(1L, EnumUserType.ADMIN), "Preferência de notificação inválida",
                new NotificationPreferenceItemDTO(EnumNotificationType.TASK_ASSIGNED, null));
    }

    @Test
    void rejectsDisablingInviteEmail() {
        assertBadRequest(user(1L, EnumUserType.ADMIN), "O e-mail de convite não pode ser desativado",
                new NotificationPreferenceItemDTO(EnumNotificationType.MEETING_INVITE, false));
    }

    @Test
    void rejectsParticipantChangingTheOrganizerAlert() {
        assertBadRequest(user(1L, EnumUserType.PARTICIPANTE), "Tipo de notificação não disponível para o seu perfil",
                new NotificationPreferenceItemDTO(EnumNotificationType.ORGANIZER_NO_CONFIRMATION, false));
    }

    @Test
    void organizerCanChangeTheOrganizerAlert() {
        User organizer = user(1L, EnumUserType.ORGANIZADOR);
        when(repository.findByUserId(1L)).thenReturn(List.of());

        List<NotificationPreference> result = service.updateForUser(organizer, List.of(
                new NotificationPreferenceItemDTO(EnumNotificationType.ORGANIZER_NO_CONFIRMATION, false)));

        assertThat(result).filteredOn(p -> p.getType() == EnumNotificationType.ORGANIZER_NO_CONFIRMATION)
                .extracting(NotificationPreference::getEmailEnabled).containsExactly(false);
    }

    @Test
    void filterEmailEnabledRemovesOnlyDisabledUsers() {
        when(repository.findUserIdsWithEmailDisabled(eq(EnumNotificationType.MEETING_CANCELLED), anyCollection()))
                .thenReturn(Set.of(2L));

        Set<Long> result = service.filterEmailEnabled(EnumNotificationType.MEETING_CANCELLED, List.of(1L, 2L, 3L));

        assertThat(result).containsExactlyInAnyOrder(1L, 3L);
    }

    @Test
    void filterEmailEnabledKeepsEveryoneForInviteAndSkipsQueryForEmptyInput() {
        assertThat(service.filterEmailEnabled(EnumNotificationType.MEETING_INVITE, List.of(1L, 2L)))
                .containsExactlyInAnyOrder(1L, 2L);
        assertThat(service.filterEmailEnabled(EnumNotificationType.MEETING_REMINDER, List.of())).isEmpty();
        verifyNoInteractions(repository);
    }

    private void assertBadRequest(User user, String message, NotificationPreferenceItemDTO... items) {
        assertThatThrownBy(() -> service.updateForUser(user, List.of(items)))
                .isInstanceOfSatisfying(ResponseStatusException.class, e -> {
                    assertThat(e.getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getReason()).isEqualTo(message);
                });
        verify(repository, never()).saveAll(any());
    }

    private NotificationPreference stored(User user, EnumNotificationType type, boolean enabled) {
        NotificationPreference preference = NotificationPreference.builder()
                .user(user).type(type).emailEnabled(enabled).updatedAt(LocalDateTime.of(2026, 9, 1, 8, 0)).build();
        preference.setId(100L + type.ordinal());
        return preference;
    }

    private User user(Long id, EnumUserType type) {
        User user = User.builder().name("Usuário " + id).type(type).build();
        user.setId(id);
        return user;
    }
}
