package com.smartrecruit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

// Données envoyées pour analyser un CV (multipart/form-data)
public record AnalyseRequest(
        @Schema(description = "Identifiant du candidat", example = "22222222-2222-2222-2222-222222222221")
        @NotNull UUID candidatId,

        @Schema(description = "Identifiant de l'offre", example = "44444444-0000-0000-0000-000000000001")
        @NotNull UUID offreId,

        @Schema(description = "CV au format PDF (5 Mo maximum)", type = "string", format = "binary")
        @NotNull MultipartFile cv
) {
}
