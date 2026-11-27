# SmartRecruit — Plateforme intelligente de recrutement

> **Projet Fédérateur — Développement Fullstack & Micro-Service IA** · ISIL-3-1 · 2026-2027

SmartRecruit permet aux **recruteurs** de publier des offres d'emploi et de recevoir des candidatures en ligne.

Un **micro-service IA** extrait automatiquement les compétences de chaque CV PDF et calcule un **score d'adéquation explicable** avec l'offre (compétences trouvées / manquantes).

Objectif : réduire le pré-tri des candidatures de plusieurs heures à quelques minutes, **le recruteur gardant la décision finale**.

---

## 👥 Équipe & rôles

| Membre | Rôles |
|---|---|
| **Ines Mezni** (monôme) | Lead Backend & BDD · Lead Micro-Service IA · Lead Frontend & UX · Lead DevOps & Qualité |

> Organisation en monôme : chaque rôle est prioritaire sur la séance qui lui correspond (S2 Conception → S3 IA → S4 Backend → S5 Frontend → S6 QA/CI → S7 Déploiement).

---

## 🧱 Stack technologique

| Couche | Technologie | Rôle |
|---|---|---|
| **Frontend** | React | Interfaces candidat et recruteur, dépôt de CV, affichage du classement IA |
| **Backend principal** | Spring Boot 3 (Java 21) · Spring Security + JWT · Spring Data JPA · Swagger | Logique métier, authentification par rôle, gestion des offres et candidatures, appel du micro-service IA |
| **Micro-service IA** | FastAPI (Python 3.12) · Pydantic · PyMuPDF · spaCy · sentence-transformers | Extraction du texte du CV, extraction des compétences, matching sémantique, score — endpoint `POST /predict` |
| **Base de données** | PostgreSQL 16 | Utilisateurs, offres, compétences, candidatures, historique des analyses IA |
| **DevOps** | Git Flow · GitHub Actions · Docker / Docker Compose | Intégration continue, conteneurisation |

### Architecture

```
┌─────────────┐  REST/JSON  ┌──────────────────────┐  HTTP REST  ┌─────────────────────┐
│  Frontend   │ ──────────▶ │  Backend principal   │ ──────────▶ │   Micro-service IA  │
│   React     │ ◀────────── │  Spring Boot (JWT)   │ ◀────────── │  FastAPI /predict   │
└─────────────┘             └──────────┬───────────┘    JSON     └─────────────────────┘
                                       │ JPA / JDBC
                                ┌──────▼───────┐
                                │ PostgreSQL 16 │
                                └──────────────┘
```

**Flux principal :** le candidat dépose son CV → `POST /api/candidatures` (Spring Boot) → enregistrement → appel `POST /predict` (FastAPI) → résultat JSON → sauvegarde de l'analyse → classement affiché au recruteur.

---

## ⚙️ Prérequis d'installation

| Outil | Version requise | Version installée | Usage |
|---|---|---|---|
| Git | 2.40+ | 2.56.0 | Gestion du code (Git Flow) |
| Java (JDK) | 21 | 21.0.12.1 | Backend Spring Boot |
| Maven | 3.9+ | 3.9.9 | Build du backend |
| Node.js | 20 LTS ou plus | 22.23.5 | Frontend React |
| npm | — | 10.9.9 | Gestion des packages React |
| Python | 3.12 | 3.12.10 | Micro-service IA |
| Docker | 24+ | 29.8.1 | Conteneurisation des services |
| Docker Compose | v2+ | 5.5.1 | Orchestration des services |



---

## 🌿 Branches

| Branche | Rôle |
|---|---|
| `main` | Version stable |
| `develop` | Intégration des fonctionnalités en cours |

---

## 📚 Documentation

- [Fiche de cadrage](docs/fiche_cadrage_projet.md)
- [Backlog produit & matrice MoSCoW](docs/matrice_moscow_backlog.md)
- Backlog Kanban : onglet **Projects** du dépôt
