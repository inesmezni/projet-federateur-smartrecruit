package com.smartrecruit.controller;

import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.dto.AnalyseResponse;
import com.smartrecruit.service.AnalyseService;
import com.smartrecruit.service.CandidatureService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@Tag(name = "Analyse IA", description = "Analyse d'un CV par le micro-service IA et historique des résultats")
@RestController
@RequestMapping("/api/v1")
public class AnalyseController {

    private final AnalyseService analyseService;
    private final CandidatureService candidatureService;

    public AnalyseController(AnalyseService analyseService, CandidatureService candidatureService) {
        this.analyseService = analyseService;
        this.candidatureService = candidatureService;
    }

    @Operation(summary = "Postuler et recevoir le résultat complet de l'IA (candidat)",
            description = "Même dépôt que POST /candidatures, mais renvoie l'analyse, ou l'erreur de l'IA (422, 503, 504). "
                    + "Dans les deux cas la candidature est conservée.")
    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AnalyseResponse analyser(@Valid @ModelAttribute AnalyseRequest request, @AuthenticationPrincipal Jwt jwt) {
        return analyseService.analyser(candidatureService.deposer(request, id(jwt)));
    }

    @Operation(summary = "Consulter une analyse (recruteur)")
    @GetMapping("/analyses/{id}")
    public AnalyseResponse trouver(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return analyseService.trouver(id, id(jwt));
    }

    @Operation(summary = "Historique des analyses d'une candidature (recruteur)", description = "De la plus récente à la plus ancienne.")
    @GetMapping("/candidatures/{id}/analyses")
    public List<AnalyseResponse> historique(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return analyseService.historique(id, id(jwt));
    }

    @Operation(summary = "Relancer l'analyse (recruteur)", description = "Réutilise le CV déjà stocké, par exemple après une panne de l'IA.")
    @PostMapping("/candidatures/{id}/analyses")
    @ResponseStatus(HttpStatus.CREATED)
    public AnalyseResponse relancer(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        return analyseService.relancer(id, id(jwt));
    }

    private static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
