package com.smartrecruit.repository;

import com.smartrecruit.dto.ClassementResponse;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

// Lecture de la vue SQL v_classement_candidats
@Repository
public class ClassementRepository {

    private final JdbcTemplate jdbc;

    public ClassementRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<ClassementResponse> findByOffre(UUID offreId) {
        String sql = """
                SELECT candidature_id, candidat, statut_candidature, statut_analyse,
                       score_global, recommandation, analyse_le
                FROM v_classement_candidats
                WHERE offre_id = ?
                ORDER BY score_global DESC NULLS LAST
                """;
        return jdbc.query(sql, (rs, i) -> new ClassementResponse(
                rs.getObject("candidature_id", UUID.class),
                rs.getString("candidat"),
                rs.getString("statut_candidature"),
                rs.getString("statut_analyse"),
                rs.getBigDecimal("score_global"),
                rs.getString("recommandation"),
                rs.getObject("analyse_le", OffsetDateTime.class)
        ), offreId);
    }
}
