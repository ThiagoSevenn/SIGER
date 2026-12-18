package br.com.siger.siger_api.controller;

import br.com.siger.siger_api.dto.user.UserResponseDTO;
import br.com.siger.siger_api.dto.user.UserSelfUpdateDTO;
import br.com.siger.siger_api.filter.UserFilter;
import br.com.siger.siger_api.global.controller.GenericBaseController;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

@Tag(name = "Usuário")
@RestController
@RequestMapping("/user")
public class UserController extends GenericBaseController<UserService, User, Long> {

    @GetMapping("/me")
    @Operation(description = "Buscar dados do usuário logado")
    public ResponseEntity<UserResponseDTO> getMe() {
        User currentUser = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        return ResponseEntity.ok(UserResponseDTO.fromUser(currentUser));
    }

    @PutMapping("/me")
    @Operation(description = "Atualizar dados do usuário logado")
    public ResponseEntity<UserResponseDTO> updateMe(@RequestBody UserSelfUpdateDTO dto) {
        User currentUser = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        currentUser.setName(dto.name());
        currentUser.setPhone(dto.phone());
        currentUser.setUpdatedAt(LocalDateTime.now());
        currentUser.setUpdatedBy(currentUser.getEmail());
        User updated = service.update(currentUser.getId(), currentUser);
        return ResponseEntity.ok(UserResponseDTO.fromUser(updated));
    }
    @GetMapping("/search")
    @Operation(description = "Pesquisa por filtro, recebe page, size e campos da entidade filtro por parametros")
    public Page<User> search(UserFilter filter, Pageable pageable) {
        return service.search(filter, pageable);
    }
    
}
