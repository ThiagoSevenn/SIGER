package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.enums.EnumSegmentStatus;
import br.com.siger.siger_api.event.MeetingTranscriptionCheckEvent;
import br.com.siger.siger_api.repository.MeetingAudioSegmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
@Slf4j
public class SegmentTranscriptionService {
    private static final int MAX_ATTEMPTS = 3;
    private static final long MIN_BYTES = 2_000; // abaixo disso é praticamente silêncio

    private final MeetingAudioSegmentRepository segRepo;
    private final TranscriptionClientService client;
    private final ApplicationEventPublisher events;

    // Sem @Transactional de propósito: a chamada HTTP é longa e não deve segurar conexão do banco.
    public void transcribe(Long segmentId) {
        var seg = segRepo.findById(segmentId).orElse(null);
        if (seg == null || seg.getStatus() == EnumSegmentStatus.DONE) return;

        seg.setStatus(EnumSegmentStatus.PROCESSING);
        seg.setAttempts(seg.getAttempts() + 1);
        segRepo.save(seg);

        try {
            Path file = Path.of(seg.getFilePath());
            String text = Files.size(file) < MIN_BYTES ? "" : client.transcribe(file);
            seg.setText(text.trim());
            seg.setStatus(EnumSegmentStatus.DONE);
        } catch (Exception ex) {
            log.warn("Falha ao transcrever segmento {} (tentativa {}): {}",
                    seg.getId(), seg.getAttempts(), ex.getMessage());
            seg.setStatus(seg.getAttempts() >= MAX_ATTEMPTS ? EnumSegmentStatus.FAILED : EnumSegmentStatus.PENDING);
        }
        segRepo.save(seg);
        events.publishEvent(new MeetingTranscriptionCheckEvent(seg.getMeetingId()));
    }
}