package com.smartrecruit.controller;

import com.smartrecruit.Donnees;
import com.smartrecruit.client.AiClient;
import com.smartrecruit.client.AiClient.AiException;
import com.smartrecruit.config.SecurityConfig;
import com.smartrecruit.entity.AiAnalyse;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.User;
import com.smartrecruit.repository.AiAnalyseRepository;
import com.smartrecruit.repository.OffreCompetenceRepository;
import com.smartrecruit.service.AnalyseService;
import com.smartrecruit.service.CandidatureService;
import com.smartrecruit.service.CvStorageService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMultipartHttpServletRequestBuilder;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// POST /api/v1/analyze : contrôleur et AnalyseService réels, seul l'appel à l'IA et à la base est simulé
@WebMvcTest(controllers = {AnalyseController.class, CandidatureController.class}, properties = {
        "app.jwt.secret=secret-de-test-uniquement-0123456789", "app.ai.model-version=v-test"})
@Import({SecurityConfig.class, AnalyseService.class})
class AnalyzeApiTest {

    private static final byte[] PDF = "%PDF-factice".getBytes();

    @Autowired MockMvc mvc;
    @MockBean AiClient aiClient;                       // ← l'IA simulée
    @MockBean CandidatureService candidatureService;
    @MockBean CvStorageService cvStorage;
    @MockBean OffreCompetenceRepository offreCompetenceRepository;
    @MockBean AiAnalyseRepository aiAnalyseRepository;

    private final User candidat = Donnees.candidat();
    private final Candidature candidature = Donnees.candidature(candidat, Donnees.offre(Donnees.recruteur()));

    @BeforeEach
    void preparer() {
        when(candidatureService.deposer(any(), eq(candidat.getId()))).thenReturn(candidature);
        when(cvStorage.lire(any())).thenReturn(PDF);
        when(offreCompetenceRepository.findByOffreAvecCompetences(any())).thenReturn(candidature.getOffre().getCompetences());
        when(aiAnalyseRepository.save(any())).thenAnswer(appel -> Donnees.avecId(appel.getArgument(0, AiAnalyse.class)));
    }

    private RequestPostProcessor connecte() {
        return jwt().jwt(j -> j.subject(candidat.getId().toString())).authorities(new SimpleGrantedAuthority("ROLE_CANDIDAT"));
    }

    private MockMultipartHttpServletRequestBuilder depot(String route) {
        return (MockMultipartHttpServletRequestBuilder) multipart(route)
                .file(new MockMultipartFile("cv", "cv.pdf", "application/pdf", PDF))
                .param("offreId", candidature.getOffre().getId().toString())
                .with(connecte());
    }

    private void iaRepond(Map<String, Object> resultat) {
        when(aiClient.predict(any(), any(), any(), any(), anyInt(), any())).thenReturn(resultat);
    }

    private void iaEchoue(HttpStatus status, String code) {
        when(aiClient.predict(any(), any(), any(), any(), anyInt(), any())).thenThrow(new AiException(status, code, "Erreur IA"));
    }

    private AiAnalyse analyseEnregistree() {
        ArgumentCaptor<AiAnalyse> capture = ArgumentCaptor.forClass(AiAnalyse.class);
        verify(aiAnalyseRepository).save(capture.capture());
        return capture.getValue();
    }

    @Test
    void analyseNominale201() throws Exception {
        iaRepond(Map.of("score_global", 98.0, "recommandation", "PRIORITAIRE", "version_modele", "mock-model-v1"));

        mvc.perform(depot("/api/v1/analyze"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.scoreGlobal").value(98.0))
                .andExpect(jsonPath("$.recommandation").value("PRIORITAIRE"))
                .andExpect(jsonPath("$.modelVersion").value("mock-model-v1"))
                .andExpect(jsonPath("$.latencyMs").isNumber());

        // Le mock a reçu le CV et les vrais critères de l'offre
        verify(aiClient).predict(PDF, "cv.pdf", List.of("Java"), List.of("Docker"), 2, candidature.getId().toString());
        assertThat(analyseEnregistree().getStatus()).isEqualTo("success");
    }

    @Test
    void sansCv422SansAppelerLIa() throws Exception {
        mvc.perform(multipart("/api/v1/analyze").param("offreId", candidature.getOffre().getId().toString()).with(connecte()))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.errorCode").value("VALIDATION_ECHOUEE"));
        verifyNoInteractions(aiClient);
    }

    @Test
    void offreIdMalForme422() throws Exception {
        mvc.perform(multipart("/api/v1/analyze").file(new MockMultipartFile("cv", PDF)).param("offreId", "abc").with(connecte()))
                .andExpect(status().isUnprocessableEntity());
        verifyNoInteractions(aiClient);
    }

    @ParameterizedTest(name = "{1} -> {0}")
    @CsvSource({"422,CV_NON_LISIBLE", "502,AI_REPONSE_INVALIDE", "503,AI_INDISPONIBLE", "504,AI_TIMEOUT"})
    void echecDeLIaTraduitEtEnregistre(int code, String errorCode) throws Exception {
        iaEchoue(HttpStatus.valueOf(code), errorCode);

        mvc.perform(depot("/api/v1/analyze"))
                .andExpect(status().is(code))
                .andExpect(jsonPath("$.errorCode").value(errorCode));

        assertThat(analyseEnregistree().getStatus()).isEqualTo("failed");
    }

    @Test
    void candidatureAccepteeMemeSiLIaEchoue() throws Exception {
        iaEchoue(HttpStatus.SERVICE_UNAVAILABLE, "AI_INDISPONIBLE");

        mvc.perform(depot("/api/v1/candidatures"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statut").value("EN_ATTENTE"));

        assertThat(analyseEnregistree().getErrorCode()).isEqualTo("AI_INDISPONIBLE");
    }
}
