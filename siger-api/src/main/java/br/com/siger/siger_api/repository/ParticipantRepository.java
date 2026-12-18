package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumReminderType;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.model.Participant;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

import br.com.siger.siger_api.repository.query.ParticipantRepositoryQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ParticipantRepository extends JpaRepository<Participant, Long>, ParticipantRepositoryQuery {

    boolean existsByUserIdAndMeetingId(Long userId, Long meetingId);
 
    List<Participant> findByMeetingId(Long meetingId);

    @Query("SELECT COUNT(p) FROM Participant p WHERE p.user.id = :userId AND p.participation = 'PARTICIPOU' ")
    double countParticipations(Long userId);

    List<Participant> findByUserId(Long userId);
    @Query("""
            SELECT p FROM Participant p
            JOIN FETCH p.user u
            JOIN FETCH p.meeting m
            JOIN FETCH m.user
            WHERE m.status = :meetingStatus
              AND u.status = :userStatus
              AND p.participation IN :participations
              AND m.estimatedMeetingDate <= :limit
              AND m.estimatedMeetingDate > :lowerBound
              AND NOT EXISTS (
                  SELECT 1 FROM MeetingReminder r
                  WHERE r.participant = p
                    AND r.reminderType = :reminderType
                    AND r.meetingDate = m.estimatedMeetingDate)
            """)
    List<Participant> findEligibleForReminder(@Param("meetingStatus") EnumMeetingStatus meetingStatus,
                                              @Param("userStatus") EnumUserStatus userStatus,
                                              @Param("participations") Collection<EnumParticipantParticipation> participations,
                                              @Param("reminderType") EnumReminderType reminderType,
                                              @Param("limit") LocalDateTime limit,
                                              @Param("lowerBound") LocalDateTime lowerBound);

    Participant findByUserIdAndMeetingId(Long userId, Long meetingId);
}
