package com.smartrecruit.repository;

import com.smartrecruit.entity.AiAnalyse;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface AiAnalyseRepository extends JpaRepository<AiAnalyse, UUID> {

    List<AiAnalyse> findByCandidature_IdOrderByCreatedAtDesc(UUID candidatureId);
}
