package br.com.siger.siger_api.service;

import br.com.siger.siger_api.enums.EnumUserStatus;
import br.com.siger.siger_api.enums.EnumUserType;
import br.com.siger.siger_api.exceptions.UserTypeException;
import br.com.siger.siger_api.filter.UserFilter;
import br.com.siger.siger_api.global.service.GenericBaseService;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.UserRepository;

import java.time.LocalDateTime;

import org.springframework.beans.BeanUtils;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService extends GenericBaseService<UserRepository, User, Long> {

    private final PasswordEncoder passwordEncoder;

    public UserService(PasswordEncoder passwordEncoder){
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    @Override
    public User create(User user){
        String encriptedPassword = passwordEncoder.encode(user.getPassword());
        user.setPassword(encriptedPassword);
        user.setStatus(EnumUserStatus.ATIVO);

        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        String createdBy;
        if (authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken)) {
            User requester = (User) authentication.getPrincipal();
            createdBy = requester.getEmail();
        } else {
            createdBy = user.getEmail();
        }

        if (user.getType() == EnumUserType.ADMIN) {
            throw new UserTypeException("The user type cannot be set to ADMIN");
        }
        String[] cpfVector = user.getCpf().split("[.\\-]");
        StringBuilder cpf = new StringBuilder();
        for (String sequence : cpfVector) {
            cpf.append(sequence);
        }

        user.setCpf(cpf.toString());
        user.setCreatedBy(createdBy);
        user.setUpdatedBy(createdBy);
        user.setCreatedAt(LocalDateTime.now());
        user.setUpdatedAt(LocalDateTime.now());
        return repository.save(user);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public User update(Long id, User entity) {
        User existing = findById(id);

        // Preserva campos imutáveis que o frontend não envia
        entity.setPassword(existing.getPassword());
        entity.setCreatedAt(existing.getCreatedAt());
        entity.setCreatedBy(existing.getCreatedBy());
        entity.setLastLogin(existing.getLastLogin());

        // Atualiza campos de auditoria
        entity.setUpdatedAt(LocalDateTime.now());
        User requester = (User) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
        entity.setUpdatedBy(requester.getEmail());

        BeanUtils.copyProperties(entity, existing, "id");
        return repository.save(existing);
    }

    public void updateLastLogin(User user) {
        user.setLastLogin(LocalDateTime.now());
        repository.save(user);
    }

    public Page<User> search(UserFilter filter, Pageable pageable) {
        return repository.search(filter, pageable);
    }

}
