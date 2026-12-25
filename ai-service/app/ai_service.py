import os
import time
from typing import Optional

from .extraction import CVNonLisible, extraire_email, extraire_experience, extraire_niveau_etudes, extraire_texte
from .matching import MODEL_NAME, comparer, embeddings_actifs, extraire_competences
from .schemas import CriteresOffre, DetailScore, ProfilExtrait, ResultatAnalyse

TAILLE_MAX = 5 * 1024 * 1024  # 5 Mo


class EntreeInvalide(Exception):
    """Fichier vide ou trop volumineux."""


class AIService:
    """Pipeline d'inférence : PDF -> texte -> profil -> matching -> score validé par Pydantic."""

    def __init__(self):
        # Le modèle d'embeddings est chargé une seule fois (module matching)
        self.version = os.getenv("AI_MODEL_VERSION", "v1.0")
        self.model_name = MODEL_NAME if embeddings_actifs() else "referentiel"

    @staticmethod
    def recommandation(score: float) -> str:
        if score >= 80:
            return "PRIORITAIRE"
        if score >= 50:
            return "A_ETUDIER"
        return "NON_ADAPTE"

    def analyze(self, pdf_bytes: bytes, criteres: CriteresOffre, candidature_id: Optional[str] = None) -> ResultatAnalyse:
        debut = time.perf_counter()

        # 1. Prétraitement : contrôle du fichier puis extraction du texte
        if not pdf_bytes:
            raise EntreeInvalide("Le fichier est vide")
        if len(pdf_bytes) > TAILLE_MAX:
            raise EntreeInvalide("Le CV dépasse 5 Mo")
        texte = extraire_texte(pdf_bytes)  # lève CVNonLisible si scanné ou illisible

        # 2. Extraction du profil
        competences = extraire_competences(texte)
        experience = extraire_experience(texte)
        profil = ProfilExtrait(
            email=extraire_email(texte),
            competences=competences,
            experience_annees=experience,
            niveau_etudes=extraire_niveau_etudes(texte),
        )

        # 3. Matching avec l'offre
        req_ok, req_ko = comparer(criteres.competences_requises, competences)
        souh_ok, souh_ko = comparer(criteres.competences_souhaitees, competences)

        # 4. Score : 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience)
        r_req = len(req_ok) / len(criteres.competences_requises)
        r_souh = len(souh_ok) / len(criteres.competences_souhaitees) if criteres.competences_souhaitees else 1.0
        r_exp = 1.0 if criteres.experience_min == 0 else min(experience / criteres.experience_min, 1.0)
        score = round(100 * (0.6 * r_req + 0.2 * r_souh + 0.2 * r_exp), 1)

        # 5. Validation stricte de la sortie par Pydantic
        return ResultatAnalyse(
            candidature_id=candidature_id,
            profil_extrait=profil,
            score_global=score,
            detail_score=DetailScore(
                competences_requises=round(r_req, 2),
                competences_souhaitees=round(r_souh, 2),
                experience=round(r_exp, 2),
            ),
            competences_trouvees=req_ok + souh_ok,
            competences_manquantes=req_ko + souh_ko,
            recommandation=self.recommandation(score),
            version_modele=f"{self.version}-{self.model_name}",
            latency_ms=int((time.perf_counter() - debut) * 1000),
        )


__all__ = ["AIService", "CVNonLisible", "EntreeInvalide"]
