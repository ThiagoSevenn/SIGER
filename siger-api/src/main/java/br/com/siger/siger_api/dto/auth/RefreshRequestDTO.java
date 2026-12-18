package br.com.siger.siger_api.dto.auth;

import jakarta.validation.constraints.NotBlank;

public record RefreshRequestDTO(
        @NotBlank(message = "O refresh token é obrigatório.")
        String refreshToken
) {
}
