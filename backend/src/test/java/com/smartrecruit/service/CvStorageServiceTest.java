package com.smartrecruit.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CvStorageServiceTest {

    @TempDir Path racine;
    private CvStorageService service;

    @BeforeEach
    void preparer() {
        service = new CvStorageService(racine.resolve("cv").toString());
    }

    private void refuse(byte[] contenu, String errorCode) {
        assertThatThrownBy(() -> service.lireEtVerifier(new MockMultipartFile("cv", contenu)))
                .hasFieldOrPropertyWithValue("errorCode", errorCode);
    }

    @Test
    void refuseLesFichiersInvalides() {
        refuse(new byte[0], "CV_VIDE");
        refuse("pas un pdf".getBytes(), "FORMAT_INVALIDE");
        refuse(new byte[5 * 1024 * 1024 + 1], "FICHIER_TROP_VOLUMINEUX");
    }

    @Test
    void enregistreLitEtSupprime() {
        byte[] pdf = service.lireEtVerifier(new MockMultipartFile("cv", "%PDF-1.7".getBytes()));
        String chemin = service.enregistrer(pdf);
        assertThat(service.lire(chemin)).isEqualTo(pdf);

        service.supprimer(chemin);
        assertThatThrownBy(() -> service.lire(chemin)).hasFieldOrPropertyWithValue("errorCode", "CV_INTROUVABLE");
    }

    @Test
    void nAccedePasAuxFichiersHorsDuDossier() throws Exception {
        Path secret = Files.writeString(racine.resolve("secret.txt"), "secret");
        assertThatThrownBy(() -> service.lire(secret.toString())).hasFieldOrPropertyWithValue("errorCode", "CV_INTROUVABLE");
        service.supprimer(secret.toString());
        assertThat(secret).exists();
    }
}
