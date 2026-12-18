package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.event.MeetingTranscriptReadyEvent;
import br.com.siger.siger_api.event.MeetingTranscriptionCheckEvent;
import br.com.siger.siger_api.event.SegmentSavedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
@RequiredArgsConstructor
@Slf4j
public class MeetingAudioListener {
    private final SegmentTranscriptionService transcription;
    private final TranscriptAssemblerService assembler;
    private final MeetingSummaryService summaryService;

    // publicado dentro de transação -> só dispara depois do commit
    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onSegmentSaved(SegmentSavedEvent e) {
        transcription.transcribe(e.segmentId());
    }

    // publicado dentro e fora de transação -> @EventListener comum
    @Async
    @EventListener
    public void onCheck(MeetingTranscriptionCheckEvent e) {
        assembler.tryAssemble(e.meetingId());
    }

    @Async
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onReady(MeetingTranscriptReadyEvent e) {
        log.info("Transcrição da reunião {} pronta, gerando resumo", e.meetingId());
        summaryService.summarize(e.meetingId());
    }
}
