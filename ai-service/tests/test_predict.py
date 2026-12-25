import json
import os
from pathlib import Path

os.environ.setdefault("AI_DISABLE_EMBEDDINGS", "1")  # tests rapides, sans télécharger le modèle

from fastapi.testclient import TestClient  # noqa: E402

from app.main import app  # noqa: E402

client = TestClient(app)
DATA = Path(__file__).resolve().parents[2] / "data"
CRITERES = json.dumps({
    "competences_requises": ["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST"],
    "competences_souhaitees": ["React", "Kubernetes"],
    "experience_min": 2,
})


def analyser(nom_fichier, criteres=CRITERES):
    with open(DATA / nom_fichier, "rb") as f:
        return client.post("/predict", files={"cv": (nom_fichier, f, "application/pdf")}, data={"criteres": criteres})


def test_health():
    assert client.get("/health").json()["status"] == "ok"


def test_cas_nominal_profil_java():
    r = analyser("cv_fr_01_nominal_java.pdf")
    assert r.status_code == 200
    body = r.json()
    assert body["score_global"] == 90.0
    assert body["recommandation"] == "PRIORITAIRE"
    assert "Kubernetes" in body["competences_manquantes"]


def test_synonymes_reconnus():
    body = analyser("cv_fr_02_synonymes.pdf").json()
    for competence in ["Spring Boot", "PostgreSQL", "Docker", "REST"]:
        assert competence in body["competences_trouvees"]


def test_profil_non_adapte():
    body = analyser("cv_fr_05_profil_junior.pdf").json()
    assert body["recommandation"] == "NON_ADAPTE"


def test_cv_scanne_renvoie_422():
    r = analyser("cv_fr_04_scanne.pdf")
    assert r.status_code == 422
    assert r.json()["error_code"] == "CV_NON_LISIBLE"


def test_criteres_invalides_renvoient_400():
    r = analyser("cv_fr_01_nominal_java.pdf", criteres='{"competences_requises": []}')
    assert r.status_code == 400
