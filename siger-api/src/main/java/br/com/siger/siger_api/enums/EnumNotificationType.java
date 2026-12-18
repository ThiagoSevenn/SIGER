package br.com.siger.siger_api.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum EnumNotificationType {
    MEETING_REMINDER("Lembrete de reunião"),
    MEETING_INVITE("Convite de reunião"),
    MEETING_CANCELLED("Cancelamento de reunião"),
    TASK_ASSIGNED("Atribuição de tarefa"),
    ORGANIZER_NO_CONFIRMATION("Nenhuma confirmação de presença");

    private String description;
}
