package com.smartrecruit.repository;

import com.smartrecruit.entity.Competence;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CompetenceRepository extends JpaRepository<Competence, UUID> {

    Optional<Competence> findByNomIgnoreCase(String nom);
}
