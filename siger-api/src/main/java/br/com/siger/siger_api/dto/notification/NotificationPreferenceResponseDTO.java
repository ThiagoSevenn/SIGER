package br.com.siger.siger_api.dto.notification;

import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.model.NotificationPreference;

public record NotificationPreferenceResponseDTO(
    EnumNotificationType type,
    String description,
    boolean emailEnabled,
    boolean editable
) {
    public static NotificationPreferenceResponseDTO fromEntity(NotificationPreference entity) {
        EnumNotificationType type = entity.getType();
        return new NotificationPreferenceResponseDTO(
            type,
            type.getDescription(),
            Boolean.TRUE.equals(entity.getEmailEnabled()),
            // O e-mail de convite traz os botões SIM/NÃO, única forma de confirmar presença.
            type != EnumNotificationType.MEETING_INVITE
        );
    }
}
