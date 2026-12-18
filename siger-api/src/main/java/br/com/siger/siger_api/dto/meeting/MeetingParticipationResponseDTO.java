package br.com.siger.siger_api.dto.meeting;

import br.com.siger.siger_api.dto.participant.ParticipantParticipationResponseDTO;
import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Participant;

import java.time.LocalDateTime;

public record MeetingParticipationResponseDTO(
        Long id,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime estimatedMeetingDate,
        LocalDateTime startedAt,
        LocalDateTime endedAt,
        String title,
        String description,
        String location,
        Integer duration,
        EnumMeetingStatus status,
        Long organizerId,
        String organizerEmail,
        ParticipantParticipationResponseDTO participant,
        Boolean isPresent
) {

    public static MeetingParticipationResponseDTO fromEntity(Meeting meeting, Participant participant) {
        return new MeetingParticipationResponseDTO(
                meeting.getId(),
                meeting.getCreatedAt(),
                meeting.getUpdatedAt(),
                meeting.getEstimatedMeetingDate(),
                meeting.getStartedAt(),
                meeting.getEndedAt(),
                meeting.getTitle(),
                meeting.getDescription(),
                meeting.getLocation(),
                meeting.getDuration(),
                meeting.getStatus(),
                meeting.getUser().getId(),
                meeting.getUser().getEmail(),
                ParticipantParticipationResponseDTO.fromEntity(participant),
                meeting.getIsPresent()
        );
    }

    public Meeting toEntity() {
        Meeting meeting = new Meeting();

        meeting.setId(id);
        meeting.setCreatedAt(createdAt);
        meeting.setUpdatedAt(updatedAt);
        meeting.setEstimatedMeetingDate(estimatedMeetingDate);
        meeting.setStartedAt(startedAt);
        meeting.setEndedAt(endedAt);
        meeting.setTitle(title);
        meeting.setDescription(description);
        meeting.setLocation(location);
        meeting.setDuration(duration);
        meeting.setStatus(status);
        meeting.setIsPresent(isPresent);

        return meeting;
    }
}
