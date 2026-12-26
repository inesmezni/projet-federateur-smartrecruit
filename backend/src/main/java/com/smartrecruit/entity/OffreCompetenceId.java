package com.smartrecruit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Embeddable
public class OffreCompetenceId implements Serializable {

    @Column(name = "offre_id")
    private UUID offreId;

    @Column(name = "competence_id")
    private UUID competenceId;

    public OffreCompetenceId() { }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof OffreCompetenceId that)) return false;
        return Objects.equals(offreId, that.offreId) && Objects.equals(competenceId, that.competenceId);
    }

    @Override
    public int hashCode() { return Objects.hash(offreId, competenceId); }
}
