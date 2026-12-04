# Backlog Produit & Matrice MoSCoW — SmartRecruit

> Backlog initial du dépôt `projet-federateur-smartrecruit` — les User Stories sont aussi créées en issues GitHub et suivies dans GitHub Projects (tableau Kanban).
> Équipe : Ines Mezni (monôme — Lead Back, Lead IA, Lead Front, Lead DevOps)

---

## 1. Matrice MoSCoW

| Priorité | User Stories | Fonctionnel à |
|:---|:---|:---:|
| **Must Have** | US-01 à US-07 | Séance 5 |
| **Should Have** | US-08 à US-09 | Séance 6 |
| **Could Have** | US-10 | Séance 6 (si avance) |
| **Won't Have** | Paiement Stripe · Application mobile native · Réentraînement d'un LLM · Chatbot / entretien vidéo · Espace administrateur | Hors scope |

> Labels GitHub : `Must Have`, `Should Have`, `Could Have`. Une issue GitHub par User Story (section 3), suivie dans le tableau Kanban **SmartRecruit — Backlog**.

---

## 2. Tableau du Backlog Initial

| ID | Priorité MoSCoW | User Story | Critères d'Acceptation (Definition of Done) | Assigné à | Séance Cible |
|:---:|:---:|:---|:---|:---:|:---:|
| **US-01** | **Must Have** | En tant que candidat, je souhaite créer un compte afin de pouvoir postuler aux offres. | - E-mail unique, sinon message d'erreur<br>- Mot de passe hashé (BCrypt) en base<br>- Rôle CANDIDAT attribué automatiquement | Lead Back | Séance 4 |
| **US-02** | **Must Have** | En tant que recruteur ou candidat, je souhaite me connecter avec un compte sécurisé afin d'accéder à mon espace selon mon rôle. | - Token JWT généré si identifiants valides, `401` sinon<br>- Routes recruteur interdites à un candidat (`403`) | Lead Back | Séance 4 |
| **US-03** | **Must Have** | En tant que recruteur, je souhaite créer, modifier et supprimer une offre avec ses compétences requises et souhaitées afin de définir et tenir à jour mes critères de sélection. | - Titre et au moins 1 compétence requise obligatoires<br>- Offre enregistrée en base et visible dans la liste publique<br>- Offre modifiable et supprimable par son recruteur uniquement | Lead Back | Séance 4 |
| **US-04** | **Must Have** | En tant que candidat, je souhaite consulter la liste des offres disponibles afin de choisir où postuler. | - Affichage des offres actives (titre, description, compétences)<br>- Accès au détail d'une offre | Lead Front | Séance 5 |
| **US-05** | **Must Have** | En tant que candidat, je souhaite déposer mon CV en PDF sur une offre afin de postuler. | - PDF uniquement, 5 Mo maximum, message clair sinon<br>- Une seule candidature par offre et par candidat<br>- Candidature enregistrée avec clé étrangère vers le candidat et l'offre | Lead Back | Séance 4 |
| **US-06** | **Must Have** | En tant que recruteur, je souhaite que chaque CV soit analysé automatiquement par l'IA afin de ne pas lire tous les CV manuellement. | - Le micro-service retourne un JSON typé et validé (Pydantic)<br>- Temps de réponse < 10 secondes<br>- Analyse (profil, score, compétences) persistée en base<br>- CV illisible → erreur `422` gérée, candidature conservée | Lead IA | Séance 3 / 4 |
| **US-07** | **Must Have** | En tant que recruteur, je souhaite voir les candidats d'une offre classés par score afin de traiter en priorité les meilleurs profils. | - Liste triée par score décroissant<br>- Compétences trouvées / manquantes visibles pour chaque candidat<br>- Indicateur de chargement pendant l'analyse<br>- Page détail du candidat avec son CV PDF consultable | Lead Front | Séance 5 |
| **US-08** | **Should Have** | En tant que recruteur, je souhaite changer le statut d'une candidature (shortlist / refusé) et filtrer les candidats afin de suivre et affiner ma sélection. | - Statut modifiable et horodaté en base<br>- Filtres par score minimum et par compétence | Lead Front/Back | Séance 5 / 6 |
| **US-09** | **Should Have** | En tant que recruteur, je souhaite exporter la shortlist d'une offre en PDF afin de la transmettre au manager technique. | - Bouton « Exporter en PDF »<br>- PDF contenant nom, score et compétences des candidats shortlistés | Lead Front | Séance 6 |
| **US-10** | **Could Have** | En tant que candidat, je souhaite suivre l'état de mes candidatures afin de savoir où en est mon dossier. | - Liste de mes candidatures avec leur statut (en attente / shortlist / refusé) | Lead Front | Séance 6 |

---

## 3. User Stories Individuelles (Issues GitHub)

### US-01 — Inscription du candidat

### Description
En tant que candidat,
Je souhaite créer un compte,
Afin de pouvoir postuler aux offres.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** un visiteur sur la page d'inscription
  - **Quand** il saisit un nom, un e-mail non utilisé et un mot de passe valide
  - **Alors** le compte est créé avec le rôle CANDIDAT et le mot de passe est stocké hashé

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** un e-mail déjà enregistré
  - **Quand** le formulaire est soumis
  - **Alors** le message « Cet e-mail est déjà utilisé » est affiché sans créer de compte

### Dépendances techniques
- Lié au composant : Backend / Base de Données / Frontend
- Dépend de l'issue : —

---

### US-02 — Connexion sécurisée par rôle

### Description
En tant que recruteur ou candidat,
Je souhaite me connecter avec un compte sécurisé,
Afin d'accéder à mon espace selon mon rôle.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** un utilisateur inscrit
  - **Quand** il saisit son e-mail et son mot de passe corrects
  - **Alors** un token JWT est généré et il est redirigé vers l'espace correspondant à son rôle

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** un mot de passe incorrect, ou un candidat qui appelle une route recruteur
  - **Quand** la requête est envoyée
  - **Alors** l'API renvoie `401` (identifiants invalides) ou `403` (accès interdit) avec un message explicite

### Dépendances techniques
- Lié au composant : Backend / Frontend
- Dépend de l'issue : #US-01

---

### US-03 — Gestion des offres (création, modification, suppression)

### Description
En tant que recruteur,
Je souhaite créer, modifier et supprimer une offre avec ses compétences requises et souhaitées,
Afin de définir et tenir à jour mes critères de sélection.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** un recruteur connecté
  - **Quand** il saisit un titre, une description, des compétences requises/souhaitées et une expérience minimale
  - **Alors** l'offre est enregistrée en base et apparaît dans la liste des offres

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** une offre sans titre ou sans compétence requise
  - **Quand** le formulaire est soumis
  - **Alors** un message indique les champs obligatoires manquants et rien n'est enregistré

- **Scénario 3 : Modification / suppression**
  - **Étant donné** un recruteur connecté et l'une de ses offres
  - **Quand** il modifie ou supprime l'offre
  - **Alors** la modification est enregistrée (ou l'offre retirée de la liste publique), et un autre recruteur reçoit `403` s'il tente la même action

### Dépendances techniques
- Lié au composant : Backend / Base de Données / Frontend
- Dépend de l'issue : #US-02

---

### US-04 — Consultation des offres

### Description
En tant que candidat,
Je souhaite consulter la liste des offres disponibles,
Afin de choisir où postuler.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** des offres actives en base
  - **Quand** le candidat ouvre la page des offres
  - **Alors** il voit chaque offre avec son titre, sa description et ses compétences, et peut ouvrir son détail

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** aucune offre active
  - **Quand** la page est chargée
  - **Alors** le message « Aucune offre disponible pour le moment » est affiché

### Dépendances techniques
- Lié au composant : Frontend / Backend
- Dépend de l'issue : #US-03

---

### US-05 — Dépôt du CV

### Description
En tant que candidat,
Je souhaite déposer mon CV en PDF sur une offre,
Afin de postuler.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** un candidat connecté sur le détail d'une offre
  - **Quand** il téléverse un CV PDF de moins de 5 Mo
  - **Alors** la candidature est enregistrée (liée au candidat et à l'offre) et une confirmation est affichée

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** un fichier non PDF, de plus de 5 Mo, ou une candidature déjà existante sur cette offre
  - **Quand** le dépôt est soumis
  - **Alors** un message d'erreur explicite est renvoyé et aucune candidature en double n'est créée

### Dépendances techniques
- Lié au composant : Backend / Base de Données / Frontend
- Dépend de l'issue : #US-02, #US-04

---

### US-06 — Analyse automatique du CV par l'IA

### Description
En tant que recruteur,
Je souhaite que chaque CV soit analysé automatiquement par l'IA,
Afin de ne pas lire tous les CV manuellement.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** une candidature avec un CV PDF lisible
  - **Quand** le backend appelle `POST /predict` du micro-service FastAPI
  - **Alors** un JSON validé par Pydantic (profil extrait, score 0-100, compétences trouvées/manquantes, recommandation) est retourné en moins de 10 secondes et persisté en base

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** un CV scanné sans texte, ou un micro-service IA indisponible
  - **Quand** l'analyse est lancée
  - **Alors** l'erreur est gérée (`422` « CV non lisible » ou statut « analyse en attente ») sans perdre la candidature ni faire planter l'application

### Dépendances techniques
- Lié au composant : Brique IA / Backend / Base de Données
- Dépend de l'issue : #US-03, #US-05

---

### US-07 — Classement des candidats par score

### Description
En tant que recruteur,
Je souhaite voir les candidats d'une offre classés par score,
Afin de traiter en priorité les meilleurs profils.

### Priorité MoSCoW
- [x] Must Have
- [ ] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** une offre avec plusieurs candidatures analysées
  - **Quand** le recruteur ouvre la page des candidats de l'offre
  - **Alors** la liste est triée par score décroissant et affiche pour chacun le score, la recommandation et les compétences trouvées/manquantes, avec un lien vers la page détail du candidat (profil extrait, détail du score, CV PDF)

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** une candidature dont l'analyse est en cours ou en échec
  - **Quand** la liste est affichée
  - **Alors** la candidature apparaît avec un indicateur « analyse en cours » ou « analyse en échec » au lieu d'un score

### Dépendances techniques
- Lié au composant : Frontend / Backend
- Dépend de l'issue : #US-06

---

### US-08 — Statut et filtres des candidatures

### Description
En tant que recruteur,
Je souhaite changer le statut d'une candidature (shortlist / refusé) et filtrer les candidats,
Afin de suivre et affiner ma sélection.

### Priorité MoSCoW
- [ ] Must Have
- [x] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** la liste classée des candidats d'une offre
  - **Quand** le recruteur passe un candidat en « shortlist » ou applique un filtre (score minimum, compétence)
  - **Alors** le statut est enregistré avec sa date, et la liste se met à jour selon les filtres

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** des filtres qui ne correspondent à aucun candidat
  - **Quand** ils sont appliqués
  - **Alors** le message « Aucun candidat ne correspond aux filtres » est affiché

### Dépendances techniques
- Lié au composant : Frontend / Backend / Base de Données
- Dépend de l'issue : #US-07

---

### US-09 — Export PDF de la shortlist

### Description
En tant que recruteur,
Je souhaite exporter la shortlist d'une offre en PDF,
Afin de la transmettre au manager technique.

### Priorité MoSCoW
- [ ] Must Have
- [x] Should Have
- [ ] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** une offre avec au moins un candidat en shortlist
  - **Quand** le recruteur clique sur « Exporter en PDF »
  - **Alors** un PDF contenant le titre de l'offre et, pour chaque candidat, son nom, son score et ses compétences est téléchargé

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** une shortlist vide
  - **Quand** l'export est demandé
  - **Alors** le bouton est désactivé avec le message « Aucun candidat en shortlist »

### Dépendances techniques
- Lié au composant : Frontend / Backend
- Dépend de l'issue : #US-08

---

### US-10 — Suivi des candidatures par le candidat

### Description
En tant que candidat,
Je souhaite suivre l'état de mes candidatures,
Afin de savoir où en est mon dossier.

### Priorité MoSCoW
- [ ] Must Have
- [ ] Should Have
- [x] Could Have
- [ ] Won't Have

### Critères d'Acceptation (Given - When - Then)
- **Scénario 1 : Cas nominal**
  - **Étant donné** un candidat connecté ayant postulé à des offres
  - **Quand** il ouvre la page « Mes candidatures »
  - **Alors** il voit chaque offre avec le statut de sa candidature (en attente / shortlist / refusé)

- **Scénario 2 : Gestion d'erreur**
  - **Étant donné** un candidat sans candidature
  - **Quand** la page est chargée
  - **Alors** le message « Vous n'avez encore postulé à aucune offre » est affiché

### Dépendances techniques
- Lié au composant : Frontend / Backend
- Dépend de l'issue : #US-05, #US-08
