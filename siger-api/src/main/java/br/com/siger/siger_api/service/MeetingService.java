package br.com.siger.siger_api.service;

import br.com.siger.siger_api.dto.meeting.MeetingDayAndTimeDTO;
import br.com.siger.siger_api.dto.meeting.MeetingParticipationResponseDTO;
import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.event.MeetingCancelledEvent;
import br.com.siger.siger_api.filter.MeetingFilter;
import br.com.siger.siger_api.global.service.GenericBaseService;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;
import br.com.siger.siger_api.utils.SecurityUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class MeetingService extends GenericBaseService<MeetingRepository, Meeting, Long> {

    @Autowired
    ParticipantRepository participantRepository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    @Transactional(readOnly = true)
    public Page<Meeting> search(MeetingFilter filtro, Pageable pageable) {
        return repository.search(filtro, pageable);
    }

    @Transactional
    @Override
    public Meeting create(Meeting entity) {
        entity.setStatus(EnumMeetingStatus.NAO_INICIADO);
        entity.setCreatedAt(LocalDateTime.now());
        entity.setUpdatedAt(LocalDateTime.now());

        return repository.save(entity);
    }

    @Transactional
    @Override
    public Meeting update(Long id, Meeting entity) {
        Meeting savedEntity = findById(id);
        if (savedEntity == null) {
            throw new IllegalArgumentException("Meeting not found with ID: " + id);
        }

        BeanUtils.copyProperties(entity, savedEntity, "id", "createdAt", "user", "participants", "meetingMinutes");

        savedEntity.setUpdatedAt(LocalDateTime.now());

        return repository.save(savedEntity);
    }

    @Transactional(rollbackFor = Exception.class)
    public Meeting cancel(Long id) {
        Meeting meeting = findById(id);
        if (meeting == null) {
            throw new IllegalArgumentException("Meeting not found with ID: " + id);
        }
        if (meeting.getStatus() == EnumMeetingStatus.CANCELADO) {
            throw new IllegalStateException("The meeting has concluded.");
        }
        if (meeting.getStatus() == EnumMeetingStatus.CONCLUIDO) {
            throw new IllegalStateException("It is not possible to cancel a meeting that has already taken place.");
        }
 
        meeting.setStatus(EnumMeetingStatus.CANCELADO);
        meeting.setUpdatedAt(LocalDateTime.now());
 
        Meeting saved = repository.save(meeting);

        // Notifica os participantes depois do commit (NotificationEventListener). Não injeta EmailService aqui:
        // EmailService já depende de MeetingService, o que criaria dependência circular.
        eventPublisher.publishEvent(new MeetingCancelledEvent(saved.getId(), SecurityUtils.currentUser().getId()));

        return saved;
    }

    @Transactional(readOnly = true)
    public List<MeetingParticipationResponseDTO> findAllByUserId(Long userId) {

        return repository.findAllMeetingsByUserId(userId)
                .stream()
                .map(item -> MeetingParticipationResponseDTO.fromEntity(
                        item.getMeeting(),
                        item.getParticipant()
                ))
                .toList();
    }

    public List<Meeting> findByMonth(Integer month){
        return repository.findByMonth(month);
    }

    public List<Meeting> findFromToday() {

        LocalDateTime startOfToday = LocalDate.now().atStartOfDay();

        return repository.findFromToday(startOfToday);
    }

    public List<Meeting> findAll(){
        return repository.findAll();
    }

    public List<MeetingDayAndTimeDTO> findAllParticipatedMeetingsTimesByAuthenticatedUser(){
        Long userId = SecurityUtils.currentUser().getId();
        List<MeetingDayAndTimeDTO> response = new ArrayList<>();
        int minutes;
        LocalTime meetingTime,startTime, endTime;
        for (MeetingParticipationResponseDTO meeting : findAllByUserId(userId)) {
            if ((meeting.status() == EnumMeetingStatus.CONCLUIDO) && (meeting.participant().participation() == EnumParticipantParticipation.PARTICIPOU)) {
                meetingTime = meeting.estimatedMeetingDate().toLocalTime();
                minutes = meetingTime.getMinute();
                if (minutes >= 30){
                    startTime = meetingTime.withMinute(30).withSecond(0).withNano(0);
                    endTime = meetingTime.plusHours(1).withMinute(0).withSecond(0).withNano(0);
                }else {
                    startTime = meetingTime.withMinute(0).withSecond(0).withNano(0);
                    endTime = meetingTime.withMinute(30).withSecond(0).withNano(0);
                }
                response.add(new MeetingDayAndTimeDTO(meeting.estimatedMeetingDate().getDayOfWeek(), startTime, endTime));
            }
        }
        return response;
    }

    public MeetingDayAndTimeDTO findHigherAttendenceTime(){
            List<MeetingDayAndTimeDTO> meetings = findAllParticipatedMeetingsTimesByAuthenticatedUser();

            Map<MeetingDayAndTimeDTO, Long> frequency = meetings.stream()
                    .collect(Collectors.groupingBy(
                            Function.identity(),
                            Collectors.counting()
                    ));

            return frequency.entrySet().stream()
                    .max(Map.Entry.comparingByValue())
                    .map(Map.Entry::getKey)
                    .orElse(null);
    }

    @Transactional
    public Meeting iniciar(Long id) {
        String userEmail = SecurityUtils.currentUser().getEmail();
        Meeting meeting = findById(id);

        if (meeting == null) {
            throw new IllegalArgumentException("Meeting not found with ID: " + id);
        }
        if (!meeting.getUser().getEmail().equals(userEmail)) {
            throw new IllegalStateException("Only the organizer can start the meeting.");
        }
        if (meeting.getStatus() != EnumMeetingStatus.NAO_INICIADO) {
            throw new IllegalStateException("The meeting can't be initiated.");
        }

        meeting.setStatus(EnumMeetingStatus.EM_ANDAMENTO);
        meeting.setStartedAt(LocalDateTime.now());

        return repository.save(meeting);
    }

    @Transactional
    public Meeting finalize(Long id) {
        String userEmail = SecurityUtils.currentUser().getEmail();
        Meeting meeting = findById(id);

        if (meeting == null) {
            throw new IllegalArgumentException("Meeting not found with ID: " + id);
        }
        if (!meeting.getUser().getEmail().equals(userEmail)) {
            throw new IllegalStateException("Only the organizer can start the meeting.");
        }
        if (meeting.getStatus() != EnumMeetingStatus.EM_ANDAMENTO) {
            throw new IllegalStateException("The meeting can't be finished.");
        }

        meeting.setStatus(EnumMeetingStatus.CONCLUIDO);
        meeting.setEndedAt(LocalDateTime.now());

        for(Participant participant : meeting.getParticipants()){
            participant.setParticipation(participant.getParticipation() == EnumParticipantParticipation.SIM?
                    EnumParticipantParticipation.PARTICIPOU:
                    EnumParticipantParticipation.NAO_PARTICIPOU);
        }

        return repository.save(meeting);
    }
}
 