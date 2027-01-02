package com.smartrecruit.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.smartrecruit.dto.ApiError;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

// Authentification sans session : chaque requête porte un JWT, le rôle décide des routes accessibles
@Configuration
public class SecurityConfig {

    private static final String CANDIDAT = "CANDIDAT";
    private static final String RECRUTEUR = "RECRUTEUR";

    private final ObjectMapper objectMapper;
    private final SecretKey cle;

    public SecurityConfig(ObjectMapper objectMapper, @Value("${app.jwt.secret}") String secret) {
        byte[] octets = secret.getBytes(StandardCharsets.UTF_8);
        if (octets.length < 32) {
            throw new IllegalStateException("JWT_SECRET doit contenir au moins 32 caractères");
        }
        this.objectMapper = objectMapper;
        this.cle = new SecretKeySpec(octets, "HmacSHA256");
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        AuthenticationEntryPoint nonAuthentifie = (req, res, ex) ->
                erreur(req, res, HttpStatus.UNAUTHORIZED, "NON_AUTHENTIFIE", "Connexion requise ou session expirée");

        return http
                .csrf(AbstractHttpConfigurer::disable)   // pas de cookie de session
                .cors(Customizer.withDefaults())         // règles de WebConfig
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(a -> a
                        .requestMatchers("/docs", "/swagger-ui/**", "/v3/api-docs/**", "/error").permitAll()
                        // Supervision : non exposée par Nginx, accessible dans le cluster seulement
                        .requestMatchers("/actuator/health", "/actuator/prometheus").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
                        // Offres : lecture publique, gestion réservée au recruteur
                        .requestMatchers("/api/v1/offres/mes").hasRole(RECRUTEUR)
                        .requestMatchers(HttpMethod.GET, "/api/v1/offres", "/api/v1/offres/*").permitAll()
                        .requestMatchers("/api/v1/offres/**").hasRole(RECRUTEUR)
                        // Candidat
                        .requestMatchers(HttpMethod.POST, "/api/v1/analyze", "/api/v1/candidatures").hasRole(CANDIDAT)
                        .requestMatchers("/api/v1/candidatures/mes").hasRole(CANDIDAT)
                        // Recruteur
                        .requestMatchers("/api/v1/analyses/**", "/api/v1/candidatures/*/analyses",
                                "/api/v1/candidatures/*/statut").hasRole(RECRUTEUR)
                        .anyRequest().authenticated())
                .oauth2ResourceServer(o -> o
                        .jwt(j -> j.jwtAuthenticationConverter(convertisseurRole()))
                        .authenticationEntryPoint(nonAuthentifie))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint(nonAuthentifie)
                        .accessDeniedHandler((req, res, ex) ->
                                erreur(req, res, HttpStatus.FORBIDDEN, "ACCES_INTERDIT", "Votre rôle ne permet pas cette action")))
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public JwtEncoder jwtEncoder() {
        return new NimbusJwtEncoder(new ImmutableSecret<>(cle));
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withSecretKey(cle).macAlgorithm(MacAlgorithm.HS256).build();
    }

    // Le claim "role" du token devient ROLE_CANDIDAT ou ROLE_RECRUTEUR
    private static JwtAuthenticationConverter convertisseurRole() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("role");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter convertisseur = new JwtAuthenticationConverter();
        convertisseur.setJwtGrantedAuthoritiesConverter(roles);
        return convertisseur;
    }

    private void erreur(HttpServletRequest req, HttpServletResponse res, HttpStatus status, String code, String message)
            throws IOException {
        res.setStatus(status.value());
        res.setContentType(MediaType.APPLICATION_JSON_VALUE);
        res.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(res.getWriter(), ApiError.of(status, code, message, null, req.getRequestURI()));
    }
}
