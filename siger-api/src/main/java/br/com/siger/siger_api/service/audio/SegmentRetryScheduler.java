package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.enums.EnumSegmentStatus;
import br.com.siger.siger_api.repository.MeetingAudioSegmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;

@Component
@RequiredArgsConstructor
public class SegmentRetryScheduler {
    private final MeetingAudioSegmentRepository segRepo;
    private final SegmentTranscriptionService transcription;

    @Scheduled(fixedDelay = 120_000)
    public void retry() {
        var cutoff = Instant.now().minus(2, ChronoUnit.MINUTES);
        segRepo.findByStatusAndUpdatedAtBefore(EnumSegmentStatus.PENDING, cutoff)
                .forEach(s -> transcription.transcribe(s.getId()));

        // PROCESSING parado há muito tempo = a aplicação caiu no meio
        var stuck = Instant.now().minus(10, ChronoUnit.MINUTES);
        segRepo.findByStatusAndUpdatedAtBefore(EnumSegmentStatus.PROCESSING, stuck)
                .forEach(s -> transcription.transcribe(s.getId()));
    }
}
