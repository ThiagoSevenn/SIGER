package br.com.siger.siger_api.model;

import br.com.siger.siger_api.enums.EnumSegmentStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "tb_meeting_audio_segment",schema = "bd_siger",
        uniqueConstraints = @UniqueConstraint(columnNames = {"meeting_id", "segment_index"}))
@Getter
@Setter
@NoArgsConstructor
public class MeetingAudioSegment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meeting_id", nullable = false)
    private Long meetingId;

    @Column(name = "topic_id")
    private Long topicId;

    @Column(name = "segment_index", nullable = false)
    private int segmentIndex;

    @Column(nullable = false)
    private String filePath;

    @Enumerated(EnumType.STRING)
    private EnumSegmentStatus status = EnumSegmentStatus.PENDING;

    private int attempts;

    @Column(columnDefinition = "text")
    private String text;

    private Instant updatedAt;

    @PrePersist @PreUpdate
    void touch() { updatedAt = Instant.now(); }
}
