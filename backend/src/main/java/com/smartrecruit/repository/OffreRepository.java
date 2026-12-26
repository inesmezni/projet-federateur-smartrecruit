package com.smartrecruit.repository;

import com.smartrecruit.entity.Offre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface OffreRepository extends JpaRepository<Offre, UUID> {

    List<Offre> findByStatutOrderByCreatedAtDesc(String statut);

    List<Offre> findByRecruteur_IdOrderByCreatedAtDesc(UUID recruteurId);
}
