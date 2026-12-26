"""Fixtures partagées par tous les tests."""
import os

# À définir avant d'importer l'application : le modèle d'embeddings n'est jamais chargé pendant les tests
os.environ["AI_DISABLE_EMBEDDINGS"] = "1"

import pytest  # noqa: E402
from fastapi.testclient import TestClient  # noqa: E402

from app.main import app, service  # noqa: E402
from app.schemas import DetailScore, ProfilExtrait, ResultatAnalyse  # noqa: E402


@pytest.fixture
def client():
    """Client HTTP en mémoire : aucun serveur à démarrer."""
    return TestClient(app)


@pytest.fixture
def mock_ai_service(monkeypatch):
    """Remplace l'inférence par un résultat fixe et garde la trace des appels reçus."""
    appels = []

    def fake_analyze(pdf_bytes, criteres, candidature_id=None):
        appels.append({"pdf": pdf_bytes, "criteres": criteres, "candidature_id": candidature_id})
        return ResultatAnalyse(
            candidature_id=candidature_id,
            profil_extrait=ProfilExtrait(email="mock@test.tn", competences=["Java"], experience_annees=3, niveau_etudes="Bac+5"),
            score_global=98.0,
            detail_score=DetailScore(competences_requises=1, competences_souhaitees=0.9, experience=1),
            competences_trouvees=["Java"],
            competences_manquantes=[],
            recommandation="PRIORITAIRE",
            version_modele="mock-model-v1",
            latency_ms=15,
        )

    monkeypatch.setattr(service, "analyze", fake_analyze)
    return appels
