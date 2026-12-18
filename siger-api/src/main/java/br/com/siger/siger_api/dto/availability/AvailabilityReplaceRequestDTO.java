package br.com.siger.siger_api.dto.availability;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record AvailabilityReplaceRequestDTO(
    @NotEmpty(message = "Informe ao menos um bloco de disponibilidade")
    @Valid
    List<AvailabilityBlockDTO> blocks
) {}
