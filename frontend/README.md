# Frontend React — SmartRecruit

Interface web de SmartRecruit (React + Vite) pour les candidats et les recruteurs. Elle utilise uniquement l'API du backend Spring Boot.

## Lancer en local

Prérequis : Node.js 22, la base PostgreSQL, le micro-service IA (port 8000) et le backend (port 8080) démarrés.

```bash
cd frontend
npm install
npm run dev
```

Ouvrir http://localhost:5173. Le port est imposé, car le backend n'autorise que cette origine (CORS). S'il est occupé, Vite s'arrête avec une erreur.

`npm run build` crée la version de production dans `dist/`.

## Adresse de l'API

`VITE_API_URL` est lue dans le fichier `.env` à la racine du projet. `http://localhost:8080/api` et `http://localhost:8080/api/v1` fonctionnent toutes les deux : `/v1` est ajouté s'il manque. Sans variable, l'adresse locale est utilisée.

## Pages

| Adresse | Accès | Rôle |
|---|---|---|
| `/` | Public | Accueil : présentation, recherche, offres récentes |
| `/connexion`, `/inscription` | Public | Se connecter, créer un compte candidat |
| `/offres`, `/offres/:id` | Public | Consulter les offres ; un candidat y dépose son CV et voit son score |
| `/mes-candidatures` | Candidat | Suivre le statut de ses candidatures |
| `/recruteur/offres` | Recruteur | Chiffres clés ; créer, modifier, clôturer, rouvrir ou supprimer ses offres |
| `/recruteur/candidats/:id` | Recruteur | Classement d'une offre, filtres, export PDF de la shortlist |
| `/recruteur/candidats/:id/:candidatureId` | Recruteur | Profil extrait, détail du score, CV, shortlist ou refus, relance de l'analyse |

## Organisation

```
src/
  api/client.js      Requêtes HTTP : adresse, token, erreurs
  api/services.js    Une fonction par route du backend
  auth/              Utilisateur connecté et protection des pages
  components/        Éléments réutilisés (badges, score, dépôt du CV…)
  pages/             Une page par fichier
  exportPdf.js       PDF de la shortlist
  format.js          Libellés français, dates et scores
  useChargement.js   Chargement des données d'une page
```

## Limites liées au backend

- Le candidat voit son score juste après le dépôt. Il ne peut pas le revoir ensuite, car aucune route ne le renvoie à un candidat.
- Il n'existe pas de route pour une seule candidature. La page du candidat prend son nom et son statut dans le classement.
- Le type de contrat, la ville, l'entreprise, le niveau d'études demandé, le téléphone et le message au recruteur figurent dans les maquettes, mais pas dans l'API. Ils ne sont donc pas affichés.
