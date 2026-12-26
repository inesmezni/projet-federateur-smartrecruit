import re
import unicodedata
from datetime import date
from typing import Optional

import pymupdf as fitz  # PyMuPDF


class CVNonLisible(Exception):
    """Le PDF ne contient pas de texte exploitable (CV scanné ou vide)."""


def extraire_texte(pdf_bytes: bytes) -> str:
    """Extrait le texte de toutes les pages du PDF."""
    try:
        with fitz.open(stream=pdf_bytes, filetype="pdf") as doc:
            texte = "\n".join(page.get_text() for page in doc)
    except Exception as exc:
        raise CVNonLisible("Fichier PDF invalide") from exc
    texte = normaliser(texte)
    if len(texte.strip()) < 50:
        raise CVNonLisible("Aucun texte exploitable dans le CV")
    return texte


def normaliser(texte: str) -> str:
    """Corrige les défauts courants d'extraction PDF (ligatures, espaces insécables)."""
    texte = unicodedata.normalize("NFKC", texte)
    texte = texte.replace("\u00a0", " ").replace("Â", " ")
    texte = re.sub(r"[ \t]+", " ", texte)
    return texte


def extraire_email(texte: str) -> Optional[str]:
    m = re.search(r"[\w.+-]+@[\w-]+\.[\w.-]+", texte)
    return m.group(0) if m else None


def extraire_experience(texte: str) -> int:
    """Années d'expérience : mention explicite (« 3 ans », « 5 years ») ou périodes de dates."""
    low = texte.lower()
    explicites = [int(n) for n in re.findall(r"(\d{1,2})\s*\+?\s*(?:ans|an|years?|yrs)\b", low)]
    explicites = [n for n in explicites if 0 < n <= 40]

    annee_courante = date.today().year
    periodes = []
    for debut, fin in re.findall(
        r"((?:19|20)\d{2})\s*(?:-|–|à|to|au)\s*(?:[a-zéû]+\.?\s+|\d{2}/)?"
        r"((?:19|20)\d{2}|aujourd'hui|current|present|présent|now)",
        low,
    ):
        fin_annee = annee_courante if not fin[:2].isdigit() else int(fin)
        if 1970 <= int(debut) <= fin_annee <= annee_courante:
            periodes.append((int(debut), fin_annee))
    # Union des périodes : deux postes en parallèle ne comptent pas double
    total_periodes, fin_courante = 0, None
    for debut, fin in sorted(periodes):
        if fin_courante is None or debut > fin_courante:
            total_periodes += fin - debut
            fin_courante = fin
        elif fin > fin_courante:
            total_periodes += fin - fin_courante
            fin_courante = fin
    total_periodes = min(total_periodes, 40)

    # Une mention explicite (« 4 ans d'expérience ») est plus fiable que la somme des périodes
    return max(explicites) if explicites else total_periodes


def extraire_niveau_etudes(texte: str) -> Optional[str]:
    low = texte.lower()
    m = re.search(r"bac\s*\+\s*(\d)", low)
    if m:
        return f"Bac+{m.group(1)}"
    if re.search(r"\b(?:doctorat|ph\.?d)\b", low):
        return "Bac+8"
    if re.search(
        r"\b(?:master(?:'s)?\s+(?:of|en|in|degree|professionnel|recherche)|masters?\s+degree|ingénieur|ingenieur|m\.sc|mba)\b",
        low,
    ):
        return "Bac+5"
    if re.search(r"\b(?:licence|bachelor|b\.sc)\b", low):
        return "Bac+3"
    return None
