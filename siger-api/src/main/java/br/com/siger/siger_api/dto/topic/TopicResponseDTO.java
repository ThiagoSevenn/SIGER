package br.com.siger.siger_api.dto.topic;

import br.com.siger.siger_api.dto.participant.ParticipantTopicResponseDTO;

public record TopicResponseDTO(
        Long id,
        String title,
        Integer time,
        String priority,
        ParticipantTopicResponseDTO responsibleParticipant
) {
}
