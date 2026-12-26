package com.smartrecruit;

import com.smartrecruit.config.SecurityConfig;
import com.smartrecruit.controller.AuthController;
import com.smartrecruit.controller.CandidatureController;
import com.smartrecruit.controller.OffreController;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.service.AnalyseService;
import com.smartrecruit.service.AuthService;
import com.smartrecruit.service.CandidatureService;
import com.smartrecruit.service.OffreService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Droits d'accès et validation, sans base de données ni service IA
@WebMvcTest(controllers = {AuthController.class, OffreController.class, CandidatureController.class},
        properties = "app.jwt.secret=secret-de-test-uniquement-0123456789")
@Import(SecurityConfig.class)
class SecuriteApiTest {

    private static final UUID USER = UUID.randomUUID();
    private static final String OFFRE = """
            {"titre": "Développeur Java", "experienceMin": 2, "competencesRequises": ["Java"]}""";

    @Autowired MockMvc mvc;
    @Autowired JwtEncoder encoder;
    @MockBean AuthService authService;
    @MockBean OffreService offreService;
    @MockBean CandidatureService candidatureService;
    @MockBean AnalyseService analyseService;

    private String bearer(String role, Instant expiration) {
        JwtClaimsSet claims = JwtClaimsSet.builder().subject(USER.toString()).claim("role", role)
                .issuedAt(expiration.minusSeconds(3600)).expiresAt(expiration).build();
        return "Bearer " + encoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    private String bearer(String role) {
        return bearer(role, Instant.now().plusSeconds(600));
    }

    @Test
    void listeDesOffresPublique() throws Exception {
        mvc.perform(get("/api/v1/offres")).andExpect(status().isOk());
    }

    @Test
    void sansToken401() throws Exception {
        mvc.perform(get("/api/v1/candidatures/mes")).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("NON_AUTHENTIFIE"));
    }

    @Test
    void tokenExpire401() throws Exception {
        mvc.perform(get("/api/v1/candidatures/mes")
                        .header("Authorization", bearer("CANDIDAT", Instant.now().minusSeconds(300))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void candidatNePeutPasCreerOffre403() throws Exception {
        mvc.perform(post("/api/v1/offres").header("Authorization", bearer("CANDIDAT"))
                        .contentType(MediaType.APPLICATION_JSON).content(OFFRE))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.errorCode").value("ACCES_INTERDIT"));
    }

    @Test
    void candidatNeVoitPasLeClassement403() throws Exception {
        mvc.perform(get("/api/v1/offres/{id}/classement", UUID.randomUUID()).header("Authorization", bearer("CANDIDAT")))
                .andExpect(status().isForbidden());
    }

    @Test
    void recruteurIdentifieParSonToken() throws Exception {
        mvc.perform(get("/api/v1/offres/mes").header("Authorization", bearer("RECRUTEUR"))).andExpect(status().isOk());
        verify(offreService).mesOffres(eq(USER));
    }

    @Test
    void offreSansCompetenceRequise422() throws Exception {
        mvc.perform(post("/api/v1/offres").header("Authorization", bearer("RECRUTEUR"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(OFFRE.replace("[\"Java\"]", "[]")))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.details.competencesRequises").exists());
    }

    @Test
    void mauvaisMotDePasse401() throws Exception {
        when(authService.connecter(any())).thenThrow(
                new BusinessException(HttpStatus.UNAUTHORIZED, "IDENTIFIANTS_INVALIDES", "E-mail ou mot de passe incorrect"));
        mvc.perform(post("/api/v1/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"a@b.tn\", \"motDePasse\": \"faux\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.errorCode").value("IDENTIFIANTS_INVALIDES"));
    }
}
