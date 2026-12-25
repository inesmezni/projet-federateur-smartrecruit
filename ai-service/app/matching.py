import json
import logging
import os
from pathlib import Path
from typing import Dict, List, Tuple

import spacy
from spacy.matcher import PhraseMatcher

logger = logging.getLogger("smartrecruit.matching")

MODEL_NAME = os.getenv("AI_MODEL_NAME", "paraphrase-multilingual-MiniLM-L12-v2")
SEUIL_SIMILARITE = float(os.getenv("AI_SIMILARITY_THRESHOLD", "0.75"))

# Référentiel : nom canonique -> synonymes
_REFERENTIEL: Dict[str, List[str]] = json.loads(
    (Path(__file__).parent / "skills_referentiel.json").read_text(encoding="utf-8")
)
_SYNONYME_VERS_CANONIQUE = {
    syn.lower(): canon for canon, syns in _REFERENTIEL.items() for syn in [canon, *syns]
}

# spaCy : tokenizer multilingue (sans modèle à télécharger) + recherche des synonymes
_nlp = spacy.blank("xx")
_matcher = PhraseMatcher(_nlp.vocab, attr="LOWER")
for canon, syns in _REFERENTIEL.items():
    _matcher.add(canon, [_nlp.make_doc(s) for s in {canon, *syns}])

# Modèle d'embeddings chargé une seule fois au démarrage
_model = None
if os.getenv("AI_DISABLE_EMBEDDINGS") != "1":
    try:
        from sentence_transformers import SentenceTransformer

        _model = SentenceTransformer(MODEL_NAME)
        logger.info("Modèle d'embeddings chargé : %s", MODEL_NAME)
    except Exception as exc:  # modèle indisponible : on garde le référentiel seul
        logger.warning("Embeddings désactivés (%s) : matching par référentiel uniquement", exc)


def embeddings_actifs() -> bool:
    return _model is not None


def canonique(competence: str) -> str:
    return _SYNONYME_VERS_CANONIQUE.get(competence.strip().lower(), competence.strip())


def extraire_competences(texte: str) -> List[str]:
    """Compétences du CV, ramenées à leur nom canonique."""
    doc = _nlp.make_doc(texte)
    trouvees = {_nlp.vocab.strings[match_id] for match_id, _, _ in _matcher(doc)}
    return sorted(trouvees)


def comparer(competences_offre: List[str], competences_cv: List[str]) -> Tuple[List[str], List[str]]:
    """Retourne (trouvées, manquantes) pour une liste de compétences de l'offre."""
    cv_canon = {canonique(c) for c in competences_cv}
    trouvees, manquantes, a_verifier = [], [], []

    for comp in competences_offre:
        if canonique(comp) in cv_canon:
            trouvees.append(comp)
        else:
            a_verifier.append(comp)

    # Matching sémantique pour les compétences non trouvées par le référentiel
    if a_verifier and _model is not None and cv_canon:
        from sentence_transformers import util

        cv_liste = sorted(cv_canon)
        emb_offre = _model.encode(a_verifier, convert_to_tensor=True, normalize_embeddings=True)
        emb_cv = _model.encode(cv_liste, convert_to_tensor=True, normalize_embeddings=True)
        sims = util.cos_sim(emb_offre, emb_cv)
        for i, comp in enumerate(a_verifier):
            (trouvees if float(sims[i].max()) >= SEUIL_SIMILARITE else manquantes).append(comp)
    else:
        manquantes.extend(a_verifier)

    return trouvees, manquantes
