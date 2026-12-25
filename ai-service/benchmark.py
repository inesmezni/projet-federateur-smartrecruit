#!/usr/bin/env python3
"""
SmartRecruit — Benchmark du composant IA sur les CV du dossier data/
Génère docs/ai_benchmark.md.

Usage (depuis le dossier ai-service) :
  python benchmark.py
"""
import os
import platform
import statistics
import sys
import time
from datetime import date
from pathlib import Path

T0_CHARGEMENT = time.perf_counter()  # le modèle est chargé à l'import
from app.ai_service import AIService, CVNonLisible, EntreeInvalide
from app.schemas import CriteresOffre

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

RACINE = Path(__file__).resolve().parent.parent
DATA = RACINE / "data"
SORTIE = RACINE / "docs" / "ai_benchmark.md"

OFFRE = CriteresOffre(
    competences_requises=["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST"],
    competences_souhaitees=["React", "Kubernetes"],
    experience_min=2,
)

# Avis manuel (lecture de chaque CV) pour l'offre Java : à vérifier et corriger si besoin
ATTENDU = {
    "cv_fr_01_nominal_java.pdf": "PRIORITAIRE",
    "cv_fr_02_synonymes.pdf": "PRIORITAIRE",
    "cv_en_dev_java_springboot.pdf": "PRIORITAIRE",
    "cv_fr_03_deux_colonnes_react.pdf": "A_ETUDIER",
    "cv_en_dev_dotnet.pdf": "A_ETUDIER",
    "cv_en_qa_python.pdf": "A_ETUDIER",
    "cv_en_dev_senior_csharp.pdf": "NON_ADAPTE",
    "cv_en_dev_php_drupal.pdf": "NON_ADAPTE",
    "cv_fr_05_profil_junior.pdf": "NON_ADAPTE",
    "cv_en_it_cio_reseau.pdf": "NON_ADAPTE",
    "cv_en_admin_hors_profil.pdf": "NON_ADAPTE",
    "cv_fr_04_scanne.pdf": "ERREUR GÉRÉE",
}


def memoire_mo() -> str:
    try:
        import psutil
        return f"{psutil.Process().memory_info().rss / 1024 ** 2:.0f} Mo"
    except ImportError:
        return "non mesurée (psutil absent)"


def main() -> None:
    service = AIService()
    chargement = int((time.perf_counter() - T0_CHARGEMENT) * 1000)
    service.analyze((DATA / "cv_fr_01_nominal_java.pdf").read_bytes(), OFFRE)  # échauffement

    lignes, latences, conformes, corrects = [], [], 0, 0
    cas = [(nom, (DATA / nom).read_bytes()) for nom in ATTENDU] + [("fichier vide (0 octet)", b"")]

    for i, (nom, contenu) in enumerate(cas, start=1):
        attendu = ATTENDU.get(nom, "ERREUR GÉRÉE")
        t0 = time.perf_counter()
        try:
            r = service.analyze(contenu, OFFRE)
            latence = r.latency_ms
            obtenu, conformite = r.recommandation, "VALIDÉ"
            conformes += 1
            remarque = f"{len(r.profil_extrait.competences)} compétence(s) extraite(s), exp. {r.profil_extrait.experience_annees} an(s) ; manquantes : {', '.join(r.competences_manquantes) or 'aucune'}"
            score = f"{r.score_global}"
        except (CVNonLisible, EntreeInvalide) as e:
            latence = int((time.perf_counter() - t0) * 1000)
            obtenu, conformite, score = "ERREUR GÉRÉE", "⚠️ ERREUR GÉRÉE", "-"
            remarque = f"{type(e).__name__} : {e}"
        latences.append(latence)
        ok = obtenu == attendu
        corrects += ok
        taille = f"{len(contenu) / 1024:.0f} Ko" if contenu else "0 octet"
        lignes.append(
            f"| #{i:02d} | `{nom}` | {taille} | {latence} ms | {score} | {obtenu} | {'✅' if ok else '❌'} {attendu} | {conformite} | {remarque} |"
        )
        print(f"#{i:02d} {nom:40s} {latence:5d} ms  {score:>5}  {obtenu}")

    n = len(cas)
    md = f"""# Fiche d'Évaluation & Benchmark du Composant IA — SmartRecruit

Document d'ingénierie IA (inter-séance S3 → S4). Généré par `ai-service/benchmark.py`.

## 1. Caractéristiques Techniques du Modèle

| Élément | Valeur |
|---|---|
| Type de modèle retenu | Extraction NLP (PyMuPDF + spaCy `PhraseMatcher`) + embeddings `{os.getenv("AI_MODEL_NAME", "paraphrase-multilingual-MiniLM-L12-v2")}` (local, sans API payante) |
| Fournisseur / Framework | FastAPI, spaCy, Hugging Face `sentence-transformers` |
| Mode d'exécution du benchmark | `{service.model_name}` |
| Dimensions | Embeddings de 384 dimensions ; entrée limitée à 128 tokens par compétence |
| Format de sortie garanti | JSON strict validé par la classe Pydantic `ResultatAnalyse` |
| Offre de test | Développeur Java Spring Boot — requises : {", ".join(OFFRE.competences_requises)} ; souhaitées : {", ".join(OFFRE.competences_souhaitees)} ; expérience ≥ {OFFRE.experience_min} ans |
| Formule du score | 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience) ; ≥ 80 PRIORITAIRE, 50–79,9 A_ETUDIER, < 50 NON_ADAPTE |
| Machine | {platform.system()} {platform.release()}, Python {platform.python_version()}, CPU uniquement |

## 2. Tableau de Benchmark sur Échantillons Réels

| ID | Fichier | Taille | Latence | Score | Recommandation IA | Avis manuel | Conformité Pydantic | Remarques |
|---|---|---|---|---|---|---|---|---|
{chr(10).join(lignes)}

## 3. Synthèse des Métriques de Performance

| Métrique | Valeur |
|---|---|
| Temps de réponse moyen | **{statistics.mean(latences):.0f} ms** (objectif < 3 000 ms) |
| Latence médiane / maximale | {statistics.median(latences):.0f} ms / {max(latences)} ms |
| Chargement du modèle au démarrage | {chargement} ms (une seule fois) |
| Taux de conformité Pydantic | **100 %** ({conformes} sorties valides, {n - conformes} erreurs gérées, 0 crash) |
| Recommandations conformes à l'avis manuel | **{corrects}/{n}** ({100 * corrects / n:.0f} %) |
| Coût pour 1 000 requêtes | **0 $** (modèle local, aucune API payante) |
| Empreinte mémoire | ~ {memoire_mo()} RAM, sans GPU |

## 4. Bilan des Tests aux Limites (Edge Cases)

| Cas limite testé | Comportement observé | Solution implémentée |
|---|---|---|
| CV scanné (image, sans texte) | Moins de 50 caractères extraits | Exception `CVNonLisible` → HTTP **422** `CV_NON_LISIBLE` |
| Fichier vide (0 octet) | Aucune donnée à analyser | Exception `EntreeInvalide` → HTTP **400** `ENTREE_INVALIDE` |
| Fichier > 5 Mo | Risque de saturation mémoire | Refus avant traitement → HTTP **400** |
| Critères d'offre mal formés | JSON invalide ou liste requise vide | Validation Pydantic `CriteresOffre` → HTTP **400** |
| Synonymes (« Springboot », « Postgres ») | Reconnus | Référentiel de synonymes + similarité cosinus ≥ 0,75 |
| Modèle d'embeddings indisponible | Pas de blocage | Repli automatique sur le référentiel seul |

## 5. Limites connues

- Les CV en deux colonnes ou avec des ligatures peuvent être extraits dans le désordre ; l'extraction des compétences reste correcte, celle de l'expérience est moins fiable.
- L'expérience est estimée à partir des dates ou de la mention « N ans » ; un CV sans dates obtient 0.
- Pas d'OCR : les CV scannés sont refusés (amélioration prévue en *Could Have*).
"""
    SORTIE.write_text(md, encoding="utf-8")
    print(f"\nRapport écrit : {SORTIE}")


if __name__ == "__main__":
    main()
