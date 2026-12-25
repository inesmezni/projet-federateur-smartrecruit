package com.smartrecruit.service;

import com.smartrecruit.dto.ClassementResponse;
import com.smartrecruit.dto.OffreRequest;
import com.smartrecruit.dto.OffreResponse;
import com.smartrecruit.entity.Competence;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.entity.User;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.exception.ResourceNotFoundException;
import com.smartrecruit.repository.ClassementRepository;
import com.smartrecruit.repository.CompetenceRepository;
import com.smartrecruit.repository.OffreRepository;
import com.smartrecruit.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class OffreService {

    private final OffreRepository offreRepository;
    private final UserRepository userRepository;
    private final CompetenceRepository competenceRepository;
    private final ClassementRepository classementRepository;

    public OffreService(OffreRepository offreRepository, UserRepository userRepository,
                        CompetenceRepository competenceRepository, ClassementRepository classementRepository) {
        this.offreRepository = offreRepository;
        this.userRepository = userRepository;
        this.competenceRepository = competenceRepository;
        this.classementRepository = classementRepository;
    }

    @Transactional(readOnly = true)
    public List<OffreResponse> lister() {
        return offreRepository.findAllByOrderByCreatedAtDesc().stream().map(OffreResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OffreResponse trouver(UUID id) {
        return OffreResponse.from(charger(id));
    }

    @Transactional
    public OffreResponse creer(OffreRequest req) {
        User recruteur = userRepository.findById(req.recruteurId())
                .orElseThrow(() -> new ResourceNotFoundException("Recruteur", req.recruteurId()));
        if (!"RECRUTEUR".equals(recruteur.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_INVALIDE", "Seul un recruteur peut publier une offre");
        }

        Set<String> requises = nettoyer(req.competencesRequises());
        Set<String> souhaitees = nettoyer(req.competencesSouhaitees());
        souhaitees.removeIf(s -> requises.stream().anyMatch(r -> r.equalsIgnoreCase(s)));

        Offre offre = new Offre(recruteur, req.titre().trim(), req.description(), req.experienceMin().shortValue());
        requises.forEach(nom -> offre.ajouterCompetence(competence(nom), OffreCompetence.REQUISE));
        souhaitees.forEach(nom -> offre.ajouterCompetence(competence(nom), OffreCompetence.SOUHAITEE));
        return OffreResponse.from(offreRepository.save(offre));
    }

    @Transactional(readOnly = true)
    public List<ClassementResponse> classement(UUID offreId) {
        charger(offreId);
        return classementRepository.findByOffre(offreId);
    }

    private Offre charger(UUID id) {
        return offreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Offre", id));
    }

    // Réutilise la compétence existante (insensible à la casse) ou la crée
    private Competence competence(String nom) {
        return competenceRepository.findByNomIgnoreCase(nom)
                .orElseGet(() -> competenceRepository.save(new Competence(nom)));
    }

    // Supprime les espaces et les doublons (insensible à la casse)
    private static Set<String> nettoyer(List<String> noms) {
        Set<String> resultat = new LinkedHashSet<>();
        if (noms == null) return resultat;
        for (String nom : noms) {
            String n = nom.trim();
            if (resultat.stream().noneMatch(x -> x.equalsIgnoreCase(n))) resultat.add(n);
        }
        return resultat;
    }
}
