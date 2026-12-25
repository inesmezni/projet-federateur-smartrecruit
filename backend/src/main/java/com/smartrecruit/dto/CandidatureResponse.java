package com.smartrecruit.dto;

import com.smartrecruit.entity.Candidature;

import java.time.OffsetDateTime;
import java.util.UUID;

// Candidature vue par le candidat ou après un changement de statut (sans score)
public record CandidatureResponse(
        UUID id,
        UUID offreId,
        String offreTitre,
        String cvFileName,
        String statut,
        OffsetDateTime statutUpdatedAt,
        OffsetDateTime createdAt
) {
    public static CandidatureResponse from(Candidature c) {
        return new CandidatureResponse(c.getId(), c.getOffre().getId(), c.getOffre().getTitre(), c.getCvFileName(),
                c.getStatut(), c.getStatutUpdatedAt(), c.getCreatedAt());
    }
}
