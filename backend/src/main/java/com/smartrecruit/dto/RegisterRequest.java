package com.smartrecruit.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

// Inscription d'un candidat (72 caractères : limite de BCrypt)
public record RegisterRequest(
        @Schema(example = "Mansouri") @NotBlank @Size(max = 100) String nom,
        @Schema(example = "Leila") @NotBlank @Size(max = 100) String prenom,
        @Schema(example = "leila.m@mail.com") @NotBlank @Email @Size(max = 255) String email,
        @Schema(example = "Password123!") @NotBlank @Size(min = 8, max = 72) String motDePasse
) {
}
