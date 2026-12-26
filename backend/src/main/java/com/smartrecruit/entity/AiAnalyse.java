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
import jakarta.persistence.Table;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

// Résultat d'une analyse IA (succès ou échec)
@Entity
@Table(name = "ai_analyses")
public class AiAnalyse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "candidature_id", nullable = false)
    private Candidature candidature;

    @Column(name = "model_version", nullable = false, length = 100)
    private String modelVersion;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(name = "score_global", precision = 5, scale = 2)
    private BigDecimal scoreGlobal;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "structured_output", columnDefinition = "jsonb")
    private Map<String, Object> structuredOutput;

    @Column(name = "error_code", length = 50)
    private String errorCode;

    @Column(name = "latency_ms")
    private Integer latencyMs;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected AiAnalyse() { }

    public static AiAnalyse succes(Candidature candidature, String modelVersion, BigDecimal score,
                                   Map<String, Object> resultat, int latencyMs) {
        AiAnalyse a = new AiAnalyse();
        a.candidature = candidature;
        a.modelVersion = modelVersion;
        a.status = "success";
        a.scoreGlobal = score;
        a.structuredOutput = resultat;
        a.latencyMs = latencyMs;
        return a;
    }

    public static AiAnalyse echec(Candidature candidature, String modelVersion, String errorCode, int latencyMs) {
        AiAnalyse a = new AiAnalyse();
        a.candidature = candidature;
        a.modelVersion = modelVersion;
        a.status = "failed";
        a.errorCode = errorCode;
        a.latencyMs = latencyMs;
        return a;
    }

    @PrePersist
    void prePersist() { createdAt = OffsetDateTime.now(); }

    public UUID getId() { return id; }
    public Candidature getCandidature() { return candidature; }
    public String getModelVersion() { return modelVersion; }
    public String getStatus() { return status; }
    public BigDecimal getScoreGlobal() { return scoreGlobal; }
    public Map<String, Object> getStructuredOutput() { return structuredOutput; }
    public String getErrorCode() { return errorCode; }
    public Integer getLatencyMs() { return latencyMs; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
