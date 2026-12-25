package com.smartrecruit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.UUID;

// Données envoyées par le client pour créer une offre
public record OffreRequest(
        @Schema(example = "11111111-1111-1111-1111-111111111111")
        @NotNull UUID recruteurId,

        @Schema(example = "Développeur Backend Java")
        @NotBlank @Size(min = 5, max = 150) String titre,

        @Schema(example = "API REST Spring Boot et PostgreSQL au sein d'une équipe agile.")
        @Size(max = 5000) String description,

        @Schema(example = "2")
        @NotNull @Min(0) @Max(40) Integer experienceMin,

        @Schema(example = "[\"Java\", \"Spring Boot\", \"PostgreSQL\", \"Docker\"]")
        @NotEmpty @Size(max = 20) List<@NotBlank @Size(max = 100) String> competencesRequises,

        @Schema(example = "[\"Kubernetes\"]")
        @Size(max = 20) List<@NotBlank @Size(max = 100) String> competencesSouhaitees
) {
}
