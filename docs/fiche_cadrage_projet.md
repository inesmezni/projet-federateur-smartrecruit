# Fiche de Cadrage Express — Projet Fédérateur

## 1. Identité du Projet

* **Nom du projet :** SmartRecruit
* **Origine du projet :** [x] Nouveau projet from scratch  |  [ ] Projet existant réutilisé (Projet Fédérateur N-1 / Autre)
* **Pitch en une phrase :** **SmartRecruit** : une application permettant aux **recruteurs** de **trier les candidatures reçues sur leurs offres** grâce à **une IA qui extrait les compétences de chaque CV et calcule un score d'adéquation explicable**, afin de **réduire le pré-tri d'une offre de plusieurs heures à quelques minutes**.
* **Membres de l'équipe (1 à 4) & Répartition des rôles :**
  1. *Mezni, Ines* (monôme) — **Rôles :**
     * Lead Backend Principal & BDD (Spring Boot / PostgreSQL)
     * Lead Micro-Service IA (FastAPI / Python)
     * Lead Frontend & UX (React)
     * Lead DevOps, Intégration & Qualité (Git Flow, GitHub Actions, Docker)

  > Organisation en monôme : chaque rôle est prioritaire sur la séance qui lui correspond dans le cycle de vie (S2 Conception → S3 IA → S4 Backend → S5 Frontend → S6 QA/CI → S7 Déploiement).

---

## 2. Problématique Métier & Utilisateurs Cibles

* **Quel est le problème concret à résoudre ?**
  Dans une PME ou une ESN, un recruteur reçoit **80 à 150 CV par offre**, en PDF et dans des mises en page très différentes. Il doit les lire un par un pour repérer les compétences, l'expérience et le diplôme, à raison de **3 à 5 minutes par CV**. Ce tri manuel est **subjectif et non traçable** : deux recruteurs ne retiennent pas les mêmes profils, et la fatigue fait écarter de bons candidats à cause de la forme du CV plutôt que de son contenu. Côté candidat, l'absence de retour rend le processus opaque.

  > **Proposition de valeur mesurable :** à 3-5 minutes par CV, le pré-tri manuel d'une offre de 80 à 150 candidatures représente **4 à 12 heures** de lecture. SmartRecruit produit un classement explicable dès le dépôt du CV : le recruteur ne relit en détail que les profils pertinents.

* **Qui sont les utilisateurs finaux (Personas) ?**
  * *Persona primaire :* **Sarra, chargée de recrutement** dans une ESN, qui gère une dizaine d'offres par mois et doit produire rapidement une shortlist pour les managers techniques.
  * *Persona secondaire :* **Le candidat**, qui consulte les offres, dépose son CV et suit l'état de sa candidature.

---

## 3. Rôle Précis de la Brique IA (Anti-Gadget)

* **Pourquoi l'IA est-elle indispensable ici (et non un simple algorithme déterministe) ?**
  Un CV est un **texte non structuré** : les sections, l'ordre et le vocabulaire changent d'un candidat à l'autre, et une même compétence s'écrit de plusieurs façons (« Spring Boot », « SpringBoot », « Spring »). Un filtre SQL ou une recherche par mot-clé exact rate ces variantes et ne mesure pas la **proximité sémantique** entre un profil et une offre. Le micro-service IA fait de l'**extraction structurée** (CV → JSON typé), puis un **matching sémantique**. Il produit un score **explicable** (compétences trouvées / manquantes), **persisté en base** et réutilisé dans l'application.
  > L'IA est une **aide à la décision** : elle classe, mais c'est le recruteur qui décide (shortlist / refus). Le score ne prend en compte **aucun critère personnel** (âge, genre, photo, nationalité).

* **Type d'approche IA envisagée :**
  [ ] RAG (Retrieval-Augmented Generation avec base vectorielle)
  [ ] Modèle d'apprentissage automatique supervisé (Scikit-Learn / XGBoost)
  [x] Modèle de Deep Learning pré-entraîné (Hugging Face Transformers)
  [ ] Agent LLM avec appel d'outils structurés (Tool Calling / Function Calling)

  > Catégorie du gabarit Séance 1 : **Extraction NLP** — CV non structuré → schéma JSON strict validé par Pydantic. Modèle pré-entraîné utilisé uniquement en inférence, **sans réentraînement**.

  **Pipeline :**

1. **Extraction du texte** du PDF (PyMuPDF), avec détection des CV sans texte.
2. **Extraction NLP du profil** : e-mail, années d'expérience, niveau d'études et compétences candidates (spaCy + règles).
3. **Matching sémantique** : chaque compétence candidate est encodée avec `sentence-transformers` (modèle multilingue `paraphrase-multilingual-MiniLM-L12-v2`) et comparée par **similarité cosinus** aux compétences de l'offre et au référentiel de synonymes. Une compétence de l'offre est **trouvée** si la similarité dépasse **0,75** (seuil v1, calibré sur le jeu de test). C'est ce qui permet de reconnaître « Spring » ≈ « Spring Boot » ou « Postgres » ≈ « PostgreSQL ».
4. **Calcul du score** pondéré, puis validation de la sortie par Pydantic.

* **Formule du score (v1) :**

| Composante | Calcul | Poids |
|---|---|:---:|
| Compétences requises | nb trouvées / nb requises | 0,6 |
| Compétences souhaitées | nb trouvées / nb souhaitées | 0,2 |
| Expérience | min(années du candidat / années minimales ; 1) | 0,2 |

  **score_global = 100 × (0,6 × requises + 0,2 × souhaitées + 0,2 × expérience)**

| Score | Recommandation |
|---|---|
| ≥ 80 | `PRIORITAIRE` |
| 50 à 79,9 | `A_ETUDIER` |
| < 50 | `NON_ADAPTE` |

* **Données exploitées (Data Source) :**
  * Dataset public **Kaggle « Resume Dataset »** (`snehaanbhawal/resume-dataset`) : plus de 2 400 CV en PDF et en texte, classés par catégorie métier. Utilisé pour tester l'extraction et calibrer le seuil de similarité (CV en anglais).
  * Une quinzaine de **CV d'exemple anonymisés en français**, couvrant les cas nominaux et les cas limites (CV scanné, mise en page en colonnes, synonymes, CV vide).
  * **Référentiel de compétences** (fichier JSON avec synonymes, ex. `"PostgreSQL": ["Postgres", "PSQL"]`) maintenu dans le micro-service.
  * **Offres d'emploi** saisies par le recruteur dans l'application.

* **Entrées et Sorties de l'IA :**
  * *Entrée (Input) :* le CV PDF (1 à 3 pages) + les critères de l'offre (compétences requises, compétences souhaitées, expérience minimale).
  * *Sortie (Output) :* JSON structuré contenant le profil extrait, un **score d'adéquation (0-100)** avec son détail, les **compétences trouvées et manquantes**, et une **recommandation**.

  Exemple — offre avec 6 compétences requises (Java, Spring Boot, PostgreSQL, Docker, Git, REST), 2 souhaitées (React, Kubernetes) et 2 ans d'expérience minimum :

  ```json
  {
    "candidature_id": 42,
    "profil_extrait": {
      "email": "candidat@mail.com",
      "competences": ["Java", "Spring Boot", "Docker", "Git", "REST", "React"],
      "experience_annees": 3,
      "niveau_etudes": "Bac+5"
    },
    "score_global": 79.8,
    "detail_score": {
      "competences_requises": 0.83,
      "competences_souhaitees": 0.50,
      "experience": 1.0
    },
    "competences_trouvees": ["Java", "Spring Boot", "Docker", "Git", "REST", "React"],
    "competences_manquantes": ["PostgreSQL", "Kubernetes"],
    "recommandation": "A_ETUDIER",
    "version_modele": "v1.0"
  }
  ```

  Vérification : 100 × (0,6 × 5/6 + 0,2 × 1/2 + 0,2 × 1) = 100 × (0,498 + 0,10 + 0,20) = **79,8** → `A_ETUDIER`.

---

## 4. Architecture Technique Cible

* **Frontend :** React
* **Backend Principal (Gestion métier & BDD) :** Spring Boot 3 (Java 21) — API REST, Spring Security + JWT, Spring Data JPA, documentation Swagger
* **Micro-Service IA (Service d'inférence dédié) :** FastAPI (Python 3.12) — endpoint `POST /predict`, DTOs Pydantic stricts
* **Base de Données :** PostgreSQL 16 (Docker) — utilisateurs, offres, compétences, candidatures, analyses IA (historique des scores)
* **Protocole d'échange Back <-> IA :** requête HTTP REST / JSON synchrone (Spring Boot → FastAPI)
* **Conteneurisation :** Docker Compose dès la Séance 2 pour PostgreSQL, étendu jusqu'à la stack complète (React + Spring Boot + FastAPI + PostgreSQL) en Séance 7

![Architecture technique cible de SmartRecruit](architecture.png)

*Figure 1 — Architecture technique cible de SmartRecruit*

**Flux principal (numéros du schéma) :**

1. Le candidat dépose son CV (React) → `POST /api/candidatures` (Spring Boot), qui enregistre la candidature.
2. Le backend appelle le micro-service IA : `POST /predict` avec le CV et les critères de l'offre.
3. Le micro-service renvoie le JSON du résultat.
4. Le backend sauvegarde l'analyse dans PostgreSQL.
5. Le recruteur consulte le classement des candidats dans React.

---

## 5. Périmètre Fonctionnel (Matrice MoSCoW - Version Initiale)

### Must Have (MVP — Fonctionnel à la Séance 5)
1. **Authentification par rôle et gestion des offres** : connexion recruteur / candidat (JWT) ; le recruteur crée, modifie et supprime une offre avec ses compétences requises et souhaitées.
2. **Dépôt de CV et analyse automatique par l'IA** : le candidat postule avec un CV PDF, analysé automatiquement dès son dépôt.
3. **Classement des candidats** : pour chaque offre, le recruteur voit la liste triée par score avec les compétences trouvées et manquantes, et le détail de chaque candidat.

### Should Have (Fonctionnalités secondaires Séance 6)
1. Gestion du statut des candidatures (shortlist / refusé) et filtres (score minimum, compétence).
2. Exportation de la shortlist d'une offre au format PDF.

### Could Have (Bonus si avance)
1. Suivi de l'état de ses candidatures par le candidat.
2. Recherche d'offres par mot-clé ou compétence.
3. OCR pour les CV scannés.

### Won't Have (Explicitement exclu des 7 semaines)
1. Système de paiement et abonnement Stripe.
2. Application mobile native iOS/Android.
3. Réentraînement d'un LLM, entretien vidéo ou chatbot de recrutement.
4. Espace administrateur et tableau de bord statistique avancé (le compte recruteur est créé par un script d'initialisation).

---

## 6. Analyse des Risques Préliminaires

| Risque identifié | Niveau | Solution de mitigation prévue |
|:---|:---:|:---|
| CV PDF scannés (image sans texte) ou mal formatés | Moyen | Texte vide détecté → erreur contrôlée `422` « CV non lisible » sans bloquer la candidature · OCR en option (Could Have) |
| Compétences mal reconnues (synonymes, langue FR/EN) | Moyen | Référentiel de compétences avec synonymes + modèle d'embeddings multilingue · seuil de similarité calibré sur des CV d'exemple |
| Temps de latence de l'inférence IA | Moyen | Modèle léger chargé une seule fois au démarrage du service · indicateur de chargement côté front · analyse lancée après l'enregistrement de la candidature |
| Biais du classement / équité envers les candidats | Moyen | Décision finale humaine et score explicable (voir section 3) |
| Indisponibilité du micro-service IA | Faible | Candidature enregistrée avec le statut « analyse en attente » · relance manuelle de l'analyse |

---

## 7. Décision de l'Enseignant (Heure 3)

* **Note obtenue (sur 20) :** ______ / 20
* **Statut :** [ ] Validé  |  [ ] Réajustement requis  |  [ ] Refusé
* **Points forts :**
* **Modifications demandées :**
