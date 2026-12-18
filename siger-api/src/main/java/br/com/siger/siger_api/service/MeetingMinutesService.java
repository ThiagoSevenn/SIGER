package br.com.siger.siger_api.service;

import br.com.siger.siger_api.dto.meeting.minutes.SummaryAiDTO;
import br.com.siger.siger_api.global.service.GenericBaseService;
import br.com.siger.siger_api.model.AiLog;
import br.com.siger.siger_api.model.Meeting;
import br.com.siger.siger_api.model.MeetingMinutes;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.MeetingMinutesRepository;
import br.com.siger.siger_api.repository.MeetingRepository;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;

@Slf4j
@Service
public class MeetingMinutesService extends GenericBaseService<MeetingMinutesRepository, MeetingMinutes, Long> {

    @Autowired
    private AiLogService ai;

    @Autowired
    private MeetingRepository meetingRepository;

    @Override
    @Transactional
    public MeetingMinutes create(MeetingMinutes entity) {

        Long meetingId = entity.getMeeting().getId();

        // Busca a reunião completa.
        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Reunião não encontrada.")
                );

        entity.setMeeting(meeting);

        // Gera os objetivos antes de persistir a ata.
        gerarObjetivosSeNecessario(entity, meeting);

        // Desativa a ata anterior, caso exista.
        repository.findCurrentByMeetingId(meetingId).ifPresent(old -> {
            old.setIsCurrent(false);
            repository.save(old);
        });

        // Calcula a versão.
        Integer maxVersion = repository.findMaxVersionByMeetingId(meetingId);

        entity.setVersion(maxVersion == null ? 1 : maxVersion + 1);
        entity.setIsCurrent(true);
        entity.setCreatedAt(LocalDateTime.now());

        // Identifica o usuário autenticado.
        User currentUser = (User) SecurityContextHolder
                .getContext()
                .getAuthentication()
                .getPrincipal();

        entity.setUser(currentUser);

        // Salva a ata com os objetivos gerados.
        MeetingMinutes saved = repository.save(entity);

        saved.setTopics(new ArrayList<>());

        return saved;
    }

    public String createSummaryAi(String objectives, String notes, String decision) {
        String meetingData = """
                Objetivos: %s
                Notas: %s
                Decisões: %s
        """.formatted(objectives, notes, decision);

        String prompt = """
                Resuma o conteúdo fornecido para um contexto empresarial, mantendo apenas informações relevantes e evitando repetições.
                Retorne obrigatoriamente no formato:
        
                Objetivos: ...
                Notas: ...
                Decisões: ...
        
                Critérios:
                    Objetivos: metas, intenções, prioridades ou resultados esperados.
                    Notas: informações discutidas, observações, contexto, problemas ou pontos de atenção que não sejam decisões.
                    Decisões: ações, definições, aprovações ou acordos efetivamente estabelecidos.
                    Não invente ou deduza informações que não estejam no conteúdo.
                    Seja objetivo, conciso e profissional.
                    Preserve o significado original.
                    Não misture informações entre as categorias.
                    Se não houver informação suficiente para uma categoria, utilize "Não identificado".
                    Não inclua introduções, conclusões ou categorias adicionais.
                    
                Dados da reunião:
                    %s
        """.formatted(meetingData);
        String response = ai.generateOutpuFromPrompt(prompt);
        ai.create(new AiLog(meetingData,response,false,"Summary Minutes"));
        return response;
    }

    public String createSummaryAiObjectives(String description) {

        if (description == null || description.isBlank()) {
            return "";
        }

        String prompt = """
            Você é um assistente especializado em documentação
            de reuniões empresariais.

            Analise a descrição fornecida e produza um resumo
            que represente os objetivos da reunião.

            Critérios:
                - Identifique o propósito principal da reunião.
                - Extraia metas, intenções, prioridades e resultados esperados.
                - Utilize linguagem formal e profissional.
                - Seja objetivo, claro e conciso.
                - Preserve o significado original.
                - Não invente informações.
                - Não misture objetivos com notas ou decisões.
                - Prefira estruturar os objetivos em tópicos quando houver
                  mais de um.
                - Não inclua introduções ou conclusões.
                - Caso não existam informações suficientes, retorne
                  "Objetivos não identificados".
                  
            Formatação obrigatória:
                - Retorne somente os textos dos objetivos.
                - Não utilize títulos ou subtítulos.
                - Não utilize marcadores, listas ou numeração.
                - Não utilize Markdown, negrito ou asteriscos.
                - Cada objetivo deve ocupar um parágrafo independente.
                - Separe os parágrafos por uma linha em branco.
                - Cada parágrafo deve ser uma frase completa.
                - Inicie cada parágrafo com letra maiúscula.

            Descrição da reunião:
                %s
            """.formatted(description);

        String response = ai.generateOutpuFromPrompt(prompt);

        if (response == null || response.isBlank()) {
            return "";
        }

        response = response.trim();

        // Remove marcadores e títulos em negrito.
        response = response.replaceAll(
                "\\s*\\*\\s*\\*\\*(.*?)\\*\\*:?\\s*",
                "\n\n"
        ).trim();

        try {
            ai.create(new AiLog(
                    description,
                    response,
                    false,
                    "Summary Minutes"
            ));
        } catch (Exception e) {
            log.error("Não foi possível registrar o histórico da IA.", e);
        }

        return response;
    }

    private void gerarObjetivosSeNecessario(MeetingMinutes minutes, Meeting meeting) {

        // Não sobrescreve objetivos que já foram preenchidos.
        if (minutes.getObjectives() != null &&
                !minutes.getObjectives().isBlank()) {
            return;
        }

        String description = meeting.getDescription();

        if (description == null || description.isBlank()) {
            return;
        }

        try {
            log.info("Gerando objetivos para a reunião ID: {}", meeting.getId());

            String objectives = createSummaryAiObjectives(description);

            if (objectives != null && !objectives.isBlank()) {
                minutes.setObjectives(objectives);

                log.info("Objetivos gerados com sucesso para a reunião ID: {}",
                        meeting.getId());
            }

        } catch (Exception e) {
            log.error("Erro ao gerar objetivos da reunião com IA:", e);
        }
    }

    public SummaryAiDTO parseMinutes(String output) {

        String objetivos = "";
        String notas = "";
        String decisoes = "";

        int objetivosIndex = output.indexOf("Objetivos:");
        int notasIndex = output.indexOf("Notas:");
        int decisoesIndex = output.indexOf("Decisões:");

        if (objetivosIndex != -1 && notasIndex != -1) {
            objetivos = output.substring(objetivosIndex + "Objetivos:".length(), notasIndex).trim();
        }

        if (notasIndex != -1 && decisoesIndex != -1) {
            notas = output.substring(notasIndex + "Notas:".length(), decisoesIndex).trim();
        }

        if (decisoesIndex != -1) {
            decisoes = output.substring(decisoesIndex + "Decisões:".length()).trim();
        }

        return new SummaryAiDTO(objetivos, notas, decisoes);
    }

    @Override
    @Transactional
    public MeetingMinutes update(Long id, MeetingMinutes entity) {

        MeetingMinutes savedEntity = findById(id);

        if (savedEntity == null) {
            throw new EntityNotFoundException(
                    "Ata não encontrada com ID: " + id
            );
        }

        // Copia os demais campos, preservando informações importantes.
        BeanUtils.copyProperties(
                entity,
                savedEntity,
                "id",
                "version",
                "isCurrent",
                "createdAt",
                "user",
                "meeting",
                "topics",
                "objectives",
                "notes",
                "decision"
        );

        // Atualiza objetivos somente quando houver conteúdo.
        if (entity.getObjectives() != null &&
                !entity.getObjectives().isBlank()) {
            savedEntity.setObjectives(entity.getObjectives());
        }

        // Atualiza notas quando forem informadas.
        if (entity.getNotes() != null) {
            savedEntity.setNotes(entity.getNotes());
        }

        // Atualiza decisões quando forem informadas.
        if (entity.getDecision() != null) {
            savedEntity.setDecision(entity.getDecision());
        }

        // Recupera a reunião associada à ata.
        Long meetingId = savedEntity.getMeeting().getId();

        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new EntityNotFoundException("Reunião não encontrada.")
                );

        // Gera objetivos somente se ainda estiverem vazios.
        gerarObjetivosSeNecessario(savedEntity, meeting);

        return repository.save(savedEntity);
    }

    @Transactional
    public void updateCurrent(Long currentId, Long newCurrentId) {
        MeetingMinutes newCurrentEntity = findById(newCurrentId);
        MeetingMinutes currentEntity = findById(currentId);

        if (currentEntity.getIsCurrent().equals(false)) {
            throw new IllegalStateException("A entidade atual informada não está marcada como atual.");
        }else if (currentEntity.equals(newCurrentEntity)) {
            return;
        }
        
        newCurrentEntity.setIsCurrent(true);
        currentEntity.setIsCurrent(false);

        repository.save(currentEntity);
        repository.save(newCurrentEntity);
    }

    @Transactional
    public MeetingMinutes findCurrentEntity(Long meetingId) {

        Optional<MeetingMinutes> currentEntity =
                repository.findCurrentByMeetingId(meetingId);

        // Se já existe uma ata, verifica se precisa gerar objetivos.
        if (currentEntity.isPresent()) {

            MeetingMinutes minutes = currentEntity.get();

            Meeting meeting = meetingRepository.findById(meetingId)
                    .orElseThrow(() ->
                            new EntityNotFoundException("Reunião não encontrada.")
                    );

            gerarObjetivosSeNecessario(minutes, meeting);

            return repository.save(minutes);
        }

        // Se não existe ata, cria uma inicial.
        return createInitialMinutes(meetingId);
    }

    private MeetingMinutes createInitialMinutes(Long meetingId) {

        Meeting meeting = meetingRepository.findById(meetingId)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Reunião não encontrada: " + meetingId
                        )
                );

        MeetingMinutes minutes = new MeetingMinutes(
                null,
                null,
                null,
                null,
                null,
                null,
                meeting,
                new ArrayList<>(),
                0,
                true,
                meeting.getUser(),
                LocalDateTime.now()
        );

        // Gera os objetivos antes de salvar a ata inicial.
        gerarObjetivosSeNecessario(minutes, meeting);

        return repository.save(minutes);
    }
}
