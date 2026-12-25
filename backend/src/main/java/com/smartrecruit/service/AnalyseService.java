package com.smartrecruit.service;

import com.smartrecruit.client.AiClient;
import com.smartrecruit.client.AiClient.AiException;
import com.smartrecruit.dto.AnalyseResponse;
import com.smartrecruit.entity.AiAnalyse;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.exception.ResourceNotFoundException;
import com.smartrecruit.repository.AiAnalyseRepository;
import com.smartrecruit.repository.OffreCompetenceRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Appel de l'IA pour une candidature, enregistrement et consultation des résultats
@Service
public class AnalyseService {

    private final OffreCompetenceRepository offreCompetenceRepository;
    private final AiAnalyseRepository aiAnalyseRepository;
    private final CandidatureService candidatureService;
    private final CvStorageService cvStorage;
    private final AiClient aiClient;
    private final String versionModele;

    public AnalyseService(OffreCompetenceRepository offreCompetenceRepository, AiAnalyseRepository aiAnalyseRepository,
                          CandidatureService candidatureService, CvStorageService cvStorage, AiClient aiClient,
                          @Value("${app.ai.model-version}") String versionModele) {
        this.offreCompetenceRepository = offreCompetenceRepository;
        this.aiAnalyseRepository = aiAnalyseRepository;
        this.candidatureService = candidatureService;
        this.cvStorage = cvStorage;
        this.aiClient = aiClient;
        this.versionModele = versionModele;
    }

    // Pas de transaction globale : l'échec de l'IA est aussi enregistré en base
    public AnalyseResponse analyser(Candidature candidature) {
        Offre offre = candidature.getOffre();
        byte[] contenu = cvStorage.lire(candidature.getCvFilePath());
        List<OffreCompetence> competences = offreCompetenceRepository.findByOffreAvecCompetences(offre.getId());

        long debut = System.currentTimeMillis();
        try {
            Map<String, Object> resultat = aiClient.predict(contenu, candidature.getCvFileName(),
                    noms(competences, OffreCompetence.REQUISE), noms(competences, OffreCompetence.SOUHAITEE),
                    offre.getExperienceMin(), candidature.getId().toString());
            BigDecimal score = new BigDecimal(String.valueOf(resultat.get("score_global")));
            String version = String.valueOf(resultat.getOrDefault("version_modele", versionModele));
            return reponse(aiAnalyseRepository.save(
                    AiAnalyse.succes(candidature, version, score, resultat, latence(debut))), candidature);
        } catch (AiException ex) {
            aiAnalyseRepository.save(AiAnalyse.echec(candidature, versionModele, ex.getErrorCode(), latence(debut)));
            throw ex;
        }
    }

    // Nouvelle analyse à partir du CV déjà stocké (après une panne de l'IA par exemple)
    public AnalyseResponse relancer(UUID candidatureId, UUID recruteurId) {
        return analyser(candidatureService.chargerPourRecruteur(candidatureId, recruteurId));
    }

    @Transactional(readOnly = true)
    public AnalyseResponse trouver(UUID id, UUID recruteurId) {
        AiAnalyse a = aiAnalyseRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Analyse", id));
        return reponse(a, candidatureService.chargerPourRecruteur(a.getCandidature().getId(), recruteurId));
    }

    @Transactional(readOnly = true)
    public List<AnalyseResponse> historique(UUID candidatureId, UUID recruteurId) {
        Candidature c = candidatureService.chargerPourRecruteur(candidatureId, recruteurId);
        return aiAnalyseRepository.findByCandidature_IdOrderByCreatedAtDesc(candidatureId).stream()
                .map(a -> reponse(a, c)).toList();
    }

    private static AnalyseResponse reponse(AiAnalyse a, Candidature c) {
        return AnalyseResponse.from(a, c.getId(), c.getOffre().getId(), c.getCandidat().getNomComplet());
    }

    private static int latence(long debut) {
        return (int) (System.currentTimeMillis() - debut);
    }

    private static List<String> noms(List<OffreCompetence> competences, String type) {
        return competences.stream().filter(oc -> oc.getType().equals(type))
                .map(oc -> oc.getCompetence().getNom()).toList();
    }
}
