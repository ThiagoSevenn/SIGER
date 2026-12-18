package br.com.siger.siger_api.controller;

import java.util.List;

import br.com.siger.siger_api.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import br.com.siger.siger_api.dto.notification.NotificationPreferenceResponseDTO;
import br.com.siger.siger_api.dto.notification.NotificationPreferenceUpdateRequestDTO;
import br.com.siger.siger_api.dto.notification.NotificationResponseDTO;
import br.com.siger.siger_api.dto.notification.UnreadCountDTO;
import br.com.siger.siger_api.service.NotificationPreferenceService;
import br.com.siger.siger_api.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Notificação")
@RestController
@RequestMapping("/notification")
public class NotificationController {

    @Autowired
    private NotificationService service;

    @Autowired
    private NotificationPreferenceService preferenceService;

    @GetMapping
    @Operation(description = "Lista as últimas 30 notificações do usuário logado")
    public ResponseEntity<List<NotificationResponseDTO>> findMine() {
        List<NotificationResponseDTO> response = service.findByUser(SecurityUtils.currentUser()).stream()
                .map(NotificationResponseDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }

    @GetMapping("/unread-count")
    @Operation(description = "Quantidade de notificações não lidas do usuário logado")
    public ResponseEntity<UnreadCountDTO> unreadCount() {
        return ResponseEntity.ok(new UnreadCountDTO(service.countUnread(SecurityUtils.currentUser())));
    }

    @PatchMapping("/{id:[0-9]+}/read")
    @Operation(description = "Marca uma notificação do usuário logado como lida")
    public ResponseEntity<NotificationResponseDTO> markAsRead(@PathVariable Long id) {
        return ResponseEntity.ok(NotificationResponseDTO.fromEntity(service.markAsRead(id,SecurityUtils.currentUser())));
    }

    @PatchMapping("/read-all")
    @Operation(description = "Marca todas as notificações do usuário logado como lidas")
    public ResponseEntity<Void> markAllAsRead() {
        service.markAllAsRead(SecurityUtils.currentUser());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/preferences")
    @Operation(description = "Lista as preferências de e-mail por tipo de notificação do usuário logado")
    public ResponseEntity<List<NotificationPreferenceResponseDTO>> findMyPreferences() {
        List<NotificationPreferenceResponseDTO> response = preferenceService.findForUser(SecurityUtils.currentUser()).stream()
                .map(NotificationPreferenceResponseDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/preferences")
    @Operation(description = "Atualiza as preferências de e-mail do usuário logado (apenas os tipos enviados)")
    public ResponseEntity<List<NotificationPreferenceResponseDTO>> updateMyPreferences(
            @Valid @RequestBody NotificationPreferenceUpdateRequestDTO request) {
        List<NotificationPreferenceResponseDTO> response = preferenceService
                .updateForUser(SecurityUtils.currentUser(), request.preferences()).stream()
                .map(NotificationPreferenceResponseDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }
}
