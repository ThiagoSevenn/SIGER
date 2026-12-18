package br.com.siger.siger_api.config.audio;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "spring.transcription")
public record TranscriptionProperties(String apiKey, String model, String language) {}
