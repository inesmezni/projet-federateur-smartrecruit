package com.smartrecruit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

// Compétence demandée par une offre (type REQUISE ou SOUHAITEE)
@Entity
@Table(name = "offre_competences")
public class OffreCompetence {

    public static final String REQUISE = "REQUISE";
    public static final String SOUHAITEE = "SOUHAITEE";

    @EmbeddedId
    private OffreCompetenceId id = new OffreCompetenceId();

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("offreId")
    @JoinColumn(name = "offre_id")
    private Offre offre;

    @ManyToOne(fetch = FetchType.LAZY)
    @MapsId("competenceId")
    @JoinColumn(name = "competence_id")
    private Competence competence;

    @Column(nullable = false, length = 10)
    private String type;

    protected OffreCompetence() { }

    public OffreCompetence(Offre offre, Competence competence, String type) {
        this.offre = offre;
        this.competence = competence;
        this.type = type;
    }

    public Offre getOffre() { return offre; }
    public Competence getCompetence() { return competence; }
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
}
