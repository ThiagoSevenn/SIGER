package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.model.MeetingMinutes;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

public interface MeetingMinutesRepository extends JpaRepository<MeetingMinutes, Long> {

    @Query("""
        SELECT COALESCE(MAX(m.version), 0)
        FROM MeetingMinutes m
        WHERE m.meeting.id = :meetingId
    """)
    Integer findMaxVersionByMeetingId(Long meetingId);

    @Query("""
        SELECT m
        FROM MeetingMinutes m
        WHERE m.meeting.id = :meetingId AND m.isCurrent = true
""")
    Optional<MeetingMinutes> findCurrentByMeetingId(Long meetingId);

    @Modifying
    @Transactional
    @Query("""
    update MeetingMinutes m
       set m.aiNotes = :notes, m.aiDecisions = :decisions, m.aiStatus = :status
     where m.id = :id
""")
    void updateAiSummary(Long id, String notes, String decisions, String status);

    @Modifying
    @Transactional
    @Query("update MeetingMinutes m set m.aiStatus = :status where m.id = :id")
    void updateAiStatus(Long id, String status);

    @Modifying
    @Transactional
    @Query("""
    update MeetingMinutes m set m.notes = :text
     where m.id = :id and (m.notes is null or trim(m.notes) = '')
""")
    int fillNotesIfBlank(Long id, String text);

    @Modifying
    @Transactional
    @Query("""
    update MeetingMinutes m set m.decision = :text
     where m.id = :id and (m.decision is null or trim(m.decision) = '')
""")
    int fillDecisionIfBlank(Long id, String text);

}
