from typing import List, Literal, Optional

from pydantic import BaseModel, Field


class CriteresOffre(BaseModel):
    """Critères de l'offre envoyés par le backend avec le CV."""
    competences_requises: List[str] = Field(..., min_length=1)
    competences_souhaitees: List[str] = Field(default_factory=list)
    experience_min: int = Field(0, ge=0)


class ProfilExtrait(BaseModel):
    email: Optional[str] = None
    competences: List[str]
    experience_annees: int = Field(..., ge=0)
    niveau_etudes: Optional[str] = None


class DetailScore(BaseModel):
    competences_requises: float = Field(..., ge=0, le=1)
    competences_souhaitees: float = Field(..., ge=0, le=1)
    experience: float = Field(..., ge=0, le=1)


class ResultatAnalyse(BaseModel):
    candidature_id: Optional[str] = None
    profil_extrait: ProfilExtrait
    score_global: float = Field(..., ge=0, le=100)
    detail_score: DetailScore
    competences_trouvees: List[str]
    competences_manquantes: List[str]
    recommandation: Literal["PRIORITAIRE", "A_ETUDIER", "NON_ADAPTE"]
    version_modele: str
    latency_ms: int = Field(..., ge=0)


class ErreurAnalyse(BaseModel):
    error_code: str
    message: str
