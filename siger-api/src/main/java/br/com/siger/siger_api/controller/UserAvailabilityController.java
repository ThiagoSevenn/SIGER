package br.com.siger.siger_api.controller;

import java.util.List;

import br.com.siger.siger_api.utils.SecurityUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import br.com.siger.siger_api.dto.availability.AvailabilityReplaceRequestDTO;
import br.com.siger.siger_api.dto.availability.AvailabilityResponseDTO;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.UserAvailabilityService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Disponibilidade")
@RestController
@RequestMapping("/availability")
public class UserAvailabilityController {

    @Autowired
    private UserAvailabilityService service;

    @GetMapping("/me")
    @Operation(description = "Lista a disponibilidade semanal do usuário logado")
    public ResponseEntity<List<AvailabilityResponseDTO>> me() {
        User current = SecurityUtils.currentUser();
        List<AvailabilityResponseDTO> response = service.findByUser(current.getId()).stream()
            .map(AvailabilityResponseDTO::fromEntity)
            .toList();
        return ResponseEntity.ok(response);
    }

    @PutMapping("/me")
    @Operation(description = "Substitui toda a disponibilidade semanal do usuário logado")
    public ResponseEntity<List<AvailabilityResponseDTO>> replaceMine(
            @Valid @RequestBody AvailabilityReplaceRequestDTO request) {
        User current = SecurityUtils.currentUser();
        List<AvailabilityResponseDTO> response = service.replaceForUser(current, request.blocks()).stream()
                .map(AvailabilityResponseDTO::fromEntity)
                .toList();
        return ResponseEntity.ok(response);
    }
}
