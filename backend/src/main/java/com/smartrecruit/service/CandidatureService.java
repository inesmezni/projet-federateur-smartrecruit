package com.smartrecruit.service;

import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.dto.CandidatureResponse;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.User;
import com.smartrecruit.exception.BusinessException;
import com.smartrecruit.exception.ResourceNotFoundException;
import com.smartrecruit.repository.CandidatureRepository;
import com.smartrecruit.repository.OffreRepository;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

// Dépôt et suivi des candidatures, avec contrôle des droits
@Service
public class CandidatureService {

    private final CandidatureRepository candidatureRepository;
    private final OffreRepository offreRepository;
    private final AuthService authService;
    private final CvStorageService cvStorage;

    public CandidatureService(CandidatureRepository candidatureRepository, OffreRepository offreRepository,
                              AuthService authService, CvStorageService cvStorage) {
        this.candidatureRepository = candidatureRepository;
        this.offreRepository = offreRepository;
        this.authService = authService;
        this.cvStorage = cvStorage;
    }

    // Enregistre le CV et la candidature ; l'analyse IA est lancée ensuite, séparément
    public Candidature deposer(AnalyseRequest req, UUID candidatId) {
        User candidat = authService.charger(candidatId);
        Offre offre = offreRepository.findById(req.offreId())
                .orElseThrow(() -> new ResourceNotFoundException("Offre", req.offreId()));
        if (!Offre.ACTIVE.equals(offre.getStatut())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "OFFRE_CLOTUREE", "Cette offre n'accepte plus de candidatures");
        }
        if (candidatureRepository.existsByCandidat_IdAndOffre_Id(candidatId, offre.getId())) {
            throw dejaPostule();
        }

        MultipartFile cv = req.cv();
        byte[] contenu = cvStorage.lireEtVerifier(cv);
        String chemin = cvStorage.enregistrer(contenu);
        try {
            return candidatureRepository.save(new Candidature(candidat, offre,
                    nomFichier(cv.getOriginalFilename()), chemin, contenu.length));
        } catch (DataIntegrityViolationException ex) {
            // Deux dépôts simultanés : la contrainte UNIQUE a refusé le second
            cvStorage.supprimer(chemin);
            throw dejaPostule();
        }
    }

    @Transactional(readOnly = true)
    public List<CandidatureResponse> mesCandidatures(UUID candidatId) {
        return candidatureRepository.findByCandidat(candidatId).stream().map(CandidatureResponse::from).toList();
    }

    @Transactional
    public CandidatureResponse changerStatut(UUID id, String statut, UUID recruteurId) {
        Candidature c = chargerPourRecruteur(id, recruteurId);
        c.changerStatut(statut);
        return CandidatureResponse.from(c);
    }

    // CV consultable par le recruteur de l'offre et par le candidat lui-même
    public byte[] lireCv(UUID id, UUID userId) {
        Candidature c = charger(id);
        if (!c.getCandidat().getId().equals(userId) && !c.getOffre().getRecruteur().getId().equals(userId)) {
            throw interdit();
        }
        return cvStorage.lire(c.getCvFilePath());
    }

    public Candidature chargerPourRecruteur(UUID id, UUID recruteurId) {
        Candidature c = charger(id);
        if (!c.getOffre().getRecruteur().getId().equals(recruteurId)) throw interdit();
        return c;
    }

    private Candidature charger(UUID id) {
        return candidatureRepository.findDetail(id).orElseThrow(() -> new ResourceNotFoundException("Candidature", id));
    }

    private static BusinessException dejaPostule() {
        return new BusinessException(HttpStatus.CONFLICT, "CANDIDATURE_EXISTANTE", "Vous avez déjà postulé à cette offre");
    }

    private static BusinessException interdit() {
        return new BusinessException(HttpStatus.FORBIDDEN, "ACCES_INTERDIT", "Cette candidature ne vous est pas accessible");
    }

    // Nom d'origine nettoyé (sans chemin), limité à 255 caractères
    private static String nomFichier(String original) {
        if (original == null || original.isBlank()) return "cv.pdf";
        String nom = original.substring(Math.max(original.lastIndexOf('/'), original.lastIndexOf('\\')) + 1);
        if (nom.isBlank()) return "cv.pdf";
        return nom.length() > 255 ? nom.substring(nom.length() - 255) : nom;
    }
}
