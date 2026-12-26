package com.smartrecruit.repository;

import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.entity.OffreCompetenceId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface OffreCompetenceRepository extends JpaRepository<OffreCompetence, OffreCompetenceId> {

    @Query("select oc from OffreCompetence oc join fetch oc.competence where oc.offre.id = :offreId")
    List<OffreCompetence> findByOffreAvecCompetences(@Param("offreId") UUID offreId);
}
