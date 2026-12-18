package br.com.siger.siger_api.service;

import br.com.siger.siger_api.dto.participant.ParticipantTopicResponseDTO;
import br.com.siger.siger_api.dto.topic.TopicResponseDTO;
import br.com.siger.siger_api.global.service.GenericBaseService;
import br.com.siger.siger_api.model.MeetingMinutes;
import br.com.siger.siger_api.model.Topic;
import br.com.siger.siger_api.repository.MeetingMinutesRepository;
import br.com.siger.siger_api.repository.TopicRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TopicService extends GenericBaseService<TopicRepository, Topic, Long> {

    @Autowired
    private MeetingMinutesRepository meetingMinutesRepository;

    @Override
    public Topic create(Topic entity) {
        if (entity.getMeetingMinutes() != null && entity.getMeetingMinutes().getId() != null) {
            MeetingMinutes mm = meetingMinutesRepository.findById(entity.getMeetingMinutes().getId())
                .orElseThrow(() -> new IllegalArgumentException(
                    "Ata não encontrada com ID: " + entity.getMeetingMinutes().getId()));
            entity.setMeetingMinutes(mm);
        }
        return repository.save(entity);
    }

    @Transactional(readOnly = true)
    public List<TopicResponseDTO> findAllTopicsFromMeetingId(Long meetingMinutesId) {
        return repository.findAllByMeetingMinutesId(meetingMinutesId)
                .stream()
                .map(this::toResponseDTO)
                .toList();
    }

    private TopicResponseDTO toResponseDTO(Topic topic) {
        var participant = topic.getParticipant();

        ParticipantTopicResponseDTO participantDTO = participant == null
                ? null
                : new ParticipantTopicResponseDTO(
                participant.getId(),
                participant.getUser().getName()
        );

        return new TopicResponseDTO(
                topic.getId(),
                topic.getTitle(),
                topic.getTimer(),
                topic.getPriority().name(),
                participantDTO
        );
    }
}
