package br.com.siger.siger_api.service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.dto.notification.NotificationPreferenceItemDTO;
import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.model.NotificationPreference;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.NotificationPreferenceRepository;

/**
 * Preferências de e-mail por tipo de notificação (RF37).
 * A preferência controla apenas o e-mail: a notificação in-app é sempre gravada.
 * Ausência de linha no banco significa e-mail habilitado (opt-out).
 */
@Service
public class NotificationPreferenceService {

    /** Tipos que só fazem sentido para quem organiza reuniões (ADMIN e ORGANIZADOR). */
    private static final Set<EnumNotificationType> ORGANIZER_ONLY_TYPES =
            EnumSet.of(EnumNotificationType.ORGANIZER_NO_CONFIRMATION);

    private final NotificationPreferenceRepository repository;

    public NotificationPreferenceService(NotificationPreferenceRepository repository) {
        this.repository = repository;
    }

    /**
     * Todos os tipos aplicáveis ao papel do usuário, na ordem do enum, com o default (habilitado)
     * para os que não têm linha no banco.
     */
    @Transactional(readOnly = true)
    public List<NotificationPreference> findForUser(User user) {
        return merge(user, loadByType(user));
    }

    /**
     * Atualização parcial: faz upsert apenas dos tipos enviados.
     *
     * @return a lista completa pós-atualização, no mesmo formato de {@link #findForUser(User)}
     */
    @Transactional(rollbackFor = Exception.class)
    public List<NotificationPreference> updateForUser(User user, List<NotificationPreferenceItemDTO> items) {
        validate(user, items);

        Map<EnumNotificationType, NotificationPreference> byType = loadByType(user);
        LocalDateTime now = LocalDateTime.now();
        List<NotificationPreference> toSave = new ArrayList<>();

        for (NotificationPreferenceItemDTO item : items) {
            // Convite é sempre enviado; ligar o e-mail de convite não tem o que persistir.
            if (item.type() == EnumNotificationType.MEETING_INVITE) {
                continue;
            }

            NotificationPreference preference = byType.get(item.type());
            if (preference == null) {
                preference = NotificationPreference.builder()
                        .user(user)
                        .type(item.type())
                        .build();
                byType.put(item.type(), preference);
            }
            preference.setEmailEnabled(item.emailEnabled());
            preference.setUpdatedAt(now);
            toSave.add(preference);
        }

        repository.saveAll(toSave);
        return merge(user, byType);
    }

    /** Se o usuário deve receber o e-mail deste tipo. Convite é sempre enviado. */
    @Transactional(readOnly = true)
    public boolean isEmailEnabled(Long userId, EnumNotificationType type) {
        if (type == EnumNotificationType.MEETING_INVITE) {
            return true;
        }
        return repository.findByUserIdAndType(userId, type)
                .map(p -> Boolean.TRUE.equals(p.getEmailEnabled()))
                .orElse(true);
    }

    /**
     * Versão em lote de {@link #isEmailEnabled(Long, EnumNotificationType)}, para os schedulers e listeners.
     *
     * @return os IDs, dentre os informados, que devem receber o e-mail
     */
    @Transactional(readOnly = true)
    public Set<Long> filterEmailEnabled(EnumNotificationType type, Collection<Long> userIds) {
        Set<Long> enabled = new HashSet<>(userIds);
        if (enabled.isEmpty() || type == EnumNotificationType.MEETING_INVITE) {
            return enabled;
        }
        enabled.removeAll(repository.findUserIdsWithEmailDisabled(type, enabled));
        return enabled;
    }

    private void validate(User user, List<NotificationPreferenceItemDTO> items) {
        // O projeto não tem spring-boot-starter-validation: as anotações dos DTOs não são aplicadas,
        // então as regras de presença são checadas aqui.
        if (items == null || items.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                "Informe ao menos uma preferência");
        }

        Set<EnumNotificationType> seen = EnumSet.noneOf(EnumNotificationType.class);

        for (NotificationPreferenceItemDTO item : items) {
            if (item == null || item.type() == null || item.emailEnabled() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Preferência de notificação inválida");
            }
            if (!seen.add(item.type())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de notificação repetido: " + item.type());
            }
            if (item.type() == EnumNotificationType.MEETING_INVITE && !item.emailEnabled()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "O e-mail de convite não pode ser desativado");
            }
            if (!applicableTypes(user).contains(item.type())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Tipo de notificação não disponível para o seu perfil");
            }
        }
    }

    private Map<EnumNotificationType, NotificationPreference> loadByType(User user) {
        Map<EnumNotificationType, NotificationPreference> byType = new EnumMap<>(EnumNotificationType.class);
        for (NotificationPreference preference : repository.findByUserId(user.getId())) {
            byType.put(preference.getType(), preference);
        }
        return byType;
    }

    private List<NotificationPreference> merge(User user, Map<EnumNotificationType, NotificationPreference> byType) {
        return applicableTypes(user).stream()
                .map(type -> {
                    NotificationPreference stored = byType.get(type);
                    boolean enabled = type == EnumNotificationType.MEETING_INVITE
                            || stored == null
                            || Boolean.TRUE.equals(stored.getEmailEnabled());
                    return NotificationPreference.builder()
                            .user(user)
                            .type(type)
                            .emailEnabled(enabled)
                            .updatedAt(stored != null ? stored.getUpdatedAt() : null)
                            .build();
                })
                .toList();
    }

    private List<EnumNotificationType> applicableTypes(User user) {
        boolean organizer = user.getType() == EnumUserType.ADMIN || user.getType() == EnumUserType.ORGANIZADOR;
        return Arrays.stream(EnumNotificationType.values())
                .filter(type -> organizer || !ORGANIZER_ONLY_TYPES.contains(type))
                .toList();
    }
}
