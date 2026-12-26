package com.smartrecruit.service;

import com.smartrecruit.Donnees;
import com.smartrecruit.config.SecurityConfig;
import com.smartrecruit.dto.AuthResponse;
import com.smartrecruit.dto.LoginRequest;
import com.smartrecruit.dto.RegisterRequest;
import com.smartrecruit.entity.User;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AuthServiceTest {

    private final UserRepository users = mock(UserRepository.class);
    private final SecurityConfig securite = new SecurityConfig(new ObjectMapper(), "secret-de-test-uniquement-0123456789");
    private final PasswordEncoder encodeur = securite.passwordEncoder();
    private final AuthService service = new AuthService(users, encodeur, securite.jwtEncoder(), 60_000);

    @Test
    void inscriptionCreeUnCandidatAvecMotDePasseHache() {
        when(users.save(any())).thenAnswer(appel -> Donnees.avecId(appel.getArgument(0, User.class)));

        AuthResponse reponse = service.inscrire(new RegisterRequest(" Mansouri ", "Leila", " Leila@Mail.com ", "Password123!"));

        assertThat(reponse.utilisateur().role()).isEqualTo("CANDIDAT");
        assertThat(reponse.utilisateur().email()).isEqualTo("leila@mail.com");
        Jwt token = securite.jwtDecoder().decode(reponse.token());
        assertThat(token.getSubject()).isEqualTo(reponse.utilisateur().id().toString());
        assertThat(token.getClaimAsString("role")).isEqualTo("CANDIDAT");
    }

    @Test
    void emailDejaUtilise() {
        when(users.existsByEmailIgnoreCase("leila@mail.com")).thenReturn(true);
        assertThatThrownBy(() -> service.inscrire(new RegisterRequest("M", "L", "leila@mail.com", "Password123!")))
                .isInstanceOf(BusinessException.class).hasFieldOrPropertyWithValue("errorCode", "EMAIL_DEJA_UTILISE");
    }

    @Test
    void connexion() {
        User user = Donnees.avecId(new User("a@b.tn", encodeur.encode("Password123!"), "Kacem", "Amine", "CANDIDAT"));
        when(users.findByEmailIgnoreCase("a@b.tn")).thenReturn(Optional.of(user));

        assertThat(service.connecter(new LoginRequest("A@b.tn", "Password123!")).token()).isNotBlank();
        assertThatThrownBy(() -> service.connecter(new LoginRequest("a@b.tn", "faux")))
                .hasFieldOrPropertyWithValue("errorCode", "IDENTIFIANTS_INVALIDES");
    }

    @Test
    void compteSupprime() {
        assertThatThrownBy(() -> service.profil(UUID.randomUUID())).hasFieldOrPropertyWithValue("errorCode", "NON_AUTHENTIFIE");
    }
}
