package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.enums.EnumAudioStatus;
import br.com.siger.siger_api.enums.EnumSegmentStatus;
import br.com.siger.siger_api.event.MeetingTranscriptReadyEvent;
import br.com.siger.siger_api.model.MeetingAudioSegment;
import br.com.siger.siger_api.repository.MeetingAudioRepository;
import br.com.siger.siger_api.repository.MeetingAudioSegmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TranscriptAssemblerService {
    private final MeetingAudioRepository audioRepo;
    private final MeetingAudioSegmentRepository segRepo;
    private final ApplicationEventPublisher events;

    @Transactional
    public void tryAssemble(Long meetingId) {
        // lock da linha: evita que dois segmentos terminando juntos montem duas vezes
        var audio = audioRepo.lockByMeetingId(meetingId).orElse(null);
        if (audio == null || audio.getTotalSegments() == null
                || audio.getStatus() == EnumAudioStatus.TRANSCRIBED) return;

        int total = audio.getTotalSegments();
        var segs = segRepo.findByMeetingIdAndSegmentIndexLessThanOrderBySegmentIndex(meetingId, total);

        if (segs.stream().anyMatch(s -> s.getStatus() == EnumSegmentStatus.FAILED)) {
            audio.setStatus(EnumAudioStatus.FAILED);
            return;
        }
        if (segs.size() < total || segs.stream().anyMatch(s -> s.getStatus() != EnumSegmentStatus.DONE)) {
            return; // ainda faltam segmentos
        }

        String full = segs.stream()
                .map(MeetingAudioSegment::getText)
                .filter(t -> t != null && !t.isBlank())
                .collect(Collectors.joining("\n"));

        audio.setTranscript(full);
        audio.setStatus(EnumAudioStatus.TRANSCRIBED);
        events.publishEvent(new MeetingTranscriptReadyEvent(meetingId));
    }
}
