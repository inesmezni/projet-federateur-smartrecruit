package com.smartrecruit.service;

import com.smartrecruit.exception.BusinessException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

// Stocke les CV sur disque : seul le chemin est enregistré en base
@Service
public class CvStorageService {

    private static final Logger log = LoggerFactory.getLogger(CvStorageService.class);
    private static final long TAILLE_MAX = 5L * 1024 * 1024;

    private final Path dossier;

    public CvStorageService(@Value("${app.upload-dir}") String dossier) {
        this.dossier = Path.of(dossier).toAbsolutePath().normalize();
    }

    // Vérifie que le fichier est un PDF non vide de 5 Mo maximum et renvoie son contenu
    public byte[] lireEtVerifier(MultipartFile cv) {
        if (cv == null || cv.isEmpty()) {
            throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "CV_VIDE", "Le fichier CV est vide");
        }
        if (cv.getSize() > TAILLE_MAX) {
            throw new BusinessException(HttpStatus.PAYLOAD_TOO_LARGE, "FICHIER_TROP_VOLUMINEUX", "Le CV ne doit pas dépasser 5 Mo");
        }
        try {
            byte[] contenu = cv.getBytes();
            if (contenu.length < 5 || !new String(contenu, 0, 5).equals("%PDF-")) {
                throw new BusinessException(HttpStatus.UNPROCESSABLE_ENTITY, "FORMAT_INVALIDE", "Le CV doit être un fichier PDF");
            }
            return contenu;
        } catch (IOException e) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "LECTURE_IMPOSSIBLE", "Impossible de lire le fichier envoyé");
        }
    }

    // Enregistre le fichier sous un nom aléatoire (évite les noms dangereux) et renvoie son chemin
    public String enregistrer(byte[] contenu) {
        try {
            Files.createDirectories(dossier);
            Path fichier = dossier.resolve(UUID.randomUUID() + ".pdf");
            Files.write(fichier, contenu);
            return fichier.toString();
        } catch (IOException e) {
            throw new IllegalStateException("Impossible d'enregistrer le CV", e);
        }
    }

    public byte[] lire(String chemin) {
        Path fichier = Path.of(chemin).toAbsolutePath().normalize();
        if (!fichier.startsWith(dossier) || !Files.isRegularFile(fichier)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "CV_INTROUVABLE", "Le fichier CV n'est plus disponible");
        }
        try {
            return Files.readAllBytes(fichier);
        } catch (IOException e) {
            throw new IllegalStateException("Impossible de lire le CV", e);
        }
    }

    // Un échec de suppression est journalisé sans bloquer l'opération
    public void supprimer(String chemin) {
        Path fichier = Path.of(chemin).toAbsolutePath().normalize();
        if (!fichier.startsWith(dossier)) return;
        try {
            Files.deleteIfExists(fichier);
        } catch (IOException e) {
            log.warn("CV non supprimé : {}", fichier, e);
        }
    }
}
