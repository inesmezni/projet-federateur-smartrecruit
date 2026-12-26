package com.smartrecruit.service;

import com.smartrecruit.dto.AuthResponse;
import com.smartrecruit.dto.LoginRequest;
import com.smartrecruit.dto.RegisterRequest;
import com.smartrecruit.dto.UserResponse;
import com.smartrecruit.entity.User;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final long expirationMs;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtEncoder jwtEncoder,
                       @Value("${app.jwt.expiration-ms}") long expirationMs) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.expirationMs = expirationMs;
    }

    // Toujours CANDIDAT : le compte recruteur est créé par le script d'initialisation
    public AuthResponse inscrire(RegisterRequest req) {
        String email = normaliser(req.email());
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new BusinessException(HttpStatus.CONFLICT, "EMAIL_DEJA_UTILISE", "Cet e-mail est déjà utilisé");
        }
        User user = new User(email, passwordEncoder.encode(req.motDePasse()), req.nom().trim(), req.prenom().trim(), "CANDIDAT");
        return reponse(userRepository.save(user));
    }

    // Même message si l'e-mail est inconnu ou le mot de passe faux
    public AuthResponse connecter(LoginRequest req) {
        return userRepository.findByEmailIgnoreCase(normaliser(req.email()))
                .filter(u -> passwordEncoder.matches(req.motDePasse(), u.getHashedPassword()))
                .map(this::reponse)
                .orElseThrow(() -> new BusinessException(HttpStatus.UNAUTHORIZED, "IDENTIFIANTS_INVALIDES",
                        "E-mail ou mot de passe incorrect"));
    }

    public UserResponse profil(UUID userId) {
        return UserResponse.from(charger(userId));
    }

    // Utilisateur du token : 401 si le compte a été supprimé entre-temps
    public User charger(UUID userId) {
        return userRepository.findById(userId).orElseThrow(() ->
                new BusinessException(HttpStatus.UNAUTHORIZED, "NON_AUTHENTIFIE", "Ce compte n'existe plus"));
    }

    private AuthResponse reponse(User user) {
        Instant maintenant = Instant.now();
        Instant expiration = maintenant.plusMillis(expirationMs);
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(user.getId().toString())
                .claim("role", user.getRole())
                .issuedAt(maintenant)
                .expiresAt(expiration)
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new AuthResponse(token, expiration, UserResponse.from(user));
    }

    private static String normaliser(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
