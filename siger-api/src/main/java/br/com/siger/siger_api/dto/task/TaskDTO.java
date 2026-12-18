package br.com.siger.siger_api.dto.task;

import br.com.siger.siger_api.enums.EnumTaskStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

public record TaskDTO(
        @NotBlank
        @Size(max = 255)
        String title,

        String description,

        @NotNull
        EnumTaskStatus status,

        @NotNull
        LocalDateTime dueDate,

        Long assigneeId,

        @NotNull
        Long meetingId
) {}

