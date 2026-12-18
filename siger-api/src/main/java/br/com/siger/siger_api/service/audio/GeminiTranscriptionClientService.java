package br.com.siger.siger_api.service.audio;

import br.com.siger.siger_api.config.audio.TranscriptionProperties;
import com.google.genai.Client;
import com.google.genai.types.Content;
import com.google.genai.types.GenerateContentConfig;
import com.google.genai.types.GenerateContentResponse;
import com.google.genai.types.Part;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
public class GeminiTranscriptionClientService implements TranscriptionClientService {

    private static final String PROMPT = """
            Transcreva fielmente este áudio de uma reunião, em português do Brasil.
            Regras:
            - Responda somente com a transcrição, sem introdução nem comentários.
            - Não resuma, não corrija e não invente trechos.
            - Se houver mais de uma voz, quebre a linha a cada troca de pessoa.
            - Se não houver fala audível, responda com texto vazio.
            """;

    private final Client client;
    private final TranscriptionProperties props;

    public GeminiTranscriptionClientService(TranscriptionProperties props) {
        this.props = props;
        this.client = Client.builder().apiKey(props.apiKey()).build();
    }

    @Override
    public String transcribe(Path file) throws Exception {
        byte[] bytes = Files.readAllBytes(file);

        Content content = Content.fromParts(
                Part.fromText(PROMPT),
                Part.fromBytes(bytes, "audio/webm"));

        GenerateContentConfig config = GenerateContentConfig.builder()
                .temperature(0f)
                .build();

        GenerateContentResponse resp =
                client.models.generateContent(props.model(), content, config);

        String text = resp.text();
        return text == null ? "" : text.trim();
    }

    @PreDestroy
    void close() {
        client.close();
    }
}