"""Tests de l'API IA avec un service mocké (audit de la séance 6)."""
import json

import pymupdf
import pytest
from pydantic import ValidationError

from app.schemas import CriteresOffre, DetailScore

CRITERES = {"competences_requises": ["Java"], "competences_souhaitees": [], "experience_min": 2}


def envoyer(client, contenu=b"%PDF-factice", criteres=CRITERES, **champs):
    return client.post(
        "/predict",
        files={"cv": ("cv.pdf", contenu, "application/pdf")},
        data={"criteres": json.dumps(criteres), **champs},
    )


def pdf_contenant(texte):
    """Crée un vrai PDF en mémoire."""
    with pymupdf.open() as doc:
        doc.new_page().insert_text((72, 72), texte)
        return doc.tobytes()


def test_health_check(client):
    """GET /health répond 200 avec le statut attendu."""
    reponse = client.get("/health")
    assert reponse.status_code == 200
    assert reponse.json()["status"] == "healthy"
    assert reponse.json()["service"] == "smartrecruit-ai"


def test_analyze_nominal(client, mock_ai_service):
    """Requête valide : 200 et JSON complet. Le 201 est renvoyé par Spring Boot, qui crée la candidature."""
    reponse = envoyer(client, candidature_id="abc-123")
    assert reponse.status_code == 200
    data = reponse.json()
    assert data["candidature_id"] == "abc-123"
    assert data["score_global"] == 98.0
    assert data["recommandation"] == "PRIORITAIRE"
    assert data["latency_ms"] == 15
    assert set(data) >= {"profil_extrait", "detail_score", "competences_trouvees", "competences_manquantes", "version_modele"}


def test_mock_ai_service(client, mock_ai_service):
    """Le mock intercepte l'appel : un contenu que la vraie IA refuse donne toujours le même résultat."""
    reponses = [envoyer(client, contenu=b"pas un pdf").json() for _ in range(2)]
    assert reponses[0] == reponses[1]
    assert reponses[0]["version_modele"] == "mock-model-v1"
    assert len(mock_ai_service) == 2
    assert mock_ai_service[0]["pdf"] == b"pas un pdf"
    assert mock_ai_service[0]["criteres"].competences_requises == ["Java"]


def test_sans_mock_le_meme_contenu_est_refuse(client):
    """Contre-épreuve du test précédent : sans mock, la vraie IA répond 422."""
    assert envoyer(client, contenu=b"pas un pdf").status_code == 422


def test_analyze_validation_error(client, mock_ai_service):
    """Champ obligatoire absent : 422, sans jamais appeler l'IA."""
    reponse = client.post("/predict", data={"criteres": json.dumps(CRITERES)})
    assert reponse.status_code == 422
    assert reponse.json()["detail"][0]["loc"] == ["body", "cv"]
    assert mock_ai_service == []


def test_analyze_texte_trop_court(client):
    """Un vrai PDF dont le texte est trop court est refusé avec un code d'erreur lisible."""
    reponse = envoyer(client, contenu=pdf_contenant("Court"))
    assert reponse.status_code == 422
    assert reponse.json()["error_code"] == "CV_NON_LISIBLE"


@pytest.mark.parametrize("contenu", [b"", b"x" * (5 * 1024 * 1024 + 1)], ids=["vide", "plus de 5 Mo"])
def test_fichier_vide_ou_trop_lourd(client, contenu):
    reponse = envoyer(client, contenu=contenu)
    assert reponse.status_code == 400
    assert reponse.json()["error_code"] == "ENTREE_INVALIDE"


@pytest.mark.parametrize("champs", [
    {"competences_requises": []},
    {"competences_requises": ["Java"], "experience_min": -1},
    {},
], ids=["sans competence", "experience negative", "champ manquant"])
def test_dto_constraints(champs):
    """Le modèle Pydantic refuse les critères hors limites."""
    with pytest.raises(ValidationError):
        CriteresOffre(**champs)


def test_dto_detail_score_entre_0_et_1():
    with pytest.raises(ValidationError):
        DetailScore(competences_requises=1.2, competences_souhaitees=0, experience=0)
