#!/usr/bin/env python3
"""
SmartRecruit — Séance 3 : PoC d'inférence IA autonome
Pipeline : PDF -> texte -> compétences / expérience -> matching -> score validé par Pydantic

Usage (depuis le dossier ai-service) :
  python poc_inference.py
"""
import json
import sys
import time
from pathlib import Path

T0_CHARGEMENT = time.perf_counter()  # le modèle est chargé à l'import
from app.ai_service import AIService, CVNonLisible, EntreeInvalide
from app.schemas import CriteresOffre

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

DATA = Path(__file__).resolve().parent.parent / "data"

# Offre de test : Développeur Java Spring Boot
OFFRE = CriteresOffre(
    competences_requises=["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST"],
    competences_souhaitees=["React", "Kubernetes"],
    experience_min=2,
)

CAS_NOMINAUX = ["cv_fr_01_nominal_java.pdf", "cv_fr_02_synonymes.pdf", "cv_en_dev_java_springboot.pdf"]


def analyser(service: AIService, nom: str, contenu: bytes) -> None:
    print(f"\n--- {nom} ---")
    debut = time.perf_counter()
    try:
        resultat = service.analyze(contenu, OFFRE)
        print(f"[OK] Score          : {resultat.score_global} / 100 -> {resultat.recommandation}")
        print(f"[OK] Trouvées       : {', '.join(resultat.competences_trouvees)}")
        print(f"[OK] Manquantes     : {', '.join(resultat.competences_manquantes) or '-'}")
        print(f"[OK] Latence        : {resultat.latency_ms} ms")
        print(json.dumps(resultat.model_dump(), indent=2, ensure_ascii=False))
    except (CVNonLisible, EntreeInvalide) as erreur:
        latence = int((time.perf_counter() - debut) * 1000)
        print(f"[ERREUR GÉRÉE] {type(erreur).__name__} : {erreur} ({latence} ms) — pas de crash")


if __name__ == "__main__":
    print("=" * 70)
    print("  SMARTRECRUIT — PoC D'INFÉRENCE IA (SÉANCE 3)")
    print("=" * 70)

    service = AIService()
    print(f"[INIT] Modèle : {service.model_name} (chargé en {int((time.perf_counter() - T0_CHARGEMENT) * 1000)} ms)")

    print("\n### TEST 1 — Cas nominaux (vrais CV du dossier data/)")
    for nom in CAS_NOMINAUX:
        analyser(service, nom, (DATA / nom).read_bytes())

    print("\n### TEST 2 — Cas limites")
    analyser(service, "cv_fr_04_scanne.pdf (CV scanné, sans texte)", (DATA / "cv_fr_04_scanne.pdf").read_bytes())
    analyser(service, "fichier vide (0 octet)", b"")

    print("\n" + "=" * 70)
    print("  FIN DES TESTS — PoC OPÉRATIONNEL")
    print("=" * 70)
