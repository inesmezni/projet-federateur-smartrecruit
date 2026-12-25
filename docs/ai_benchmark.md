# Fiche d'Évaluation & Benchmark du Composant IA — SmartRecruit

Document d'ingénierie IA (inter-séance S3 → S4). Généré par `ai-service/benchmark.py`.

## 1. Caractéristiques Techniques du Modèle

| Élément | Valeur |
|---|---|
| Type de modèle retenu | Extraction NLP (PyMuPDF + spaCy `PhraseMatcher`) + embeddings `paraphrase-multilingual-MiniLM-L12-v2` (local, sans API payante) |
| Fournisseur / Framework | FastAPI, spaCy, Hugging Face `sentence-transformers` |
| Mode d'exécution du benchmark | `paraphrase-multilingual-MiniLM-L12-v2` |
| Dimensions | Embeddings de 384 dimensions ; entrée limitée à 128 tokens par compétence |
| Format de sortie garanti | JSON strict validé par la classe Pydantic `ResultatAnalyse` |
| Offre de test | Développeur Java Spring Boot — requises : Java, Spring Boot, PostgreSQL, Docker, Git, REST ; souhaitées : React, Kubernetes ; expérience ≥ 2 ans |
| Formule du score | 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience) ; ≥ 80 PRIORITAIRE, 50–79,9 A_ETUDIER, < 50 NON_ADAPTE |
| Machine | Windows 11, Python 3.12.10, CPU uniquement |

## 2. Tableau de Benchmark sur Échantillons Réels

| ID | Fichier | Taille | Latence | Score | Recommandation IA | Avis manuel | Conformité Pydantic | Remarques |
|---|---|---|---|---|---|---|---|---|
| #01 | `cv_fr_01_nominal_java.pdf` | 45 Ko | 61 ms | 90.0 | PRIORITAIRE | ✅ PRIORITAIRE | VALIDÉ | 16 compétence(s) extraite(s), exp. 4 an(s) ; manquantes : Kubernetes |
| #02 | `cv_fr_02_synonymes.pdf` | 44 Ko | 52 ms | 90.0 | PRIORITAIRE | ✅ PRIORITAIRE | VALIDÉ | 10 compétence(s) extraite(s), exp. 3 an(s) ; manquantes : Kubernetes |
| #03 | `cv_en_dev_java_springboot.pdf` | 29 Ko | 167 ms | 80.0 | PRIORITAIRE | ✅ PRIORITAIRE | VALIDÉ | 24 compétence(s) extraite(s), exp. 3 an(s) ; manquantes : Docker, Kubernetes |
| #04 | `cv_fr_03_deux_colonnes_react.pdf` | 45 Ko | 85 ms | 50.0 | A_ETUDIER | ✅ A_ETUDIER | VALIDÉ | 7 compétence(s) extraite(s), exp. 2 an(s) ; manquantes : Java, Spring Boot, PostgreSQL, Docker, Kubernetes |
| #05 | `cv_en_dev_dotnet.pdf` | 27 Ko | 129 ms | 50.0 | A_ETUDIER | ✅ A_ETUDIER | VALIDÉ | 12 compétence(s) extraite(s), exp. 2 an(s) ; manquantes : Spring Boot, PostgreSQL, Docker, React, Kubernetes |
| #06 | `cv_en_qa_python.pdf` | 34 Ko | 114 ms | 50.0 | A_ETUDIER | ✅ A_ETUDIER | VALIDÉ | 9 compétence(s) extraite(s), exp. 14 an(s) ; manquantes : Java, Spring Boot, Docker, React, Kubernetes |
| #07 | `cv_en_dev_senior_csharp.pdf` | 18 Ko | 100 ms | 40.0 | NON_ADAPTE | ✅ NON_ADAPTE | VALIDÉ | 9 compétence(s) extraite(s), exp. 15 an(s) ; manquantes : Spring Boot, PostgreSQL, Docker, Git, React, Kubernetes |
| #08 | `cv_en_dev_php_drupal.pdf` | 31 Ko | 121 ms | 30.0 | NON_ADAPTE | ✅ NON_ADAPTE | VALIDÉ | 11 compétence(s) extraite(s), exp. 17 an(s) ; manquantes : Spring Boot, PostgreSQL, Docker, Git, REST, React, Kubernetes |
| #09 | `cv_fr_05_profil_junior.pdf` | 44 Ko | 74 ms | 30.0 | NON_ADAPTE | ✅ NON_ADAPTE | VALIDÉ | 2 compétence(s) extraite(s), exp. 1 an(s) ; manquantes : Spring Boot, PostgreSQL, Docker, REST, React, Kubernetes |
| #10 | `cv_en_it_cio_reseau.pdf` | 26 Ko | 32 ms | 20.0 | NON_ADAPTE | ✅ NON_ADAPTE | VALIDÉ | 0 compétence(s) extraite(s), exp. 29 an(s) ; manquantes : Java, Spring Boot, PostgreSQL, Docker, Git, REST, React, Kubernetes |
| #11 | `cv_en_admin_hors_profil.pdf` | 26 Ko | 22 ms | 20.0 | NON_ADAPTE | ✅ NON_ADAPTE | VALIDÉ | 0 compétence(s) extraite(s), exp. 32 an(s) ; manquantes : Java, Spring Boot, PostgreSQL, Docker, Git, REST, React, Kubernetes |
| #12 | `cv_fr_04_scanne.pdf` | 137 Ko | 1 ms | - | ERREUR GÉRÉE | ✅ ERREUR GÉRÉE | ⚠️ ERREUR GÉRÉE | CVNonLisible : Aucun texte exploitable dans le CV |
| #13 | `fichier vide (0 octet)` | 0 octet | 0 ms | - | ERREUR GÉRÉE | ✅ ERREUR GÉRÉE | ⚠️ ERREUR GÉRÉE | EntreeInvalide : Le fichier est vide |

## 3. Synthèse des Métriques de Performance

| Métrique | Valeur |
|---|---|
| Temps de réponse moyen | **74 ms** (objectif < 3 000 ms) |
| Latence médiane / maximale | 74 ms / 167 ms |
| Chargement du modèle au démarrage | 13861 ms (une seule fois) |
| Taux de conformité Pydantic | **100 %** (11 sorties valides, 2 erreurs gérées, 0 crash) |
| Recommandations conformes à l'avis manuel | **13/13** (100 %) |
| Coût pour 1 000 requêtes | **0 $** (modèle local, aucune API payante) |
| Empreinte mémoire | ~ 782 Mo RAM, sans GPU |

## 4. Bilan des Tests aux Limites (Edge Cases)

| Cas limite testé | Comportement observé | Solution implémentée |
|---|---|---|
| CV scanné (image, sans texte) | Moins de 50 caractères extraits | Exception `CVNonLisible` → HTTP **422** `CV_NON_LISIBLE` |
| Fichier vide (0 octet) | Aucune donnée à analyser | Exception `EntreeInvalide` → HTTP **400** `ENTREE_INVALIDE` |
| Fichier > 5 Mo | Risque de saturation mémoire | Refus avant traitement → HTTP **400** |
| Critères d'offre mal formés | JSON invalide ou liste requise vide | Validation Pydantic `CriteresOffre` → HTTP **400** |
| Synonymes (« Springboot », « Postgres ») | Reconnus | Référentiel de synonymes + similarité cosinus ≥ 0,75 |
| Modèle d'embeddings indisponible | Pas de blocage | Repli automatique sur le référentiel seul |

## 5. Limites connues

- Les CV en deux colonnes ou avec des ligatures peuvent être extraits dans le désordre ; l'extraction des compétences reste correcte, celle de l'expérience est moins fiable.
- L'expérience est estimée à partir des dates ou de la mention « N ans » ; un CV sans dates obtient 0.
- Pas d'OCR : les CV scannés sont refusés (amélioration prévue en *Could Have*).
