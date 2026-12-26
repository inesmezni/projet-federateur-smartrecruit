package com.smartrecruit.service;

import com.smartrecruit.Donnees;
import com.smartrecruit.dto.AnalyseRequest;
import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.User;
import com.smartrecruit.repository.CandidatureRepository;
import com.smartrecruit.repository.OffreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mock.web.MockMultipartFile;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class CandidatureServiceTest {

    private final CandidatureRepository candidatures = mock(CandidatureRepository.class);
    private final OffreRepository offres = mock(OffreRepository.class);
    private final AuthService auth = mock(AuthService.class);
    private final CvStorageService stockage = mock(CvStorageService.class);
    private final CandidatureService service = new CandidatureService(candidatures, offres, auth, stockage);

    private final User recruteur = Donnees.recruteur();
    private final User candidat = Donnees.candidat();
    private final Offre offre = Donnees.offre(recruteur);
    private final Candidature candidature = Donnees.candidature(candidat, offre);
    private final AnalyseRequest depot = new AnalyseRequest(offre.getId(),
            new MockMultipartFile("cv", "C:\\Documents\\mon_cv.pdf", "application/pdf", "%PDF-".getBytes()));

    @BeforeEach
    void preparer() {
        when(auth.charger(candidat.getId())).thenReturn(candidat);
        when(offres.findById(offre.getId())).thenReturn(Optional.of(offre));
        when(stockage.lireEtVerifier(any())).thenReturn(new byte[]{1, 2, 3});
        when(stockage.enregistrer(any())).thenReturn("chemin.pdf");
        when(candidatures.save(any())).thenAnswer(appel -> appel.getArgument(0));
        when(candidatures.findDetail(candidature.getId())).thenReturn(Optional.of(candidature));
    }

    @Test
    void depotEnregistreLaCandidature() {
        Candidature c = service.deposer(depot, candidat.getId());
        assertThat(c.getStatut()).isEqualTo("EN_ATTENTE");
        assertThat(c.getCvFileName()).isEqualTo("mon_cv.pdf");
        assertThat(c.getCvFilePath()).isEqualTo("chemin.pdf");
    }

    @Test
    void offreClotureeOuInconnue() {
        offre.modifier("Titre", null, (short) 0, "CLOTUREE");
        assertThatThrownBy(() -> service.deposer(depot, candidat.getId())).hasFieldOrPropertyWithValue("errorCode", "OFFRE_CLOTUREE");

        when(offres.findById(offre.getId())).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.deposer(depot, candidat.getId()))
                .hasFieldOrPropertyWithValue("errorCode", "RESSOURCE_INTROUVABLE");
    }

    @Test
    void secondeCandidatureRefuseeSansStockerLeCv() {
        when(candidatures.existsByCandidat_IdAndOffre_Id(candidat.getId(), offre.getId())).thenReturn(true);
        assertThatThrownBy(() -> service.deposer(depot, candidat.getId()))
                .hasFieldOrPropertyWithValue("errorCode", "CANDIDATURE_EXISTANTE");
        verify(stockage, never()).enregistrer(any());
    }

    @Test
    void depotsSimultanesLeCvEnTropEstSupprime() {
        when(candidatures.save(any())).thenThrow(new DataIntegrityViolationException("unique"));
        assertThatThrownBy(() -> service.deposer(depot, candidat.getId()))
                .hasFieldOrPropertyWithValue("errorCode", "CANDIDATURE_EXISTANTE");
        verify(stockage).supprimer("chemin.pdf");
    }

    @Test
    void seulLeRecruteurDeLOffreChangeLeStatut() {
        assertThat(service.changerStatut(candidature.getId(), "SHORTLIST", recruteur.getId()).statut()).isEqualTo("SHORTLIST");
        assertThat(candidature.getStatutUpdatedAt()).isNotNull();
        assertThatThrownBy(() -> service.changerStatut(candidature.getId(), "REFUSE", UUID.randomUUID()))
                .hasFieldOrPropertyWithValue("errorCode", "ACCES_INTERDIT");
    }

    @Test
    void cvLisibleParLeCandidatEtLeRecruteurSeulement() {
        when(stockage.lire(any())).thenReturn(new byte[]{9});
        assertThat(service.lireCv(candidature.getId(), candidat.getId())).containsExactly(9);
        assertThat(service.lireCv(candidature.getId(), recruteur.getId())).containsExactly(9);
        assertThatThrownBy(() -> service.lireCv(candidature.getId(), UUID.randomUUID()))
                .hasFieldOrPropertyWithValue("errorCode", "ACCES_INTERDIT");
    }

    @Test
    void mesCandidatures() {
        when(candidatures.findByCandidat(candidat.getId())).thenReturn(List.of(candidature));
        assertThat(service.mesCandidatures(candidat.getId())).singleElement()
                .hasFieldOrPropertyWithValue("offreTitre", "Développeur Java");
    }
}
