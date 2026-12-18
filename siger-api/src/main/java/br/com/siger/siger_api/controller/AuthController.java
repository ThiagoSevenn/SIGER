package br.com.siger.siger_api.controller;

import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.com.siger.siger_api.dto.auth.ForgotPasswordDTO;
import br.com.siger.siger_api.dto.auth.RefreshRequestDTO;
import br.com.siger.siger_api.dto.auth.ResetPasswordDTO;
import br.com.siger.siger_api.dto.user.AuthDTO;
import br.com.siger.siger_api.dto.user.LoginResponseDTO;
import br.com.siger.siger_api.model.User;
import br.com.siger.siger_api.service.PasswordResetService;
import br.com.siger.siger_api.service.RefreshTokenService;
import br.com.siger.siger_api.service.TokenService;
import br.com.siger.siger_api.service.UserService;
import jakarta.validation.Valid;

@Tag(name = "Autenticação")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Autowired
    private AuthenticationManager authenticationManager;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private PasswordResetService passwordResetService;

    @Autowired
    private UserService userService;

    @Autowired
    private RefreshTokenService refreshTokenService;

    @PostMapping("/login")
    public ResponseEntity<LoginResponseDTO> login(@RequestBody @Valid AuthDTO data) {
        var emailPassword = new UsernamePasswordAuthenticationToken(data.email(), data.password());
        var auth = this.authenticationManager.authenticate(emailPassword);
        var user = (User) auth.getPrincipal();
        userService.updateLastLogin(user);
        var accessToken = tokenService.generateAccessToken(user);
        var refreshToken = refreshTokenService.create(user);
        return ResponseEntity.ok(new LoginResponseDTO(accessToken, refreshToken));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponseDTO> refresh(@RequestBody @Valid RefreshRequestDTO data) {
        var user = refreshTokenService.validate(data.refreshToken());
        // Rotação: revoga o token antigo e emite um novo par
        refreshTokenService.revoke(data.refreshToken());
        var newAccessToken = tokenService.generateAccessToken(user);
        var newRefreshToken = refreshTokenService.create(user);
        return ResponseEntity.ok(new LoginResponseDTO(newAccessToken, newRefreshToken));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody @Valid RefreshRequestDTO data) {
        refreshTokenService.revoke(data.refreshToken());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/forgot-password")
    public ResponseEntity<String> forgotPassword(@RequestBody @Valid ForgotPasswordDTO data) {
        passwordResetService.sendResetEmail(data.email());
        return ResponseEntity.ok("Se o e-mail estiver cadastrado, você receberá as instruções em breve.");
    }

    @PostMapping("/reset-password")
    public ResponseEntity<String> resetPassword(@RequestBody @Valid ResetPasswordDTO data) {
        passwordResetService.resetPassword(data.token(), data.newPassword());
        return ResponseEntity.ok("Senha redefinida com sucesso.");
    }

}
