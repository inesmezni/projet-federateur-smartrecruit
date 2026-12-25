package com.smartrecruit.controller;

import com.smartrecruit.dto.ApiError;
import com.smartrecruit.dto.ClassementResponse;
import com.smartrecruit.dto.OffreRequest;
import com.smartrecruit.dto.OffreResponse;
import com.smartrecruit.service.OffreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Offres", description = "Gestion des offres d'emploi")
@RestController
@RequestMapping("/api/v1/offres")
public class OffreController {

    private final OffreService offreService;

    public OffreController(OffreService offreService) {
        this.offreService = offreService;
    }

    @Operation(summary = "Lister les offres", description = "Toutes les offres, de la plus récente à la plus ancienne.")
    @GetMapping
    public List<OffreResponse> lister() {
        return offreService.lister();
    }

    @Operation(summary = "Consulter une offre")
    @ApiResponse(responseCode = "200", description = "Offre trouvée")
    @ApiResponse(responseCode = "404", description = "Offre introuvable", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @GetMapping("/{id}")
    public OffreResponse trouver(@PathVariable UUID id) {
        return offreService.trouver(id);
    }

    @Operation(summary = "Créer une offre", description = "Publie une offre avec ses compétences requises et souhaitées.")
    @ApiResponse(responseCode = "201", description = "Offre créée")
    @ApiResponse(responseCode = "404", description = "Recruteur introuvable", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "422", description = "Données invalides", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @PostMapping
    public ResponseEntity<OffreResponse> creer(@Valid @RequestBody OffreRequest request) {
        OffreResponse offre = offreService.creer(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(offre.id()).toUri();
        return ResponseEntity.created(location).body(offre);
    }

    @Operation(summary = "Classement des candidats", description = "Candidats d'une offre triés par score IA décroissant.")
    @GetMapping("/{id}/classement")
    public List<ClassementResponse> classement(@PathVariable UUID id) {
        return offreService.classement(id);
    }
}
