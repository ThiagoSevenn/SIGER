package br.com.siger.siger_api.dto.participant;

import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumParticipantRole;
import br.com.siger.siger_api.model.Participant;

public record ParticipantParticipationResponseDTO(
        Long id,
        Long userId,
        String userName,
        EnumParticipantRole role,
        EnumParticipantParticipation participation
) {

    public static ParticipantParticipationResponseDTO fromEntity(
            Participant participant
    ) {
        if (participant == null) {
            return null;
        }

        return new ParticipantParticipationResponseDTO(
                participant.getId(),
                participant.getUser().getId(),
                participant.getUser().getName(),
                participant.getRole(),
                participant.getParticipation()
        );
    }
}
