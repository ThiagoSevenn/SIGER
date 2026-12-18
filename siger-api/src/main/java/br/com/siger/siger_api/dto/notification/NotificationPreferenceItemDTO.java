package br.com.siger.siger_api.dto.notification;

import br.com.siger.siger_api.enums.EnumNotificationType;
import jakarta.validation.constraints.NotNull;

public record NotificationPreferenceItemDTO(
    @NotNull(message = "Informe o tipo de notificação") EnumNotificationType type,
    @NotNull(message = "Informe se o e-mail está habilitado") Boolean emailEnabled
) {}
