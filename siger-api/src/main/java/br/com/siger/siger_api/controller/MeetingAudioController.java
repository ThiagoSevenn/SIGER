package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.enums.EnumAudioStatus;
import br.com.siger.siger_api.service.audio.MeetingAudioService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;

@RestController
@RequestMapping("/meeting/{meetingId}/audio")
@RequiredArgsConstructor
public class MeetingAudioController {
    private final MeetingAudioService service;

    @PostMapping(value = "/segments", consumes = MediaType.APPLICATION_OCTET_STREAM_VALUE)
    public ResponseEntity<Void> segment(@PathVariable Long meetingId,
                                        @RequestParam int index,
                                        @RequestBody byte[] data) throws IOException {
        service.saveSegment(meetingId, index, data);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/complete")
    public ResponseEntity<Void> complete(@PathVariable Long meetingId,
                                         @RequestBody CompleteRequest body) {
        service.complete(meetingId, body.totalSegments());
        return ResponseEntity.accepted().build();
    }

    @GetMapping("/transcript")
    public TranscriptResponse transcript(@PathVariable Long meetingId) {
        var a = service.get(meetingId);
        return new TranscriptResponse(a.getStatus(), a.getTranscript());
    }

    public record CompleteRequest(int totalSegments) {}
    public record TranscriptResponse(EnumAudioStatus status, String transcript) {}
}
