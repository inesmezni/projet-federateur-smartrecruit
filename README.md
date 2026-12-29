# SmartRecruit — Plateforme intelligente de recrutement

[![CI Status](https://github.com/inesmezni/projet-federateur-smartrecruit/actions/workflows/ci.yml/badge.svg)](https://github.com/inesmezni/projet-federateur-smartrecruit/actions/workflows/ci.yml)

> **Projet Fédérateur — Développement Fullstack & Micro-Service IA** · ISIL-3-1 · 2026-2027

SmartRecruit permet aux **recruteurs** de publier des offres d'emploi et de recevoir des candidatures en ligne.
Un **micro-service IA** extrait automatiquement les compétences de chaque CV PDF et calcule un **score d'adéquation explicable** avec l'offre (compétences trouvées / manquantes).
Objectif : réduire le pré-tri des candidatures de plusieurs heures à quelques minutes, **le recruteur gardant la décision finale**.

**🌐 Application en ligne :** https://stunning-potato-4jq75qj9v7j6379q4-3000.app.github.dev (hébergée sur GitHub Codespaces)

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
| **DevOps** | Git Flow · GitHub Actions · Docker / Docker Compose | Intégration continue, conteneurisation, mise en ligne sur GitHub Codespaces |

### Architecture

![Architecture technique de SmartRecruit](docs/architecture.svg)

**Flux principal :** ① le candidat dépose son CV → `POST /api/v1/analyze` (Spring Boot) · ② appel `POST /predict` (FastAPI) · ③ résultat JSON · ④ sauvegarde de l'analyse (PostgreSQL) · ⑤ classement affiché au recruteur.

---

## ⚙️ Prérequis d'installation

Pour lancer l'application, Docker suffit. Les autres outils servent au développement.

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

## ✅ Qualité et intégration continue

Le pipeline [ci.yml](.github/workflows/ci.yml) s'exécute à chaque push ou pull request vers `main` et `develop`.

| Partie | Analyse statique | Tests | Couverture mesurée (minimum 70 %) |
|---|---|---|---|
| Micro-service IA | Ruff | 35 tests Pytest, IA mockée avec `monkeypatch` | 93 % |
| Backend | Checkstyle | 46 tests JUnit 5, `AiClient` mocké avec Mockito | 80 % (JaCoCo) |
| Frontend | — | Build de production | — |

```bash
# Micro-service IA (environnement virtuel activé)
cd ai-service
pip install -r requirements-dev.txt
ruff check .
pytest -v --cov=app

# Backend : Checkstyle, tests et couverture (rapport : target/site/jacoco/index.html)
cd backend
mvn verify
```

Les tests n'ont besoin ni de la base, ni du vrai modèle d'IA, ni du réseau.

## 🐳 Installation : toute l'application en une commande

Seul Docker est nécessaire.

```bash
git clone https://github.com/inesmezni/projet-federateur-smartrecruit.git
cd projet-federateur-smartrecruit
cp .env.example .env        # puis définir POSTGRES_PASSWORD et JWT_SECRET (32 caractères minimum)
docker compose up --build
```

Le site est sur http://localhost:3000. Le premier démarrage télécharge PyTorch et le modèle d'IA : il est long, les suivants sont rapides.

| Compte de démonstration | Mot de passe |
|---|---|
| Recruteur : `sarra.recruteur@smartrecruit.tn` | `Password123!` |
| Candidat : à créer sur la page d'inscription | |

| Fichier | Usage |
|---|---|
| `docker-compose.yml` | Application complète : base, IA, backend, frontend |
| `docker-compose.prod.yml` | À ajouter au précédent pour un serveur permanent : HTTPS avec Caddy (préparé, non utilisé actuellement) |
| `docker-compose.dev.yml` | Base et Adminer seuls, pour développer |

Mise en ligne pas à pas : [docs/deploiement.md](docs/deploiement.md).

### Développer sans conteneuriser le code

```bash
docker compose -f docker-compose.dev.yml up -d                                    # base et Adminer
cd ai-service && pip install -r requirements.txt && uvicorn app.main:app --port 8000
cd backend && mvn spring-boot:run                                                 # http://localhost:8080/docs
cd frontend && npm install && npm run dev                                         # http://localhost:5173
```

Chaque commande `cd` part de la racine du projet, dans un terminal séparé.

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
- [Architecture et modèle de données](docs/architecture.md)
- [Benchmark du composant IA](docs/ai_benchmark.md)
- [Mise en ligne](docs/deploiement.md)
- [Diaporama de soutenance](docs/soutenance/diaporama.pdf)
- Backlog Kanban : onglet **Projects** du dépôt
