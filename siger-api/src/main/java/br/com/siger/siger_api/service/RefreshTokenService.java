package br.com.siger.siger_api.service;

import java.time.LocalDateTime;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import br.com.siger.siger_api.model.RefreshToken;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.repository.RefreshTokenRepository;

@Service
public class RefreshTokenService {

    @Value("${spring.security.token.refresh-token-expiration}")
    private long refreshTokenExpirationSeconds;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    /**
     * Cria e persiste um novo refresh token para o usuário informado.
     *
     * @param user usuário autenticado
     * @return string UUID do refresh token gerado
     */
    @Transactional
    public String create(User user) {
        RefreshToken refreshToken = RefreshToken.builder()
                .token(UUID.randomUUID().toString())
                .user(user)
                .expiresAt(LocalDateTime.now().plusSeconds(refreshTokenExpirationSeconds))
                .revoked(false)
                .build();

        return refreshTokenRepository.save(refreshToken).getToken();
    }

    /**
     * Valida o refresh token: verifica existência, expiração e se não foi revogado.
     *
     * @param token string do refresh token
     * @return usuário dono do token
     * @throws ResponseStatusException 401 se inválido, expirado ou revogado
     */
    public User validate(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido."));

        if (refreshToken.isRevoked()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token revogado.");
        }

        if (refreshToken.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token expirado.");
        }

        return refreshToken.getUser();
    }

    /**
     * Revoga um refresh token específico (usado no logout ou na rotação).
     *
     * @param token string do refresh token a ser revogado
     */
    @Transactional
    public void revoke(String token) {
        RefreshToken refreshToken = refreshTokenRepository.findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Refresh token inválido."));

        refreshToken.setRevoked(true);
        refreshTokenRepository.save(refreshToken);
    }

    /**
     * Revoga todos os refresh tokens do usuário (usado em cenários de segurança).
     *
     * @param user usuário cujos tokens devem ser revogados
     */
    @Transactional
    public void revokeAllByUser(User user) {
        refreshTokenRepository.findAllByUserId(user.getId())
                .forEach(rt -> {
                    rt.setRevoked(true);
                    refreshTokenRepository.save(rt);
                });
    }

}
