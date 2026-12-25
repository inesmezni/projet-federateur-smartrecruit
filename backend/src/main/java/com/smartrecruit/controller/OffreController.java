package com.smartrecruit.controller;

import com.smartrecruit.dto.ClassementResponse;
import com.smartrecruit.dto.OffreRequest;
import com.smartrecruit.dto.OffreResponse;
import com.smartrecruit.service.OffreService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.List;
import java.util.UUID;

@Tag(name = "Offres", description = "Consultation publique, gestion par le recruteur auteur de l'offre")
@RestController
@RequestMapping("/api/v1/offres")
public class OffreController {

    private final OffreService offreService;

    public OffreController(OffreService offreService) {
        this.offreService = offreService;
    }

    @Operation(summary = "Lister les offres actives", description = "Public. De la plus récente à la plus ancienne.")
    @SecurityRequirements
    @GetMapping
    public List<OffreResponse> lister() {
        return offreService.lister();
    }

    @Operation(summary = "Mes offres (recruteur)", description = "Offres du recruteur connecté, clôturées comprises.")
    @GetMapping("/mes")
    public List<OffreResponse> mesOffres(@AuthenticationPrincipal Jwt jwt) {
        return offreService.mesOffres(id(jwt));
    }

    @Operation(summary = "Consulter une offre", description = "Public.")
    @SecurityRequirements
    @GetMapping("/{id}")
    public OffreResponse trouver(@PathVariable UUID id) {
        return offreService.trouver(id);
    }

    @Operation(summary = "Créer une offre (recruteur)", description = "Au moins une compétence requise.")
    @PostMapping
    public ResponseEntity<OffreResponse> creer(@Valid @RequestBody OffreRequest request, @AuthenticationPrincipal Jwt jwt) {
        OffreResponse offre = offreService.creer(request, id(jwt));
        URI location = ServletUriComponentsBuilder.fromCurrentRequest().path("/{id}").buildAndExpand(offre.id()).toUri();
        return ResponseEntity.created(location).body(offre);
    }

    @Operation(summary = "Modifier ou clôturer une offre (recruteur)", description = "403 si l'offre appartient à un autre recruteur.")
    @PutMapping("/{id}")
    public OffreResponse modifier(@PathVariable UUID id, @Valid @RequestBody OffreRequest request,
                                  @AuthenticationPrincipal Jwt jwt) {
        return offreService.modifier(id, request, id(jwt));
    }

    @Operation(summary = "Supprimer une offre (recruteur)", description = "Supprime aussi ses candidatures, leurs analyses et leurs CV.")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void supprimer(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        offreService.supprimer(id, id(jwt));
    }

    @Operation(summary = "Classement des candidats (recruteur)",
            description = "Triés par score IA décroissant. Filtres facultatifs : score minimum et compétence trouvée.")
    @GetMapping("/{id}/classement")
    public List<ClassementResponse> classement(@PathVariable UUID id,
                                               @RequestParam(required = false) BigDecimal scoreMin,
                                               @RequestParam(required = false) String competence,
                                               @AuthenticationPrincipal Jwt jwt) {
        return offreService.classement(id, scoreMin, competence, id(jwt));
    }

    private static UUID id(Jwt jwt) {
        return UUID.fromString(jwt.getSubject());
    }
}
