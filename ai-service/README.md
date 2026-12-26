# Micro-service IA — SmartRecruit

Service FastAPI qui reçoit un CV en PDF et les critères d'une offre, puis renvoie le profil extrait et un score d'adéquation explicable.

## Pipeline

1. **Extraction du texte** du PDF (PyMuPDF) et normalisation. Texte vide → erreur `422 CV_NON_LISIBLE`.
2. **Extraction du profil** : e-mail, années d'expérience, niveau d'études, compétences (spaCy `PhraseMatcher` + référentiel de synonymes `app/skills_referentiel.json`).
3. **Matching** avec l'offre : référentiel d'abord, puis similarité sémantique (`sentence-transformers`, modèle `paraphrase-multilingual-MiniLM-L12-v2`, seuil 0,75) pour les compétences restantes.
4. **Score** = 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience) → `PRIORITAIRE` (≥ 80), `A_ETUDIER` (50 à 79,9), `NON_ADAPTE` (< 50).

## Lancer en local

```bash
cd ai-service
python -m venv .venv
.venv\Scripts\activate          # Windows  (Linux/macOS : source .venv/bin/activate)
pip install -r requirements.txt
uvicorn app.main:app --reload --port 8000
```

Au premier démarrage, le modèle d'embeddings est téléchargé automatiquement (environ 470 Mo). Documentation interactive : http://localhost:8000/docs

## Structure

| Fichier | Rôle |
|---|---|
| `app/ai_service.py` | Classe `AIService` : pipeline d'inférence complet (`analyze`) |
| `app/main.py` | API FastAPI qui utilise `AIService` |
| `app/schemas.py` | Schémas Pydantic (entrée `CriteresOffre`, sortie `ResultatAnalyse`) |
| `poc_inference.py` | PoC autonome de la Séance 3 (3 cas nominaux + 2 cas limites) |
| `benchmark.py` | Benchmark sur les CV de `data/`, génère `docs/ai_benchmark.md` |

## PoC et benchmark

```bash
python poc_inference.py
python benchmark.py
```

## Endpoint `POST /predict`

Requête `multipart/form-data` :

| Champ | Type | Exemple |
|---|---|---|
| `cv` | fichier PDF (5 Mo max.) | `cv_fr_01_nominal_java.pdf` |
| `criteres` | texte JSON | `{"competences_requises": ["Java", "Spring Boot", "PostgreSQL", "Docker", "Git", "REST"], "competences_souhaitees": ["React", "Kubernetes"], "experience_min": 2}` |
| `candidature_id` | texte (optionnel) | `55555555-0000-0000-0000-000000000002` |

| Code | Cas |
|---|---|
| `200` | Analyse réussie (JSON validé par Pydantic) |
| `400` | Critères invalides, fichier vide ou trop lourd |
| `422` | CV non lisible (scanné ou vide) |

## Tests

```bash
pip install -r requirements-dev.txt
ruff check .
pytest -v --cov=app
```

| Fichier | Contenu |
|---|---|
| `tests/conftest.py` | Client HTTP en mémoire et mock de `service.analyze` |
| `tests/test_api.py` | API avec l'IA mockée : santé, cas nominal, rejets 400 et 422, contraintes Pydantic |
| `tests/test_regles.py` | Règles métier : seuils, expérience, diplôme, e-mail |
| `tests/test_predict.py` | Pipeline réel sur les CV du dossier `data/`, sans le modèle d'embeddings |
