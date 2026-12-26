package com.smartrecruit.repository;

import com.smartrecruit.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID> {

    boolean existsByCandidat_IdAndOffre_Id(UUID candidatId, UUID offreId);

    // Candidat, offre et recruteur chargés d'un coup (contrôle des droits)
    @Query("select c from Candidature c join fetch c.candidat join fetch c.offre o join fetch o.recruteur where c.id = :id")
    Optional<Candidature> findDetail(@Param("id") UUID id);

    @Query("select c from Candidature c join fetch c.offre where c.candidat.id = :candidatId order by c.createdAt desc")
    List<Candidature> findByCandidat(@Param("candidatId") UUID candidatId);

    @Query("select c.cvFilePath from Candidature c where c.offre.id = :offreId")
    List<String> findCheminsCv(@Param("offreId") UUID offreId);
}
