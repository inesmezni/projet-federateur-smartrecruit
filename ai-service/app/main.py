import json
from typing import Optional

from fastapi import FastAPI, File, Form, HTTPException, UploadFile
from fastapi.responses import JSONResponse
from pydantic import ValidationError

from .ai_service import AIService, CVNonLisible, EntreeInvalide
from .matching import MODEL_NAME, embeddings_actifs
from .schemas import CriteresOffre, ErreurAnalyse, ResultatAnalyse

service = AIService()

app = FastAPI(
    title="SmartRecruit — Micro-service IA",
    description="Extraction des compétences d'un CV PDF et calcul d'un score d'adéquation avec une offre.",
    version=service.version,
)


@app.get("/health")
def health():
    return {
        "status": "healthy",
        "service": "smartrecruit-ai",
        "model": MODEL_NAME,
        "embeddings": embeddings_actifs(),
        "version": service.version,
    }


@app.post(
    "/predict",
    response_model=ResultatAnalyse,
    responses={400: {"model": ErreurAnalyse}, 422: {"model": ErreurAnalyse}},
)
async def predict(
    cv: UploadFile = File(..., description="CV au format PDF (5 Mo maximum)"),
    criteres: str = Form(
        ...,
        description='JSON, ex. {"competences_requises": ["Java"], "competences_souhaitees": [], "experience_min": 2}',
    ),
    candidature_id: Optional[str] = Form(None),
):
    try:
        offre = CriteresOffre(**json.loads(criteres))
    except (json.JSONDecodeError, ValidationError) as exc:
        raise HTTPException(status_code=400, detail=f"Critères invalides : {exc}")

    try:
        return service.analyze(await cv.read(), offre, candidature_id or None)
    except EntreeInvalide as exc:
        return JSONResponse(status_code=400, content={"error_code": "ENTREE_INVALIDE", "message": str(exc)})
    except CVNonLisible as exc:
        return JSONResponse(status_code=422, content={"error_code": "CV_NON_LISIBLE", "message": str(exc)})
