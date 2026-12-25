package com.smartrecruit.dto;

import com.smartrecruit.entity.AiAnalyse;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

// Résultat d'une analyse renvoyé au client (aucune donnée sensible)
public record AnalyseResponse(
        UUID id,
        UUID candidatureId,
        UUID offreId,
        String candidat,
        String status,
        BigDecimal scoreGlobal,
        String recommandation,
        Map<String, Object> resultat,
        String errorCode,
        String modelVersion,
        Integer latencyMs,
        OffsetDateTime createdAt
) {
    public static AnalyseResponse from(AiAnalyse a, UUID candidatureId, UUID offreId, String candidat) {
        Map<String, Object> resultat = a.getStructuredOutput();
        Object recommandation = resultat == null ? null : resultat.get("recommandation");
        return new AnalyseResponse(
                a.getId(),
                candidatureId,
                offreId,
                candidat,
                a.getStatus(),
                a.getScoreGlobal(),
                recommandation == null ? null : recommandation.toString(),
                resultat,
                a.getErrorCode(),
                a.getModelVersion(),
                a.getLatencyMs(),
                a.getCreatedAt()
        );
    }
}
