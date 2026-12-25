package com.smartrecruit.service;

import com.smartrecruit.client.AiClient;
import com.smartrecruit.client.AiClient.AiException;
import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.dto.AnalyseResponse;
import com.smartrecruit.entity.AiAnalyse;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.entity.User;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.exception.ResourceNotFoundException;
import com.smartrecruit.repository.AiAnalyseRepository;
import com.smartrecruit.repository.CandidatureRepository;
import com.smartrecruit.repository.OffreCompetenceRepository;
import com.smartrecruit.repository.OffreRepository;
import com.smartrecruit.repository.UserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

// Orchestration : vérifier → stocker le CV → appeler l'IA → enregistrer le résultat
@Service
public class AnalyseService {

    private final UserRepository userRepository;
    private final OffreRepository offreRepository;
    private final OffreCompetenceRepository offreCompetenceRepository;
    private final CandidatureRepository candidatureRepository;
    private final AiAnalyseRepository aiAnalyseRepository;
    private final CvStorageService cvStorage;
    private final AiClient aiClient;
    private final String versionModele;

    public AnalyseService(UserRepository userRepository, OffreRepository offreRepository,
                          OffreCompetenceRepository offreCompetenceRepository,
                          CandidatureRepository candidatureRepository, AiAnalyseRepository aiAnalyseRepository,
                          CvStorageService cvStorage, AiClient aiClient,
                          @Value("${app.ai.model-version}") String versionModele) {
        this.userRepository = userRepository;
        this.offreRepository = offreRepository;
        this.offreCompetenceRepository = offreCompetenceRepository;
        this.candidatureRepository = candidatureRepository;
        this.aiAnalyseRepository = aiAnalyseRepository;
        this.cvStorage = cvStorage;
        this.aiClient = aiClient;
        this.versionModele = versionModele;
    }

    // Pas de transaction globale : l'échec de l'IA est aussi enregistré en base
    public AnalyseResponse analyser(AnalyseRequest req) {
        User candidat = userRepository.findById(req.candidatId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidat", req.candidatId()));
        if (!"CANDIDAT".equals(candidat.getRole())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "ROLE_INVALIDE", "Seul un candidat peut déposer un CV");
        }
        Offre offre = offreRepository.findById(req.offreId())
                .orElseThrow(() -> new ResourceNotFoundException("Offre", req.offreId()));
        if (!"ACTIVE".equals(offre.getStatut())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "OFFRE_CLOTUREE", "Cette offre n'accepte plus de candidatures");
        }

        // 1. Vérification et stockage du CV
        byte[] contenu = cvStorage.lireEtVerifier(req.cv());
        String chemin = cvStorage.enregistrer(contenu);
        String nomFichier = nomFichier(req.cv().getOriginalFilename());

        // 2. Candidature : créée, ou CV remplacé si le candidat a déjà postulé
        Candidature candidature = candidatureRepository.findByCandidat_IdAndOffre_Id(candidat.getId(), offre.getId())
                .orElseGet(() -> new Candidature(candidat, offre));
        candidature.remplacerCv(nomFichier, chemin, contenu.length);
        candidature = candidatureRepository.save(candidature);

        // 3. Critères de l'offre puis appel du micro-service IA
        List<OffreCompetence> competences = offreCompetenceRepository.findByOffreAvecCompetences(offre.getId());
        List<String> requises = noms(competences, OffreCompetence.REQUISE);
        List<String> souhaitees = noms(competences, OffreCompetence.SOUHAITEE);

        long debut = System.currentTimeMillis();
        try {
            Map<String, Object> resultat = aiClient.predict(contenu, nomFichier, requises, souhaitees,
                    offre.getExperienceMin(), candidature.getId().toString());
            int latence = (int) (System.currentTimeMillis() - debut);
            BigDecimal score = new BigDecimal(String.valueOf(resultat.get("score_global")));
            String version = String.valueOf(resultat.getOrDefault("version_modele", versionModele));

            // 4. Enregistrement du succès
            AiAnalyse analyse = aiAnalyseRepository.save(AiAnalyse.succes(candidature, version, score, resultat, latence));
            return AnalyseResponse.from(analyse, candidature.getId(), offre.getId(), candidat.getNomComplet());
        } catch (AiException ex) {
            // 4 bis. Enregistrement de l'échec (traçabilité), puis erreur HTTP au client
            int latence = (int) (System.currentTimeMillis() - debut);
            aiAnalyseRepository.save(AiAnalyse.echec(candidature, versionModele, ex.getErrorCode(), latence));
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public AnalyseResponse trouver(UUID id) {
        AiAnalyse a = aiAnalyseRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("Analyse", id));
        Candidature c = a.getCandidature();
        return AnalyseResponse.from(a, c.getId(), c.getOffre().getId(), c.getCandidat().getNomComplet());
    }

    @Transactional(readOnly = true)
    public List<AnalyseResponse> historique(UUID candidatureId) {
        Candidature c = candidatureRepository.findById(candidatureId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidature", candidatureId));
        return aiAnalyseRepository.findByCandidature_IdOrderByCreatedAtDesc(candidatureId).stream()
                .map(a -> AnalyseResponse.from(a, c.getId(), c.getOffre().getId(), c.getCandidat().getNomComplet()))
                .toList();
    }

    private static List<String> noms(List<OffreCompetence> competences, String type) {
        return competences.stream().filter(oc -> oc.getType().equals(type))
                .map(oc -> oc.getCompetence().getNom()).toList();
    }

    // Nom d'origine nettoyé (sans chemin), limité à 255 caractères
    private static String nomFichier(String original) {
        if (original == null || original.isBlank()) return "cv.pdf";
        String nom = original.substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1);
        if (nom.isBlank()) return "cv.pdf";
        return nom.length() > 255 ? nom.substring(nom.length() - 255) : nom;
    }
}
