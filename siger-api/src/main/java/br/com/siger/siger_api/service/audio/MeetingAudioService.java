package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.config.audio.AudioProperties;
import br.com.siger.siger_api.enums.EnumAudioStatus;
import br.com.siger.siger_api.enums.EnumSegmentStatus;
import br.com.siger.siger_api.event.MeetingTranscriptionCheckEvent;
import br.com.siger.siger_api.event.SegmentSavedEvent;
import br.com.siger.siger_api.model.MeetingAudio;
import br.com.siger.siger_api.model.MeetingAudioSegment;
import br.com.siger.siger_api.repository.MeetingAudioRepository;
import br.com.siger.siger_api.repository.MeetingAudioSegmentRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class MeetingAudioService {
    private static final int MAX_SEGMENT_BYTES = 5 * 1024 * 1024;
    private static final int MAX_SEGMENTS = 5_000;

    private final ApplicationEventPublisher events;
    private final AudioProperties props;
    private final MeetingAudioSegmentRepository segRepo;
    private final MeetingAudioRepository audioRepo;

    @Transactional
    public void saveSegment(Long meetingId, int index, byte[] data) throws IOException {
        if (index < 0 || index >= MAX_SEGMENTS || data.length == 0 || data.length > MAX_SEGMENT_BYTES) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Segmento inválido");
        }
        Path dir = props.dir().resolve(String.valueOf(meetingId));
        Files.createDirectories(dir);
        Path file = dir.resolve(String.format("segment-%06d.webm", index));
        Files.write(file, data);

        audioRepo.findByMeetingId(meetingId).orElseGet(() -> {
            var a = new MeetingAudio();
            a.setMeetingId(meetingId);
            return audioRepo.save(a);
        });

        var seg = segRepo.findByMeetingIdAndSegmentIndex(meetingId, index)
                .orElseGet(MeetingAudioSegment::new);
        if (seg.getStatus() == EnumSegmentStatus.DONE) return; // reenvio idempotente

        seg.setMeetingId(meetingId);
        seg.setSegmentIndex(index);
        seg.setFilePath(file.toString());
        seg.setStatus(EnumSegmentStatus.PENDING);
        seg = segRepo.save(seg);

        events.publishEvent(new SegmentSavedEvent(seg.getId()));
    }

    @Transactional
    public void complete(Long meetingId, int totalSegments) {
        if (totalSegments <= 0 || totalSegments > MAX_SEGMENTS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "totalSegments inválido");
        }
        if (segRepo.countByMeetingIdAndSegmentIndexLessThan(meetingId, totalSegments) != totalSegments) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Há segmentos ausentes");
        }
        var audio = audioRepo.lockByMeetingId(meetingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
        audio.setTotalSegments(totalSegments);
        audio.setStatus(EnumAudioStatus.TRANSCRIBING);

        events.publishEvent(new MeetingTranscriptionCheckEvent(meetingId));
    }

    @Transactional(readOnly = true)
    public MeetingAudio get(Long meetingId) {
        return audioRepo.findByMeetingId(meetingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}