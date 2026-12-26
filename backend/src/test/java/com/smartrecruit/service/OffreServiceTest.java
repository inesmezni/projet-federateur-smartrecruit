package com.smartrecruit.service;

import com.smartrecruit.Donnees;
import com.smartrecruit.dto.ClassementResponse;
import com.smartrecruit.dto.OffreRequest;
import com.smartrecruit.dto.OffreResponse;
import com.smartrecruit.entity.Competence;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.User;
import com.smartrecruit.repository.CandidatureRepository;
import com.smartrecruit.repository.ClassementRepository;
import com.smartrecruit.repository.CompetenceRepository;
import com.smartrecruit.repository.OffreRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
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

class OffreServiceTest {

    private final OffreRepository offres = mock(OffreRepository.class);
    private final CandidatureRepository candidatures = mock(CandidatureRepository.class);
    private final CompetenceRepository competences = mock(CompetenceRepository.class);
    private final ClassementRepository classements = mock(ClassementRepository.class);
    private final AuthService auth = mock(AuthService.class);
    private final CvStorageService stockage = mock(CvStorageService.class);
    private final OffreService service = new OffreService(offres, candidatures, competences, classements, auth, stockage);

    private final User recruteur = Donnees.recruteur();
    private final Offre offre = Donnees.offre(recruteur);

    @BeforeEach
    void preparer() {
        when(auth.charger(recruteur.getId())).thenReturn(recruteur);
        when(offres.findById(offre.getId())).thenReturn(Optional.of(offre));
        when(offres.save(any())).thenAnswer(appel -> appel.getArgument(0));
        when(competences.save(any())).thenAnswer(appel -> Donnees.avecId(appel.getArgument(0, Competence.class)));
    }

    @Test
    void creationSansDoublonDeCompetence() {
        OffreResponse creee = service.creer(new OffreRequest(" Développeur ", null, 1,
                List.of("Java", " java ", "Git"), List.of("GIT", "Docker"), null), recruteur.getId());

        assertThat(creee.titre()).isEqualTo("Développeur");
        assertThat(creee.statut()).isEqualTo("ACTIVE");
        assertThat(creee.competencesRequises()).containsExactly("Java", "Git");
        assertThat(creee.competencesSouhaitees()).containsExactly("Docker");
    }

    @Test
    void modificationEtCloture() {
        Competence java = offre.getCompetences().get(0).getCompetence();
        when(competences.findByNomIgnoreCase("Java")).thenReturn(Optional.of(java));

        OffreResponse modifiee = service.modifier(offre.getId(),
                new OffreRequest("Nouveau titre", "Texte", 3, List.of("Java", "Kafka"), null, "CLOTUREE"), recruteur.getId());

        assertThat(modifiee.statut()).isEqualTo("CLOTUREE");
        assertThat(modifiee.competencesRequises()).containsExactly("Java", "Kafka");
        assertThat(modifiee.competencesSouhaitees()).isEmpty();
    }

    @Test
    void suppressionRetireAussiLesCv() {
        when(candidatures.findCheminsCv(offre.getId())).thenReturn(List.of("a.pdf", "b.pdf"));
        service.supprimer(offre.getId(), recruteur.getId());
        verify(offres).delete(offre);
        verify(stockage).supprimer("a.pdf");
        verify(stockage).supprimer("b.pdf");
    }

    @Test
    void autreRecruteurRefuse() {
        assertThatThrownBy(() -> service.supprimer(offre.getId(), UUID.randomUUID()))
                .hasFieldOrPropertyWithValue("errorCode", "ACCES_INTERDIT");
        verify(offres, never()).delete(any());
    }

    @Test
    void consultation() {
        when(offres.findByStatutOrderByCreatedAtDesc("ACTIVE")).thenReturn(List.of(offre));
        when(offres.findByRecruteur_IdOrderByCreatedAtDesc(recruteur.getId())).thenReturn(List.of(offre));
        assertThat(service.lister()).hasSize(1);
        assertThat(service.mesOffres(recruteur.getId())).hasSize(1);
        assertThat(service.trouver(offre.getId()).recruteur()).isEqualTo("Sarra Ben Ali");
        assertThatThrownBy(() -> service.trouver(UUID.randomUUID())).hasFieldOrPropertyWithValue("errorCode", "RESSOURCE_INTROUVABLE");
    }

    @Test
    void filtresDuClassement() {
        when(classements.findByOffre(offre.getId())).thenReturn(List.of(
                ligne("Amine", new BigDecimal("90"), "Java", "Docker"), ligne("Sami", new BigDecimal("50"), "Java"), ligne("Rami", null)));

        assertThat(noms(null, null)).containsExactly("Amine", "Sami", "Rami");
        assertThat(noms(new BigDecimal("50"), null)).containsExactly("Amine", "Sami");
        assertThat(noms(null, " docker ")).containsExactly("Amine");
        assertThat(noms(new BigDecimal("95"), "Java")).isEmpty();
    }

    private List<String> noms(BigDecimal scoreMin, String competence) {
        return service.classement(offre.getId(), scoreMin, competence, recruteur.getId()).stream()
                .map(ClassementResponse::candidat).toList();
    }

    private static ClassementResponse ligne(String nom, BigDecimal score, String... trouvees) {
        return new ClassementResponse(UUID.randomUUID(), nom, "EN_ATTENTE", score == null ? "failed" : "success",
                null, score, null, List.of(trouvees), List.of(), null);
    }
}
