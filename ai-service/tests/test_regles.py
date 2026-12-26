"""Tests unitaires des règles métier : lecture du CV et seuils de recommandation."""
import pytest

from app.ai_service import AIService
from app.extraction import extraire_email, extraire_experience, extraire_niveau_etudes
from app.matching import comparer


@pytest.mark.parametrize("score, attendu", [
    (100, "PRIORITAIRE"), (80, "PRIORITAIRE"), (79.9, "A_ETUDIER"), (50, "A_ETUDIER"), (49.9, "NON_ADAPTE"), (0, "NON_ADAPTE"),
])
def test_seuils_de_recommandation(score, attendu):
    assert AIService.recommandation(score) == attendu


@pytest.mark.parametrize("texte, attendu", [
    ("4 ans d'expérience", 4),
    ("5+ years of experience", 5),
    ("Développeur 2018 - 2021", 3),
    ("2015 - 2018 puis 2017 - 2020", 5),  # périodes qui se chevauchent
    ("Aucune date", 0),
], ids=["explicite", "anglais", "periode", "chevauchement", "aucune"])
def test_experience(texte, attendu):
    assert extraire_experience(texte) == attendu


@pytest.mark.parametrize("texte, attendu", [
    ("Bac + 5", "Bac+5"), ("Doctorat en informatique", "Bac+8"), ("Master of Science", "Bac+5"),
    ("Licence informatique", "Bac+3"), ("Autodidacte", None),
])
def test_niveau_etudes(texte, attendu):
    assert extraire_niveau_etudes(texte) == attendu


def test_email():
    assert extraire_email("Contact : leila.m@mail.com, Tunis") == "leila.m@mail.com"
    assert extraire_email("Pas d'adresse") is None


def test_comparer_reconnait_les_synonymes_et_garde_les_noms_de_l_offre():
    trouvees, manquantes = comparer(["java", "Kubernetes"], ["Java"])
    assert trouvees == ["java"]
    assert manquantes == ["Kubernetes"]
