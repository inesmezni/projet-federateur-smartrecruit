package com.smartrecruit.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.UUID;

// Une ligne du classement des candidats d'une offre
public record ClassementResponse(
        UUID candidatureId,
        String candidat,
        String statutCandidature,
        String statutAnalyse,
        BigDecimal scoreGlobal,
        String recommandation,
        OffsetDateTime analyseLe
) {
}
