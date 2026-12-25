package com.smartrecruit.service;

import com.smartrecruit.dto.ClassementResponse;
import com.smartrecruit.dto.OffreRequest;
import com.smartrecruit.dto.OffreResponse;
import com.smartrecruit.entity.Competence;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.exception.ResourceNotFoundException;
import com.smartrecruit.repository.CandidatureRepository;
import com.smartrecruit.repository.ClassementRepository;
import com.smartrecruit.repository.CompetenceRepository;
import com.smartrecruit.repository.OffreRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class OffreService {

    private final OffreRepository offreRepository;
    private final CandidatureRepository candidatureRepository;
    private final CompetenceRepository competenceRepository;
    private final ClassementRepository classementRepository;
    private final AuthService authService;
    private final CvStorageService cvStorage;

    public OffreService(OffreRepository offreRepository, CandidatureRepository candidatureRepository,
                        CompetenceRepository competenceRepository, ClassementRepository classementRepository,
                        AuthService authService, CvStorageService cvStorage) {
        this.offreRepository = offreRepository;
        this.candidatureRepository = candidatureRepository;
        this.competenceRepository = competenceRepository;
        this.classementRepository = classementRepository;
        this.authService = authService;
        this.cvStorage = cvStorage;
    }

    // Liste publique : offres actives uniquement
    @Transactional(readOnly = true)
    public List<OffreResponse> lister() {
        return offreRepository.findByStatutOrderByCreatedAtDesc(Offre.ACTIVE).stream().map(OffreResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<OffreResponse> mesOffres(UUID recruteurId) {
        return offreRepository.findByRecruteur_IdOrderByCreatedAtDesc(recruteurId).stream().map(OffreResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public OffreResponse trouver(UUID id) {
        return OffreResponse.from(charger(id));
    }

    @Transactional
    public OffreResponse creer(OffreRequest req, UUID recruteurId) {
        Offre offre = new Offre(authService.charger(recruteurId), req.titre().trim(), req.description(),
                req.experienceMin().shortValue());
        competences(req).forEach(offre::ajouterCompetence);
        return OffreResponse.from(offreRepository.save(offre));
    }

    @Transactional
    public OffreResponse modifier(UUID id, OffreRequest req, UUID recruteurId) {
        Offre offre = chargerPourRecruteur(id, recruteurId);
        Map<Competence, String> voulues = competences(req);
        offre.modifier(req.titre().trim(), req.description(), req.experienceMin().shortValue(),
                req.statut() == null ? offre.getStatut() : req.statut());
        offre.remplacerCompetences(voulues);
        return OffreResponse.from(offre);
    }

    // La base supprime en cascade les candidatures et leurs analyses ; les CV sont retirés du disque
    @Transactional
    public void supprimer(UUID id, UUID recruteurId) {
        Offre offre = chargerPourRecruteur(id, recruteurId);
        List<String> cheminsCv = candidatureRepository.findCheminsCv(id);
        offreRepository.delete(offre);
        offreRepository.flush();
        cheminsCv.forEach(cvStorage::supprimer);
    }

    @Transactional(readOnly = true)
    public List<ClassementResponse> classement(UUID offreId, BigDecimal scoreMin, String competence, UUID recruteurId) {
        chargerPourRecruteur(offreId, recruteurId);
        return classementRepository.findByOffre(offreId).stream()
                .filter(c -> scoreMin == null || (c.scoreGlobal() != null && c.scoreGlobal().compareTo(scoreMin) >= 0))
                .filter(c -> competence == null || competence.isBlank()
                        || c.competencesTrouvees().stream().anyMatch(t -> t.equalsIgnoreCase(competence.trim())))
                .toList();
    }

    private Offre charger(UUID id) {
        return offreRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Offre", id));
    }

    private Offre chargerPourRecruteur(UUID id, UUID recruteurId) {
        Offre offre = charger(id);
        if (!offre.getRecruteur().getId().equals(recruteurId)) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "ACCES_INTERDIT", "Cette offre appartient à un autre recruteur");
        }
        return offre;
    }

    // Compétences demandées avec leur type ; une compétence requise n'est pas répétée en souhaitée
    private Map<Competence, String> competences(OffreRequest req) {
        Set<String> requises = nettoyer(req.competencesRequises());
        Set<String> souhaitees = nettoyer(req.competencesSouhaitees());
        souhaitees.removeIf(s -> requises.stream().anyMatch(r -> r.equalsIgnoreCase(s)));

        Map<Competence, String> resultat = new LinkedHashMap<>();
        requises.forEach(nom -> resultat.put(competence(nom), OffreCompetence.REQUISE));
        souhaitees.forEach(nom -> resultat.put(competence(nom), OffreCompetence.SOUHAITEE));
        return resultat;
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
