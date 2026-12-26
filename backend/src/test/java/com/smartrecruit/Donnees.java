package com.smartrecruit;

import com.smartrecruit.entity.Candidature;
import com.smartrecruit.entity.Competence;
import com.smartrecruit.entity.Offre;
import com.smartrecruit.entity.OffreCompetence;
import com.smartrecruit.entity.User;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.UUID;

// Objets de test : les identifiants, normalement générés par la base, sont fixés ici
public final class Donnees {

    private Donnees() { }

    public static <T> T avecId(T entite) {
        ReflectionTestUtils.setField(entite, "id", UUID.randomUUID());
        return entite;
    }

    public static User recruteur() {
        return avecId(new User("sarra@test.tn", "hash", "Ben Ali", "Sarra", "RECRUTEUR"));
    }

    public static User candidat() {
        return avecId(new User("amine@test.tn", "hash", "Kacem", "Amine", "CANDIDAT"));
    }

    // Offre Java (requise) et Docker (souhaitée), 2 ans d'expérience
    public static Offre offre(User recruteur) {
        Offre offre = avecId(new Offre(recruteur, "Développeur Java", "API REST", (short) 2));
        offre.ajouterCompetence(avecId(new Competence("Java")), OffreCompetence.REQUISE);
        offre.ajouterCompetence(avecId(new Competence("Docker")), OffreCompetence.SOUHAITEE);
        return offre;
    }

    public static Candidature candidature(User candidat, Offre offre) {
        return avecId(new Candidature(candidat, offre, "cv.pdf", "uploads/cv/test.pdf", 100));
    }
}
