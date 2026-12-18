package br.com.siger.siger_api.scheduler;

import br.com.siger.siger_api.config.audio.AudioProperties;
import br.com.siger.siger_api.enums.EnumAudioStatus;
import br.com.siger.siger_api.model.MeetingAudio;
import br.com.siger.siger_api.repository.MeetingAudioRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class AudioCleanupScheduler {

    private final MeetingAudioRepository audioRepository;
    private final AudioProperties props;

    @Scheduled(initialDelay = 60_000, fixedDelay = 60_000) // a cada 30 min
    public void cleanup() {
        var pending = audioRepository.findByStatusAndFilesDeletedAtIsNull(EnumAudioStatus.TRANSCRIBED);

        if (pending.isEmpty()) {
            return;
        }

        log.info("Limpeza de áudio: {} reunião(ões) para processar.", pending.size());

        for (MeetingAudio audio : pending) {
            try {
                deleteMeetingFolder(audio.getMeetingId());
                audioRepository.markFilesDeleted(audio.getId(), Instant.now());
                log.info("Arquivos da reunião {} removidos.", audio.getMeetingId());
            } catch (Exception e) {
                // Não marca como excluído: tenta de novo na próxima execução.
                log.error("Falha ao remover os arquivos da reunião {}:", audio.getMeetingId(), e);
            }
        }
    }

    private void deleteMeetingFolder(Long meetingId) throws IOException {
        Path root = props.dir().toAbsolutePath().normalize();
        Path dir = root.resolve(String.valueOf(meetingId)).normalize();

        // Trava de segurança: nunca apagar fora da pasta de áudios nem a própria raiz.
        if (!dir.startsWith(root) || dir.equals(root)) {
            throw new IllegalStateException("Caminho inválido para exclusão: " + dir);
        }

        if (!Files.exists(dir)) {
            return; // já foi removida
        }

        Files.walkFileTree(dir, new SimpleFileVisitor<>() {
            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                Files.delete(file);
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult postVisitDirectory(Path d, IOException exc) throws IOException {
                if (exc != null) throw exc;
                Files.delete(d);
                return FileVisitResult.CONTINUE;
            }
        });
    }
}