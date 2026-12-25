package com.smartrecruit.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

// Une ligne du classement des candidats d'une offre
public record ClassementResponse(
        UUID candidatureId,
        String candidat,
        String statutCandidature,
        String statutAnalyse,
        String errorCode,
        BigDecimal scoreGlobal,
        String recommandation,
        List<String> competencesTrouvees,
        List<String> competencesManquantes,
        OffsetDateTime analyseLe
) {
}
