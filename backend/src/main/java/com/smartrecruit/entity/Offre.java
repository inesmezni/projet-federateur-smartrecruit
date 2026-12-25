package com.smartrecruit.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "offres")
public class Offre {

    public static final String ACTIVE = "ACTIVE";

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruteur_id", nullable = false)
    private User recruteur;

    @Column(nullable = false, length = 150)
    private String titre;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "experience_min", nullable = false)
    private Short experienceMin;

    @Column(nullable = false, length = 20)
    private String statut;

    @OneToMany(mappedBy = "offre", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OffreCompetence> competences = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Offre() { }

    public Offre(User recruteur, String titre, String description, short experienceMin) {
        this.recruteur = recruteur;
        this.titre = titre;
        this.description = description;
        this.experienceMin = experienceMin;
        this.statut = ACTIVE;
    }

    @PrePersist
    void prePersist() {
        createdAt = OffsetDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void preUpdate() { updatedAt = OffsetDateTime.now(); }

    public void modifier(String titre, String description, short experienceMin, String statut) {
        this.titre = titre;
        this.description = description;
        this.experienceMin = experienceMin;
        this.statut = statut;
    }

    // Met à jour la liste sans recréer les lignes déjà présentes
    public void remplacerCompetences(Map<Competence, String> voulues) {
        Map<UUID, String> restantes = new HashMap<>();
        voulues.forEach((c, type) -> restantes.put(c.getId(), type));
        competences.removeIf(oc -> !restantes.containsKey(oc.getCompetence().getId()));
        competences.forEach(oc -> oc.setType(restantes.remove(oc.getCompetence().getId())));
        voulues.forEach((c, type) -> {
            if (restantes.containsKey(c.getId())) ajouterCompetence(c, type);
        });
    }

    public void ajouterCompetence(Competence competence, String type) {
        competences.add(new OffreCompetence(this, competence, type));
    }

    public List<String> competencesDeType(String type) {
        return competences.stream()
                .filter(oc -> oc.getType().equals(type))
                .map(oc -> oc.getCompetence().getNom())
                .toList();
    }

    public UUID getId() { return id; }
    public User getRecruteur() { return recruteur; }
    public String getTitre() { return titre; }
    public String getDescription() { return description; }
    public Short getExperienceMin() { return experienceMin; }
    public String getStatut() { return statut; }
    public List<OffreCompetence> getCompetences() { return competences; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
