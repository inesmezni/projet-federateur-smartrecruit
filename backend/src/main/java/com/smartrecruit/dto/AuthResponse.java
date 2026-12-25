package com.smartrecruit.dto;

import java.time.Instant;

// Token à renvoyer dans l'en-tête « Authorization: Bearer … »
public record AuthResponse(String token, Instant expireLe, UserResponse utilisateur) {
}
