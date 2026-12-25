# Backend Spring Boot — SmartRecruit

API REST principale : offres d'emploi, candidatures et analyse IA des CV. Le backend appelle le micro-service IA FastAPI (`POST /predict`) par HTTP et enregistre les résultats dans PostgreSQL avec JPA/Hibernate.

## Architecture en couches

```
controller/   Routes REST : valident la requête et renvoient le code HTTP
service/      Logique métier : orchestration, stockage du CV, appel IA
client/       Appel HTTP au micro-service IA (RestClient, timeout 8 s)
repository/   Accès à PostgreSQL (Spring Data JPA)
entity/       Tables de la base (JPA)
dto/          Contrats d'entrée (Request) et de sortie (Response)
exception/    Erreurs métier et traduction en codes HTTP
config/       CORS, Swagger, client IA
```

## Lancer en local

Prérequis : la base (`docker compose up -d` à la racine) et le micro-service IA (`uvicorn app.main:app --port 8000` dans `ai-service`).

```bash
cd backend
mvn spring-boot:run
```

La configuration est lue dans le fichier `.env` à la racine du projet. Swagger : http://localhost:8080/docs

## Endpoints

| Méthode | Route | Rôle | Codes |
|---|---|---|---|
| `POST` | `/api/v1/analyze` | Analyse d'un CV pour une offre : candidature + appel IA + enregistrement | 201, 404, 422, 503, 504 |
| `GET` | `/api/v1/analyses/{id}` | Consulter une analyse | 200, 404 |
| `GET` | `/api/v1/candidatures/{id}/analyses` | Historique des analyses d'une candidature | 200, 404 |
| `GET` | `/api/v1/offres` | Lister les offres | 200 |
| `GET` | `/api/v1/offres/{id}` | Consulter une offre | 200, 404 |
| `POST` | `/api/v1/offres` | Créer une offre | 201, 404, 422 |
| `GET` | `/api/v1/offres/{id}/classement` | Candidats classés par score IA | 200, 404 |

## Gestion des erreurs

| Code | Cas |
|---|---|
| `422` | DTO invalide, champ manquant, UUID mal formé, fichier non PDF, CV non lisible par l'IA |
| `404` | Offre, candidat ou analyse introuvable |
| `413` | CV de plus de 5 Mo |
| `503` | Micro-service IA injoignable |
| `504` | Micro-service IA trop lent (plus de 8 s) |
| `500` | Erreur inattendue (journalisée, message générique au client) |

Les échecs de l'IA sont aussi enregistrés dans `ai_analyses` (`status = failed`, `error_code`).

## Export OpenAPI

Backend démarré, ouvrir http://localhost:8080/v3/api-docs et enregistrer la page sous `docs/openapi.json`.
