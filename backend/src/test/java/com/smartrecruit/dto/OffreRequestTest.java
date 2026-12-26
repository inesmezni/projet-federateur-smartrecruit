package com.smartrecruit.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

// Contraintes des DTO, vérifiées directement sans démarrer Spring
class OffreRequestTest {

    private final Validator validator = Validation.buildDefaultValidatorFactory().getValidator();

    private Set<String> champsInvalides(Object dto) {
        return validator.validate(dto).stream().map(v -> v.getPropertyPath().toString()).collect(Collectors.toSet());
    }

    @Test
    void offreValide() {
        assertThat(champsInvalides(new OffreRequest("Développeur", null, 0, List.of("Java"), null, null))).isEmpty();
    }

    @Test
    void valeursHorsLimites() {
        OffreRequest offre = new OffreRequest("Dev", null, -1, List.of(), null, "INCONNU");
        assertThat(champsInvalides(offre))
                .containsExactlyInAnyOrder("titre", "experienceMin", "competencesRequises", "statut");
    }

    @Test
    void inscriptionInvalide() {
        assertThat(champsInvalides(new RegisterRequest("", "Leila", "pas-un-email", "court")))
                .containsExactlyInAnyOrder("nom", "email", "motDePasse");
    }

    @Test
    void statutDeCandidatureInconnu() {
        assertThat(champsInvalides(new StatutRequest("ACCEPTE"))).containsExactly("statut");
        assertThat(champsInvalides(new StatutRequest("SHORTLIST"))).isEmpty();
    }
}
