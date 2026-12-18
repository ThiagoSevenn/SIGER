package br.com.siger.siger_api.model;

import br.com.siger.siger_api.enums.EnumAudioStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "tb_meeting_audio", schema = "bd_siger")
@Getter
@Setter
@NoArgsConstructor
public class MeetingAudio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "meeting_id", nullable = false, unique = true)
    private Long meetingId;

    private Integer totalSegments;

    @Enumerated(EnumType.STRING)
    private EnumAudioStatus status = EnumAudioStatus.RECORDING;

    @Column(columnDefinition = "text")
    private String transcript;

    @Column(name = "files_deleted_at")
    private Instant filesDeletedAt;
}
