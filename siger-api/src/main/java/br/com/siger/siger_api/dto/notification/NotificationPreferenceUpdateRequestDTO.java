package br.com.siger.siger_api.dto.notification;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record NotificationPreferenceUpdateRequestDTO(
    @NotEmpty(message = "Informe ao menos uma preferência")
    @Valid
    List<NotificationPreferenceItemDTO> preferences
) {}
