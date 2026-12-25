package com.smartrecruit.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "candidatures")
public class Candidature {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidat_id", nullable = false)
    private User candidat;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "offre_id", nullable = false)
    private Offre offre;

    @Column(name = "cv_file_name", nullable = false)
    private String cvFileName;

    @Column(name = "cv_file_path", nullable = false, length = 500)
    private String cvFilePath;

    @Column(name = "cv_file_size_bytes", nullable = false)
    private Integer cvFileSizeBytes;

    @Column(nullable = false, length = 20)
    private String statut;

    @Column(name = "statut_updated_at")
    private OffsetDateTime statutUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    protected Candidature() { }

    public Candidature(User candidat, Offre offre, String fileName, String filePath, int sizeBytes) {
        this.candidat = candidat;
        this.offre = offre;
        this.cvFileName = fileName;
        this.cvFilePath = filePath;
        this.cvFileSizeBytes = sizeBytes;
        this.statut = "EN_ATTENTE";
    }

    @PrePersist
    void prePersist() {
        createdAt = OffsetDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void preUpdate() { updatedAt = OffsetDateTime.now(); }

    public void changerStatut(String statut) {
        this.statut = statut;
        this.statutUpdatedAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public User getCandidat() { return candidat; }
    public Offre getOffre() { return offre; }
    public String getCvFileName() { return cvFileName; }
    public String getCvFilePath() { return cvFilePath; }
    public String getStatut() { return statut; }
    public OffsetDateTime getStatutUpdatedAt() { return statutUpdatedAt; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
