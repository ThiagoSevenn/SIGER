package br.com.siger.siger_api.config.audio;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
public class AudioDirectoryInitializer {

    private final AudioProperties props;

    @PostConstruct
    void init() throws IOException {
        Path dir = props.dir().toAbsolutePath().normalize();
        Files.createDirectories(dir);

        if (!Files.isWritable(dir)) {
            throw new IllegalStateException("Sem permissão de escrita em: " + dir);
        }
    }
}