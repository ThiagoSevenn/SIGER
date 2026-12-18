package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.enums.EnumAudioStatus;
import br.com.siger.siger_api.model.MeetingAudio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MeetingAudioRepository extends JpaRepository<MeetingAudio, Long> {
    Optional<MeetingAudio> findByMeetingId(Long meetingId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from MeetingAudio a where a.meetingId = :meetingId")
    Optional<MeetingAudio> lockByMeetingId(Long meetingId);

    List<MeetingAudio> findByStatusAndFilesDeletedAtIsNull(EnumAudioStatus status);

    @Modifying
    @Transactional
    @Query("update MeetingAudio a set a.filesDeletedAt = :at where a.id = :id")
    void markFilesDeleted(Long id, Instant at);
}
