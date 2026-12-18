package br.com.siger.siger_api.service;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumNotificationType;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.filter.ParticipantFilter;
import br.com.siger.siger_api.global.service.GenericBaseService;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.Notification;
import br.com.siger.siger_api.model.Participant;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingRepository;
import br.com.siger.siger_api.repository.NotificationRepository;
import br.com.siger.siger_api.repository.ParticipantRepository;
import br.com.siger.siger_api.repository.UserRepository;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ParticipantService extends GenericBaseService<ParticipantRepository, Participant, Long> {

    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    @Autowired
    private UserRepository userRepository;
 
    @Autowired
    private MeetingRepository meetingRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Transactional
    @Override
    public Participant create(Participant entity) {
        User user = userRepository.findById(entity.getUser().getId())
                .orElseThrow(() -> new IllegalArgumentException("Usuário não encontrado com ID: " + entity.getUser().getId()));

        Meeting meeting = meetingRepository.findById(entity.getMeeting().getId())
                .orElseThrow(() -> new IllegalArgumentException("Reunião não encontrada com ID: " + entity.getMeeting().getId()));

        if (user.getStatus() != EnumUserStatus.ATIVO) {
            throw new IllegalStateException("Não é possível adicionar um usuário inativo como participante.");
        }
        if (meeting.getStatus() == EnumMeetingStatus.CANCELADO) {
            throw new IllegalStateException("Não é possível adicionar participantes a uma reunião cancelada.");
        }
        if (meeting.getStatus() == EnumMeetingStatus.CONCLUIDO) {
            throw new IllegalStateException("Não é possível adicionar participantes a uma reunião já concluída.");
        }
        if (repository.existsByUserIdAndMeetingId(entity.getUser().getId(), entity.getMeeting().getId())) {
            throw new IllegalStateException("O usuário já é participante desta reunião.");
        }

        entity.setParticipation(EnumParticipantParticipation.TALVEZ);

        Participant participant = repository.save(entity);

        // Notificação in-app do convite. O e-mail de convite é sempre enviado (não há preferência para desligá-lo).
        notificationRepository.save(Notification.builder()
                .user(user)
                .meeting(meeting)
                .type(EnumNotificationType.MEETING_INVITE)
                .title("Convite para reunião")
                .message("\"" + meeting.getTitle() + "\" - " + meeting.getEstimatedMeetingDate().format(DATE_TIME_FORMAT) + ".")
                .createdAt(LocalDateTime.now())
                .build());

        emailService.sendInvite(participant.getUser().getId(),participant.getId(),participant.getMeeting().getId());

        return participant;
    }
 
    @Transactional(readOnly = true)
    public List<Participant> findByMeeting(Long meetingId) {
        if (!meetingRepository.existsById(meetingId)) {
            throw new IllegalArgumentException("Reunião não encontrada com ID: " + meetingId);
        }
        return repository.findByMeetingId(meetingId);
    }
    @Transactional(readOnly = true)
    public Page<Participant> search(ParticipantFilter filter, Pageable pageable) {
        return repository.search(filter, pageable);
    }

    public Participant findByUserIdAndMeetingId(Long userId, Long meetingId) {
        return repository.findByUserIdAndMeetingId(userId, meetingId);
    }

    @Override
    @Transactional
    public Participant update(Long id, Participant entity) {
        Participant saved = findById(id);

        BeanUtils.copyProperties(entity, saved,
                "id", "meeting", "user", "createdAt");

        return repository.save(saved);
    }
}
