package br.com.siger.siger_api.dto.availability;

import java.time.DayOfWeek;
import java.time.LocalTime;

import jakarta.validation.constraints.NotNull;

public record AvailabilityBlockDTO(
    @NotNull(message = "O dia da semana é obrigatório") DayOfWeek dayOfWeek,
    @NotNull(message = "O horário de início é obrigatório") LocalTime startTime,
    @NotNull(message = "O horário de término é obrigatório") LocalTime endTime
) {}
