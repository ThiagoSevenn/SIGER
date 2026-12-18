package br.com.siger.siger_api.dto.user;

import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.model.User;

import java.time.LocalDateTime;

public record UserResponseDTO(
        Long id,
        String name,
        String email,
        String cpf,
        String phone,
        EnumUserStatus status,
        EnumUserType type,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        LocalDateTime lastLogin
) {
    public static UserResponseDTO fromUser(User user) {
        return new UserResponseDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getCpf(),
                user.getPhone(),
                user.getStatus(),
                user.getType(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getLastLogin()
        );
    }
}
