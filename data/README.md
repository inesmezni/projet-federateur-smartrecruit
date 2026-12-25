# Jeu de données de test — Brique IA SmartRecruit

Échantillons de CV utilisés en **Séance 3 (AI Engineering & PoC)** pour prototyper et évaluer le micro-service IA (`POST /predict`) : extraction du texte, extraction des compétences, matching sémantique et score.

## 1. CV de test en français (fictifs)

Chaque fichier couvre un cas prévu dans la fiche de cadrage. Les résultats attendus sont calculés pour l'offre **« Développeur Java Spring Boot »** des données de test (`database/seed.sql`) : 6 compétences requises (Java, Spring Boot, PostgreSQL, Docker, Git, REST), 2 souhaitées (React, Kubernetes), 2 ans d'expérience minimum.

| Fichier | Cas testé | Résultat attendu |
|---|---|---|
| `cv_fr_01_nominal_java.pdf` | Cas nominal : profil complet, une seule colonne | 6/6 requises, React trouvé, 4 ans → **score 90**, `PRIORITAIRE` |
| `cv_fr_02_synonymes.pdf` | Variantes d'écriture : « SpringBoot », « Postgres », « API RESTful », « Dockerisation », « Github », « ReactJS » | Le **matching sémantique** doit les rattacher au référentiel (6/6 requises, React) → **score 90**. Une recherche par mot-clé exact donnerait un score bien plus bas |
| `cv_fr_03_deux_colonnes_react.pdf` | Mise en page en **deux colonnes** (ordre d'extraction du texte) ; profil frontend | Faible pour l'offre Java ; pour l'offre « Développeur Frontend React » : React, TypeScript et REST trouvés, 2 ans → **score 100** |
| `cv_fr_04_scanne.pdf` | CV **scanné** : image seule, aucune couche texte | Texte vide → erreur contrôlée **`422` « CV non lisible »**, candidature conservée |
| `cv_fr_05_profil_junior.pdf` | Profil peu adapté : Java et Git seulement, 1 an, Bac+3 | 2/6 requises, expérience 0,5 → **score 30**, `NON_ADAPTE` |

> Ces CV sont **fictifs**, créés pour les tests. Les noms, e-mails et entreprises sont inventés.

## 2. CV réels — Kaggle « Resume Dataset »

- Source : https://www.kaggle.com/datasets/snehaanbhawal/resume-dataset (plus de 2 400 CV en PDF et en texte, classés par catégorie métier, en anglais).
- Sélection : 7 CV des catégories `INFORMATION-TECHNOLOGY` et `ENGINEERING`, choisis pour couvrir toute l'échelle des scores.
- Usage : tester l'extraction sur de vrais CV en anglais (modèle multilingue) et calibrer le seuil de similarité (0,75 en v1).

Estimation pour l'offre « Développeur Java Spring Boot » (recherche par mot-clé, avant matching sémantique) :

| Fichier | Profil | Compétences requises trouvées | Recommandation attendue |
|---|---|:---:|---|
| `cv_en_dev_java_springboot.pdf` | Développeur Java / Spring Boot, 3 ans | 5/6 | `PRIORITAIRE` |
| `cv_en_dev_dotnet.pdf` | Développeur .NET, SQL | 3/6 | `A_ETUDIER` |
| `cv_en_qa_python.pdf` | Responsable QA, automatisation Python | 3/6 | `A_ETUDIER` |
| `cv_en_dev_senior_csharp.pdf` | Ingénieur logiciel senior C# / ASP.NET | 2/6 | `NON_ADAPTE` |
| `cv_en_dev_php_drupal.pdf` | Développeur PHP / Drupal | 1/6 | `NON_ADAPTE` |
| `cv_en_it_cio_reseau.pdf` | Directeur des systèmes d'information (réseau) | 0/6 | `NON_ADAPTE` |
| `cv_en_admin_hors_profil.pdf` | Assistante administrative (texte extrait sans espaces) | 0/6 | `NON_ADAPTE` |

> Défauts d'extraction observés sur ces PDF (ligatures « ff » et « ll » perdues, mots collés) : le texte doit être normalisé avant la détection des compétences.

Le dataset complet n'est pas versionné : le télécharger depuis Kaggle et le placer dans `data/raw/` (ignoré par Git).

## 3. Règles

- Seuls ces échantillons sont versionnés. Les CV déposés par les utilisateurs de l'application vont dans `uploads/`, **ignoré par Git**.
- Ne jamais ajouter de CV contenant des données personnelles réelles non anonymisées.
