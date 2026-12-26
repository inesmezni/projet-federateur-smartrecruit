# Backend Spring Boot — SmartRecruit

API REST principale : offres d'emploi, candidatures et analyse IA des CV. Le backend appelle le micro-service IA FastAPI (`POST /predict`) par HTTP et enregistre les résultats dans PostgreSQL avec JPA/Hibernate.

## Architecture en couches

```
controller/   Routes REST : valident la requête et renvoient le code HTTP
service/      Logique métier : orchestration, stockage du CV, appel IA
client/       Appel HTTP au micro-service IA (RestClient, avec timeout)
repository/   Accès à PostgreSQL (Spring Data JPA)
entity/       Tables de la base (JPA)
dto/          Contrats d'entrée (Request) et de sortie (Response)
exception/    Erreurs métier et traduction en codes HTTP
config/       Sécurité JWT, CORS, Swagger, client IA
```

## Lancer en local

Prérequis : la base (`docker compose -f docker-compose.dev.yml up -d` à la racine) et le micro-service IA (`uvicorn app.main:app --port 8000` dans `ai-service`).

```bash
cd backend
mvn spring-boot:run
```

La configuration est lue dans le fichier `.env` à la racine du projet. Swagger : http://localhost:8080/docs

## Authentification

`POST /api/v1/auth/login` renvoie un JWT à envoyer dans l'en-tête `Authorization: Bearer <token>` (bouton **Authorize** dans Swagger). `JWT_SECRET` doit contenir au moins 32 caractères.

L'inscription crée toujours un compte `CANDIDAT`. Le compte recruteur vient de `database/seed.sql`. L'utilisateur est identifié par son token, jamais par un identifiant envoyé dans la requête.

## Endpoints

Toutes les routes commencent par `/api/v1`.

| Méthode | Route | Accès | Rôle |
|---|---|---|---|
| `POST` | `/auth/register` | Public | Créer un compte candidat |
| `POST` | `/auth/login` | Public | Se connecter |
| `GET` | `/auth/me` | Connecté | Mon profil |
| `GET` | `/offres`, `/offres/{id}` | Public | Lister les offres actives, consulter une offre |
| `GET` | `/offres/mes` | Recruteur | Mes offres, clôturées comprises |
| `POST` | `/offres` | Recruteur | Créer une offre |
| `PUT` / `DELETE` | `/offres/{id}` | Recruteur auteur | Modifier, clôturer ou supprimer une offre |
| `GET` | `/offres/{id}/classement` | Recruteur auteur | Candidats classés par score (filtres `scoreMin`, `competence`) |
| `POST` | `/candidatures` | Candidat | Postuler (`offreId`, `cv`) ; acceptée même si l'IA échoue |
| `GET` | `/candidatures/mes` | Candidat | Suivre mes candidatures |
| `PATCH` | `/candidatures/{id}/statut` | Recruteur auteur | `EN_ATTENTE`, `SHORTLIST` ou `REFUSE` |
| `GET` | `/candidatures/{id}/cv` | Recruteur auteur, candidat concerné | Ouvrir le CV PDF |
| `GET` / `POST` | `/candidatures/{id}/analyses` | Recruteur auteur | Historique des analyses, relance avec le CV stocké |
| `GET` | `/analyses/{id}` | Recruteur auteur | Consulter une analyse |
| `POST` | `/analyze` | Candidat | Postuler et recevoir directement le résultat ou l'erreur de l'IA |

## Tests

```bash
mvn test      # Checkstyle puis tests
mvn verify    # en plus : couverture JaCoCo, 70 % minimum (target/site/jacoco/index.html)
```

Les tests couvrent `POST /analyze` avec l'IA mockée (`AnalyzeApiTest`), le client IA, les services, les DTO et les droits d'accès, sans base de données ni service IA.

## Gestion des erreurs

| Code | Cas |
|---|---|
| `400` | Offre clôturée |
| `401` | Token absent, invalide ou expiré ; identifiants incorrects |
| `403` | Rôle insuffisant, ou offre / candidature d'un autre recruteur |
| `404` | Offre, candidature, analyse ou fichier CV introuvable |
| `409` | E-mail déjà utilisé, candidature déjà existante |
| `413` | CV de plus de 5 Mo |
| `422` | DTO invalide, UUID mal formé, fichier non PDF, CV non lisible par l'IA |
| `502` | Réponse inattendue du service IA |
| `503` | Micro-service IA injoignable |
| `504` | Micro-service IA trop lent (`AI_TIMEOUT_SECONDS`, 8 s par défaut) |
| `500` | Erreur inattendue (journalisée, message générique au client) |

Les échecs de l'IA sont aussi enregistrés dans `ai_analyses` (`status = failed`, `error_code`).

## Export OpenAPI

Backend démarré, ouvrir http://localhost:8080/v3/api-docs et enregistrer la page sous `docs/openapi.json`.
