package com.smartrecruit.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartrecruit.dto.ClassementResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Lecture de la vue SQL v_classement_candidats, complétée par le détail de la dernière analyse
@Repository
public class ClassementRepository {

    private final JdbcTemplate jdbc;
    private final ObjectMapper objectMapper;

    public ClassementRepository(JdbcTemplate jdbc, ObjectMapper objectMapper) {
        this.jdbc = jdbc;
        this.objectMapper = objectMapper;
    }

    public List<ClassementResponse> findByOffre(UUID offreId) {
        String sql = """
                SELECT v.candidature_id, v.candidat, v.statut_candidature, v.statut_analyse,
                       v.score_global, v.recommandation, v.analyse_le, a.error_code,
                       a.structured_output -> 'competences_trouvees'   AS trouvees,
                       a.structured_output -> 'competences_manquantes' AS manquantes
                FROM v_classement_candidats v
                LEFT JOIN LATERAL (
                    SELECT error_code, structured_output FROM ai_analyses
                    WHERE candidature_id = v.candidature_id
                    ORDER BY created_at DESC LIMIT 1
                ) a ON TRUE
                WHERE v.offre_id = ?
                ORDER BY v.score_global DESC NULLS LAST, v.candidat
                """;
        return jdbc.query(sql, (rs, i) -> new ClassementResponse(
                rs.getObject("candidature_id", UUID.class),
                rs.getString("candidat"),
                rs.getString("statut_candidature"),
                rs.getString("statut_analyse"),
                rs.getString("error_code"),
                rs.getBigDecimal("score_global"),
                rs.getString("recommandation"),
                liste(rs.getString("trouvees")),
                liste(rs.getString("manquantes")),
                rs.getObject("analyse_le", OffsetDateTime.class)
        ), offreId);
    }

    private List<String> liste(String json) {
        List<String> valeurs = new ArrayList<>();
        if (json == null) return valeurs;
        try {
            for (JsonNode n : objectMapper.readTree(json)) valeurs.add(n.asText());
            return valeurs;
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Résultat d'analyse illisible en base", e);
        }
    }
}
