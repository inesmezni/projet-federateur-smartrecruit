package com.smartrecruit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @Schema(example = "sarra.recruteur@smartrecruit.tn") @NotBlank String email,
        @Schema(example = "Password123!") @NotBlank String motDePasse
) {
}
