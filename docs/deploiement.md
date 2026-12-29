# Mise en ligne de SmartRecruit

L'application est en ligne sur **GitHub Codespaces**, un serveur dans le cloud qui lance les mêmes conteneurs Docker qu'en local.

**Adresse :** https://stunning-potato-4jq75qj9v7j6379q4-3000.app.github.dev

GitHub fournit le HTTPS. Seul le port 3000 (frontend) est public : la base, l'IA et le backend restent internes.

## 1. Première installation

1. Sur GitHub, branche `main` : **Code → Codespaces → Create codespace on main**.
2. Dans le terminal du Codespace, créer les mots de passe (une seule fois) :

```bash
printf 'POSTGRES_PASSWORD=%s\nJWT_SECRET=%s\n' "$(openssl rand -hex 16)" "$(openssl rand -hex 32)" > .env
```

Ne pas relancer cette commande ensuite : elle change le mot de passe, et le backend ne peut plus se connecter à la base (réparation en partie 4).

3. Démarrer l'application :

```bash
docker compose up -d --build
docker compose ps        # les 4 services doivent être « healthy »
```

4. Onglet **Ports** : clic droit sur le port 3000, **Port Visibility → Public**, puis ouvrir l'adresse affichée.

## 2. Avant chaque démonstration

Le Codespace s'arrête après 30 minutes sans activité (réglage par défaut). L'ouvrir 45 minutes avant la démonstration, pour avoir le temps de réparer si besoin.

1. Sur GitHub : **Code → Codespaces**, puis ouvrir le Codespace existant.
2. Lancer `docker compose up -d`, puis `docker compose ps`.
3. Vérifier que le port 3000 est toujours **Public**.
4. Ouvrir l'adresse du site et vérifier que les offres s'affichent.

Une erreur 502 signifie que l'application n'est pas démarrée : relancer l'étape 2 et attendre une minute.

## 3. Vérifier l'enregistrement en base

```bash
docker compose exec db psql -U postgres -d smartrecruit_db \
  -c "SELECT status, score_global, latency_ms, created_at FROM ai_analyses ORDER BY created_at DESC LIMIT 3;"
```

## 4. En cas de panne

Ne jamais ajouter `-v` ou `--volumes` à ces commandes : cela effacerait la base et les CV.

**`content digest … not found` au démarrage :** des images Docker sont abîmées. Les supprimer et les reconstruire (environ 5 minutes) :

```bash
docker compose down
docker system prune -af
docker compose up -d --build
```

**Backend `unhealthy`, avec `password authentication failed` dans `docker compose logs backend` :** le fichier `.env` a changé, mais la base garde l'ancien mot de passe. Lui donner le nouveau :

```bash
docker compose up -d --wait db
docker compose exec db sh -c "psql -U postgres -c \"ALTER USER postgres PASSWORD '\$POSTGRES_PASSWORD'\""
docker compose restart backend
docker compose up -d
```

**Le site demande une connexion GitHub :** le port 3000 est redevenu privé. Le remettre en **Public** dans l'onglet **Ports**.

## Limites

Codespaces convient à une démonstration, pas à une vraie production : le site n'est pas en ligne en permanence, et l'adresse change si le Codespace est supprimé.
