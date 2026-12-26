# Architecture & Modèle de Données — SmartRecruit

> Document de conception technique — Séance 2 (Architecture système, modélisation des données, Docker).

---

## 1. Architecture système (C4 — niveau Container)

![Architecture technique de SmartRecruit](architecture.svg)

*Figure 1 — Conteneurs de SmartRecruit et flux principal (numérotés de 1 à 5).*

| Conteneur | Technologie | Responsabilité |
|---|---|---|
| **Frontend** | React | Interfaces candidat et recruteur : offres, dépôt du CV, classement des candidats |
| **Backend principal** | Spring Boot 3 (Java 21) | Logique métier, authentification JWT, gestion des offres et candidatures, appel du service IA |
| **Micro-service IA** | FastAPI (Python 3.12) | Inférence : extraction du CV, matching sémantique, score — endpoint `POST /predict` |
| **Base de données** | PostgreSQL 16 + pgvector (Docker) | Persistance des utilisateurs, offres, candidatures et analyses IA |

### Architecture en couches du backend (Controller → Service → Repository)

| Couche | Rôle dans SmartRecruit |
|---|---|
| **Controller** | Routes REST (`/api/offres`, `/api/candidatures`…), validation des DTO, codes HTTP |
| **Service** | Règles de gestion (une candidature par offre, droits par rôle), appel HTTP au service IA, coordination BDD ↔ IA |
| **Repository** | Accès aux données via Spring Data JPA, transactions |

> **Règle d'or :** le contrôleur ne parle jamais directement à la base de données ; tout passe par la couche Service.

### Isolation de la brique IA
- Le micro-service IA est **sans état** : il ne se connecte **pas** à la base de données. Il reçoit le CV et les critères de l'offre, et renvoie un JSON validé par Pydantic.
- **Seul le backend** écrit le résultat dans `ai_analyses`. Le service IA peut ainsi être remplacé ou mis à jour (nouvelle version de modèle) sans toucher au schéma.
- **Appel synchrone** (`POST /predict`, délai maximal 10 s) : l'inférence d'un CV prend quelques secondes, le mode asynchrone n'est donc pas nécessaire. En cas d'échec, l'analyse est enregistrée avec `status = 'failed'` et la candidature est conservée.

---

## 2. Diagramme Entités-Relations (ERD)

```mermaid
erDiagram
    USERS ||--o{ OFFRES : "publie"
    USERS ||--o{ CANDIDATURES : "depose"
    OFFRES ||--o{ CANDIDATURES : "recoit"
    OFFRES ||--o{ OFFRE_COMPETENCES : "exige"
    COMPETENCES ||--o{ OFFRE_COMPETENCES : "est_exigee_par"
    CANDIDATURES ||--o{ AI_ANALYSES : "est_analysee_par"
    USERS |o--o{ USER_ACTIONS_LOG : "genere"

    USERS {
        uuid id PK "Identifiant unique"
        varchar email UK "E-mail de connexion"
        varchar hashed_password "Hash BCrypt"
        varchar nom "Nom"
        varchar prenom "Prenom"
        varchar role "CANDIDAT ou RECRUTEUR"
        timestamptz created_at "Date de creation"
        timestamptz updated_at "Derniere modification"
    }

    OFFRES {
        uuid id PK "Identifiant de l offre"
        uuid recruteur_id FK "Recruteur auteur"
        varchar titre "Intitule du poste"
        text description "Description du poste"
        smallint experience_min "Annees d experience minimales"
        varchar statut "ACTIVE ou CLOTUREE"
        timestamptz created_at "Date de creation"
        timestamptz updated_at "Derniere modification"
    }

    COMPETENCES {
        uuid id PK "Identifiant"
        varchar nom UK "Nom de la competence"
        timestamptz created_at "Date d ajout"
    }

    OFFRE_COMPETENCES {
        uuid offre_id PK,FK "Offre"
        uuid competence_id PK,FK "Competence"
        varchar type "REQUISE ou SOUHAITEE"
    }

    CANDIDATURES {
        uuid id PK "Identifiant"
        uuid candidat_id FK "Candidat"
        uuid offre_id FK "Offre visee"
        varchar cv_file_name "Nom original du CV"
        varchar cv_file_path "Chemin du PDF sur disque"
        int cv_file_size_bytes "Taille, 5 Mo maximum"
        varchar statut "EN_ATTENTE, SHORTLIST, REFUSE"
        timestamptz statut_updated_at "Date du dernier changement de statut"
        timestamptz created_at "Date de depot"
        timestamptz updated_at "Derniere modification"
    }

    AI_ANALYSES {
        uuid id PK "Identifiant de l analyse"
        uuid candidature_id FK "Candidature analysee"
        varchar model_version "Version du modele IA"
        varchar status "pending, success, failed"
        numeric score_global "Score 0 a 100"
        jsonb structured_output "Sortie JSON complete validee"
        varchar error_code "Cause de l echec"
        int latency_ms "Duree de l inference"
        timestamptz created_at "Date de l analyse"
    }

    USER_ACTIONS_LOG {
        uuid id PK "Identifiant du log"
        uuid user_id FK "Auteur de l action"
        varchar action_type "Type d action"
        uuid entity_id "Objet concerne"
        jsonb details "Details de l action"
        timestamptz created_at "Horodatage"
    }
```

### Cardinalités

| Relation | Cardinalité | Justification |
|---|---|---|
| `users` → `offres` | 1,n | Un recruteur publie plusieurs offres ; une offre a un seul auteur |
| `users` → `candidatures` | 1,n | Un candidat postule à plusieurs offres |
| `offres` → `candidatures` | 1,n | Une offre reçoit plusieurs candidatures |
| `offres` ↔ `competences` | **n,m** | Une offre exige plusieurs compétences, et une compétence apparaît dans plusieurs offres : table d'association `offre_competences`, avec l'attribut `type` (REQUISE / SOUHAITEE) |
| `candidatures` → `ai_analyses` | 1,n | Une candidature peut être analysée plusieurs fois (relance après échec, nouvelle version du modèle) : **historique complet** des inférences |
| `users` → `user_actions_log` | 0,n | Journal d'audit ; le log est conservé même si le compte est supprimé |

---

## 3. Dictionnaire des données

### Table `users`
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY`, `DEFAULT gen_random_uuid()` | Identifiant unique |
| `email` | VARCHAR(255) | NON | `UNIQUE` (indexé) | Identifiant de connexion |
| `hashed_password` | VARCHAR(255) | NON | — | Hash BCrypt du mot de passe |
| `nom`, `prenom` | VARCHAR(100) | NON | — | Identité |
| `role` | VARCHAR(20) | NON | `CHECK (role IN ('CANDIDAT','RECRUTEUR'))` | Habilitation |
| `created_at`, `updated_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` (+ trigger) | Horodatage |

### Table `offres`
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY` | Identifiant |
| `recruteur_id` | UUID | NON | `FOREIGN KEY (users.id) ON DELETE CASCADE`, indexé | Auteur de l'offre |
| `titre` | VARCHAR(150) | NON | — | Intitulé du poste |
| `description` | TEXT | OUI | — | Description |
| `experience_min` | SMALLINT | NON | `DEFAULT 0`, `CHECK (>= 0)` | Expérience minimale (années) |
| `statut` | VARCHAR(20) | NON | `CHECK (statut IN ('ACTIVE','CLOTUREE'))` | État de l'offre |
| `created_at`, `updated_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` | Horodatage |

### Table `competences`
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY` | Identifiant |
| `nom` | VARCHAR(100) | NON | `UNIQUE` | Nom canonique (ex. « PostgreSQL ») |
| `created_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` | Date d'ajout |

### Table `offre_competences` (association n,m)
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `offre_id` | UUID | NON | `PK`, `FOREIGN KEY (offres.id) ON DELETE CASCADE` | Offre |
| `competence_id` | UUID | NON | `PK`, `FOREIGN KEY (competences.id) ON DELETE RESTRICT`, indexé | Compétence |
| `type` | VARCHAR(10) | NON | `CHECK (type IN ('REQUISE','SOUHAITEE'))` | Nature de l'exigence |

### Table `candidatures`
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY` | Identifiant |
| `candidat_id` | UUID | NON | `FOREIGN KEY (users.id) ON DELETE CASCADE` | Candidat |
| `offre_id` | UUID | NON | `FOREIGN KEY (offres.id) ON DELETE CASCADE`, indexé | Offre visée |
| `cv_file_name` | VARCHAR(255) | NON | — | Nom original du fichier |
| `cv_file_path` | VARCHAR(500) | NON | — | Chemin du PDF sur disque (**le PDF n'est pas stocké en base**) |
| `cv_file_size_bytes` | INTEGER | NON | `CHECK (> 0 AND <= 5242880)` | Taille (5 Mo maximum) |
| `statut` | VARCHAR(20) | NON | `CHECK (statut IN ('EN_ATTENTE','SHORTLIST','REFUSE'))` | Décision du recruteur |
| `statut_updated_at` | TIMESTAMPTZ | OUI | — | Date du dernier changement de statut |
| `created_at`, `updated_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` | Horodatage |
| — | — | — | `UNIQUE (candidat_id, offre_id)` | Une seule candidature par offre et par candidat |

### Table `ai_analyses` (stockage de la brique IA)
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY` | Identifiant de l'analyse |
| `candidature_id` | UUID | NON | `FOREIGN KEY (candidatures.id) ON DELETE CASCADE` | Candidature analysée |
| `model_version` | VARCHAR(100) | NON | — | Version du modèle (ex. `v1.0-paraphrase-multilingual-MiniLM-L12-v2`) |
| `status` | VARCHAR(20) | NON | `CHECK (status IN ('pending','success','failed'))` | État du traitement |
| `score_global` | NUMERIC(5,2) | OUI | `CHECK (0 <= score_global <= 100)` | Score d'adéquation |
| `structured_output` | JSONB | OUI | Index GIN | Sortie complète validée par Pydantic (profil, détail du score, compétences, recommandation) |
| `error_code` | VARCHAR(50) | OUI | Obligatoire si `failed` | Cause de l'échec (ex. `CV_NON_LISIBLE_422`) |
| `latency_ms` | INTEGER | OUI | `CHECK (>= 0)` | Durée de l'inférence |
| `created_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` | Date de l'analyse |
| — | — | — | `CHECK (status <> 'success' OR (score_global IS NOT NULL AND structured_output IS NOT NULL))` | Une analyse réussie a toujours un score et une sortie |

### Table `user_actions_log` (audit)
| Attribut | Type SQL | Nullable | Contraintes | Description |
|:---|:---:|:---:|:---|:---|
| `id` | UUID | NON | `PRIMARY KEY` | Identifiant |
| `user_id` | UUID | OUI | `FOREIGN KEY (users.id) ON DELETE SET NULL` | Auteur de l'action |
| `action_type` | VARCHAR(50) | NON | — | Ex. `DEPOT_CV`, `CREATION_OFFRE`, `CHANGEMENT_STATUT` |
| `entity_id` | UUID | OUI | — | Objet concerné |
| `details` | JSONB | OUI | — | Informations complémentaires |
| `created_at` | TIMESTAMPTZ | NON | `DEFAULT CURRENT_TIMESTAMP` | Horodatage |

---

## 4. Justification des choix de modélisation

1. **Normalisation 3NF**
   - Les compétences sont dans une table de référentiel, et non dans une liste de texte dans `offres` : chaque valeur est **atomique** (1NF).
   - Le `type` (REQUISE / SOUHAITEE) dépend du couple (offre, compétence) : il est placé dans la table d'association, qui a une **clé primaire composée** (2NF).
   - La **recommandation** (PRIORITAIRE / A_ETUDIER / NON_ADAPTE) n'a pas de colonne propre : elle se déduit du score, et la stocker créerait une **dépendance transitive** (3NF). Elle reste dans la sortie JSON de l'IA.

2. **Stockage hybride pour l'IA (colonnes typées + JSONB)**
   - Les **métadonnées** utiles aux requêtes et aux tris sont des colonnes typées : `score_global`, `status`, `model_version`, `latency_ms`.
   - Le **payload complet** retourné par l'IA est stocké en `JSONB` : il peut évoluer avec le modèle sans migration, et reste interrogeable (`->>`, `@>`, index GIN).
   - Chaque inférence est une **trace immuable** : une nouvelle analyse crée une nouvelle ligne, elle ne remplace pas l'ancienne.

3. **Identifiants UUID** : non séquentiels, ils ne révèlent pas le nombre d'utilisateurs ou de candidatures et peuvent être générés côté application.

4. **Fichiers hors base** : le PDF du CV est stocké sur disque (`uploads/cv/`), seul son chemin est en base. Cela évite d'alourdir PostgreSQL avec des binaires.

5. **Intégrité référentielle**
   - `ON DELETE CASCADE` : supprimer une offre supprime ses candidatures et leurs analyses, sans laisser de lignes orphelines.
   - `ON DELETE RESTRICT` sur `competences` : une compétence utilisée par une offre ne peut pas être supprimée.
   - `ON DELETE SET NULL` sur le journal d'audit : l'historique est conservé.
   - Règle applicative (couche Service) : seul un utilisateur de rôle `RECRUTEUR` crée une offre, seul un `CANDIDAT` postule.

6. **Index**
   - `users.email` (UNIQUE) : authentification.
   - `offres.recruteur_id`, `candidatures.offre_id` : listes « mes offres » et « candidats d'une offre ».
   - `ai_analyses (candidature_id, created_at DESC)` : récupération rapide de la dernière analyse.
   - Index GIN sur `structured_output` : recherche dans les compétences extraites.

7. **Vue `v_classement_candidats`** : renvoie la dernière analyse de chaque candidature, base de l'écran de classement (US-07).

---

## 5. Infrastructure Docker

| Élément | Choix |
|---|---|
| Image | `pgvector/pgvector:pg16` (PostgreSQL 16 + pgvector) |
| Persistance | Volume nommé `smartrecruit_postgres_data` |
| Disponibilité | Healthcheck `pg_isready` toutes les 5 s |
| Initialisation | `database/schema.sql` (tables, contraintes, index) puis `database/seed.sql` (données de test), montés dans `/docker-entrypoint-initdb.d/` |
| Administration | Adminer sur http://localhost:8081 |
| Secrets | Variables lues depuis `.env` (ignoré par Git) ; gabarit documenté dans `.env.example` |

```bash
cp .env.example .env        # puis définir POSTGRES_PASSWORD
docker compose -f docker-compose.dev.yml up -d
docker compose -f docker-compose.dev.yml ps           # statut attendu : healthy
```

**Données de test** (mot de passe de tous les comptes : `Password123!`) : 1 recruteur, 3 candidats, 2 offres, 10 compétences, 4 candidatures et 4 analyses IA (3 réussies, 1 en échec pour un CV scanné).
