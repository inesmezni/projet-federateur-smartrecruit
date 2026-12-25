package com.smartrecruit.controller;

import com.smartrecruit.dto.AuthResponse;
import com.smartrecruit.dto.LoginRequest;
import com.smartrecruit.dto.RegisterRequest;
import com.smartrecruit.dto.UserResponse;
import com.smartrecruit.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@Tag(name = "Authentification", description = "Inscription, connexion et profil")
@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @Operation(summary = "Créer un compte candidat", description = "409 si l'e-mail est déjà utilisé.")
    @SecurityRequirements
    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse inscrire(@Valid @RequestBody RegisterRequest request) {
        return authService.inscrire(request);
    }

    @Operation(summary = "Se connecter", description = "Renvoie un JWT à copier dans le bouton Authorize. 401 si les identifiants sont faux.")
    @SecurityRequirements
    @PostMapping("/login")
    public AuthResponse connecter(@Valid @RequestBody LoginRequest request) {
        return authService.connecter(request);
    }

    @Operation(summary = "Mon profil")
    @GetMapping("/me")
    public UserResponse profil(@AuthenticationPrincipal Jwt jwt) {
        return authService.profil(UUID.fromString(jwt.getSubject()));
    }
}
