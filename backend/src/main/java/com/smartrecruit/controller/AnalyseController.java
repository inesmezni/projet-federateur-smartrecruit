package com.smartrecruit.controller;

import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.dto.AnalyseResponse;
import com.smartrecruit.dto.ApiError;
import com.smartrecruit.service.AnalyseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Analyse IA", description = "Analyse d'un CV par le micro-service IA et historique des résultats")
@RestController
@RequestMapping("/api/v1")
public class AnalyseController {

    private final AnalyseService analyseService;

    public AnalyseController(AnalyseService analyseService) {
        this.analyseService = analyseService;
    }

    @Operation(summary = "Analyser un CV pour une offre",
            description = "Enregistre la candidature, envoie le CV au micro-service IA (FastAPI) et persiste le résultat dans ai_analyses.")
    @ApiResponse(responseCode = "201", description = "Analyse réalisée et enregistrée")
    @ApiResponse(responseCode = "404", description = "Candidat ou offre introuvable", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "Données invalides ou CV non lisible", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "503", description = "Service IA injoignable", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "504", description = "Service IA trop lent (timeout 8 s)", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping(value = "/analyze", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<AnalyseResponse> analyser(@Valid @ModelAttribute AnalyseRequest request) {
        AnalyseResponse analyse = analyseService.analyser(request);
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/api/v1/analyses/{id}").buildAndExpand(analyse.id()).toUri();
        return ResponseEntity.created(location).body(analyse);
    }

    @Operation(summary = "Consulter une analyse", description = "Résultat complet d'une analyse IA enregistrée.")
    @ApiResponse(responseCode = "200", description = "Analyse trouvée")
    @ApiResponse(responseCode = "404", description = "Analyse introuvable", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/analyses/{id}")
    public AnalyseResponse trouver(@PathVariable UUID id) {
        return analyseService.trouver(id);
    }

    @Operation(summary = "Historique des analyses d'une candidature", description = "De la plus récente à la plus ancienne.")
    @GetMapping("/candidatures/{id}/analyses")
    public List<AnalyseResponse> historique(@PathVariable UUID id) {
        return analyseService.historique(id);
    }
}
