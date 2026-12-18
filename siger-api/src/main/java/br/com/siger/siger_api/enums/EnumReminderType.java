package br.com.siger.siger_api.enums;

import java.time.Duration;

import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public enum EnumReminderType {
    H24("24 horas", Duration.ofHours(24)),
    H1("1 hora", Duration.ofHours(1));

    private String description;
    private Duration lead;
}
