package br.com.siger.siger_api.dto.notification;

import java.time.LocalDateTime;

import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.model.Notification;

public record NotificationResponseDTO(
    Long id,
    Long meetingId,
    EnumNotificationType type,
    String title,
    String message,
    boolean read,
    LocalDateTime createdAt
) {
    public static NotificationResponseDTO fromEntity(Notification entity) {
        return new NotificationResponseDTO(
            entity.getId(),
            entity.getMeeting() != null ? entity.getMeeting().getId() : null,
            entity.getType(),
            entity.getTitle(),
            entity.getMessage(),
            entity.getReadAt() != null,
            entity.getCreatedAt()
        );
    }
}
