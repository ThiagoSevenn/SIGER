package br.com.siger.siger_api.service.audio;

import java.nio.file.Path;

public interface TranscriptionClientService {
    String transcribe(Path audioFile) throws Exception;
}