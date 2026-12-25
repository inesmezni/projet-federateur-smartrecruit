package com.smartrecruit.dto;

import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

public record OffreResponse(
        UUID id,
        String titre,
        String description,
        int experienceMin,
        String statut,
        UUID recruteurId,
        String recruteur,
        List<String> competencesRequises,
        List<String> competencesSouhaitees,
        OffsetDateTime createdAt
) {
    // À appeler dans une transaction (chargement des compétences)
    public static OffreResponse from(Offre o) {
        return new OffreResponse(
                o.getId(),
                o.getTitre(),
                o.getDescription(),
                o.getExperienceMin(),
                o.getStatut(),
                o.getRecruteur().getId(),
                o.getRecruteur().getNomComplet(),
                o.competencesDeType(OffreCompetence.REQUISE),
                o.competencesDeType(OffreCompetence.SOUHAITEE),
                o.getCreatedAt()
        );
    }
}
