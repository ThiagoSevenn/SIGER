package br.com.siger.siger_api.repository;

import br.com.siger.siger_api.enums.EnumSegmentStatus;
import br.com.siger.siger_api.model.MeetingAudioSegment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface MeetingAudioSegmentRepository extends JpaRepository<MeetingAudioSegment, Long> {
    Optional<MeetingAudioSegment> findByMeetingIdAndSegmentIndex(Long meetingId, int index);
    long countByMeetingIdAndSegmentIndexLessThan(Long meetingId, int total);
    List<MeetingAudioSegment> findByMeetingIdAndSegmentIndexLessThanOrderBySegmentIndex(Long meetingId, int total);
    List<MeetingAudioSegment> findByStatusAndUpdatedAtBefore(EnumSegmentStatus status, Instant before);
}
