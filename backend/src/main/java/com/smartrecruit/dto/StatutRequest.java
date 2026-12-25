package com.smartrecruit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record StatutRequest(
        @Schema(example = "SHORTLIST")
        @NotNull @Pattern(regexp = "EN_ATTENTE|SHORTLIST|REFUSE", message = "doit valoir EN_ATTENTE, SHORTLIST ou REFUSE")
        String statut
) {
}
