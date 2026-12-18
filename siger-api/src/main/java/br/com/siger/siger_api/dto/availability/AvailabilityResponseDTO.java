package br.com.siger.siger_api.dto.availability;

import java.time.DayOfWeek;
import java.time.LocalDateTime;
import java.time.LocalTime;

import br.com.siger.siger_api.model.UserAvailability;

public record AvailabilityResponseDTO(
    Long id,
    DayOfWeek dayOfWeek,
    LocalTime startTime,
    LocalTime endTime,
    LocalDateTime updatedAt
) {
    public static AvailabilityResponseDTO fromEntity(UserAvailability entity) {
        return new AvailabilityResponseDTO(
            entity.getId(),
            entity.getDayOfWeek(),
            entity.getStartTime(),
            entity.getEndTime(),
            entity.getUpdatedAt()
        );
    }
}
