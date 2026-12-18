package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.enums.EnumMeetingStatus;
import br.com.siger.siger_api.enums.EnumParticipantParticipation;
import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.model.Meeting;

import java.time.LocalDateTime;
import java.util.List;

import br.com.siger.siger_api.model.MeetingParticipationProjection;
import br.com.siger.siger_api.repository.query.MeetingRepositoryQuery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MeetingRepository extends JpaRepository<Meeting, Long>, MeetingRepositoryQuery {

    @Query("SELECT m FROM Meeting m WHERE m.status = :status AND m.estimatedMeetingDate <= :now")
    List<Meeting> findMeetingsToStart(@Param("status") EnumMeetingStatus status,
                                      @Param("now") LocalDateTime now);
 
    @Query("SELECT m FROM Meeting m WHERE m.status = :status AND FUNCTION('TIMESTAMPADD', MINUTE, m.duration, m.estimatedMeetingDate) <= :now")
    List<Meeting> findMeetingsToFinish(@Param("status") EnumMeetingStatus status,
                                       @Param("now") LocalDateTime now);

    @Query("SELECT m FROM Meeting m WHERE FUNCTION('MONTH', m.estimatedMeetingDate) = :month")
    List<Meeting> findByMonth(@Param("month") Integer month);

    @Query("SELECT m FROM Meeting m WHERE m.estimatedMeetingDate >= :startOfDay ORDER BY m.estimatedMeetingDate ASC")
    List<Meeting> findFromToday(LocalDateTime startOfDay);

    /**
     * Reuniões na janela informada cujo organizador ainda não foi alertado e em que nenhum participante
     * (ignorada a própria linha do organizador) confirmou presença.
     */
    @Query("""
            SELECT m FROM Meeting m
            JOIN FETCH m.user u
            WHERE m.status = :status
              AND u.status = :userStatus
              AND m.estimatedMeetingDate <= :limit
              AND m.estimatedMeetingDate > :lowerBound
              AND NOT EXISTS (
                  SELECT 1 FROM MeetingOrganizerAlert a
                  WHERE a.meeting = m
                    AND a.meetingDate = m.estimatedMeetingDate)
              AND NOT EXISTS (
                  SELECT 1 FROM Participant p
                  WHERE p.meeting = m
                    AND p.user.id <> m.user.id
                    AND p.participation = :confirmed)
            """)
    List<Meeting> findWithoutConfirmationForAlert(@Param("status") EnumMeetingStatus status,
                                                  @Param("userStatus") EnumUserStatus userStatus,
                                                  @Param("confirmed") EnumParticipantParticipation confirmed,
                                                  @Param("limit") LocalDateTime limit,
                                                  @Param("lowerBound") LocalDateTime lowerBound);

    @Query("""
            SELECT
                m AS meeting,
                p AS participant
            FROM Meeting m
            LEFT JOIN m.participants p
                ON p.user.id = :userId
            WHERE m.user.id = :userId
               OR p.user.id = :userId
            """)
    List<MeetingParticipationProjection> findAllMeetingsByUserId(
            @Param("userId") Long userId
    );
}
