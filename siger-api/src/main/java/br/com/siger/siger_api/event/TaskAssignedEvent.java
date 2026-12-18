package br.com.siger.siger_api.event;

/**
 * Publicado por {@code TaskService} quando uma tarefa é criada com responsável ou tem o responsável trocado.
 * Carrega apenas IDs: o listener recarrega as entidades do banco depois do commit.
 *
 * @param assignedByUserId usuário logado que fez a atribuição (auto-atribuição não notifica)
 */
public record TaskAssignedEvent(Long taskId, Long assigneeId, Long assignedByUserId) {
}
