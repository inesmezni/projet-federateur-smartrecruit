package com.smartrecruit.repository;

import com.smartrecruit.entity.Candidature;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CandidatureRepository extends JpaRepository<Candidature, UUID> {

    Optional<Candidature> findByCandidat_IdAndOffre_Id(UUID candidatId, UUID offreId);
}
