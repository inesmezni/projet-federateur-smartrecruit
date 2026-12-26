package com.smartrecruit.controller;

import com.smartrecruit.client.AiClient.AiException;
import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.dto.CandidatureResponse;
import com.smartrecruit.dto.StatutRequest;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.service.AnalyseService;
import com.smartrecruit.service.CandidatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Candidatures", description = "Dépôt du CV, suivi et décision du recruteur")
@RestController
@RequestMapping("/api/v1/candidatures")
public class CandidatureController {

    private static final Logger log = LoggerFactory.getLogger(CandidatureController.class);

    private final CandidatureService candidatureService;
    private final AnalyseService analyseService;

    public CandidatureController(CandidatureService candidatureService, AnalyseService analyseService) {
        this.candidatureService = candidatureService;
        this.analyseService = analyseService;
    }

    @Operation(summary = "Postuler avec un CV PDF (candidat)",
            description = "Le CV est analysé automatiquement. Si l'IA échoue, la candidature est quand même acceptée "
                    + "et le recruteur peut relancer l'analyse. 409 si le candidat a déjà postulé.")
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public CandidatureResponse postuler(@Valid @ModelAttribute AnalyseRequest request, @AuthenticationPrincipal Jwt jwt) {
        Candidature candidature = candidatureService.deposer(request, id(jwt));
        try {
            analyseService.analyser(candidature);
        } catch (AiException ex) {
            // L'échec est déjà enregistré dans ai_analyses et visible dans le classement
            log.warn("Analyse en échec pour la candidature {} : {}", candidature.getId(), ex.getErrorCode());
        }
        return CandidatureResponse.from(candidature);
    }

    @Operation(summary = "Mes candidatures (candidat)")
    @GetMapping("/mes")
    public List<CandidatureResponse> mesCandidatures(@AuthenticationPrincipal Jwt jwt) {
        return candidatureService.mesCandidatures(id(jwt));
    }

    @Operation(summary = "Changer le statut (recruteur)", description = "EN_ATTENTE, SHORTLIST ou REFUSE.")
    @PatchMapping("/{id}/statut")
    public CandidatureResponse changerStatut(@PathVariable UUID id, @Valid @RequestBody StatutRequest request,
                                             @AuthenticationPrincipal Jwt jwt) {
        return candidatureService.changerStatut(id, request.statut(), id(jwt));
    }

    @Operation(summary = "Ouvrir le CV PDF", description = "Recruteur de l'offre ou candidat concerné.")
    @GetMapping(value = "/{id}/cv", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> cv(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"cv.pdf\"")
                .body(candidatureService.lireCv(id, id(jwt)));
    }

    private static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
