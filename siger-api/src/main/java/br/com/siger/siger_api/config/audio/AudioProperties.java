package br.com.siger.siger_api.config.audio;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.nio.file.Path;

@ConfigurationProperties(prefix = "spring.audio")
public record AudioProperties(Path dir) {}