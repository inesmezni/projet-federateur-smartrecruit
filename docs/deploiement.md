# Mise en ligne de SmartRecruit

L'application est hébergée sur une machine virtuelle Azure, avec les mêmes conteneurs qu'en local. Caddy obtient le certificat HTTPS automatiquement.

La stack utilise environ 1 Go de mémoire au repos : prévoir une machine de 4 Go.

## 1. Créer la machine

1. Ouvrir un compte [Azure for Students](https://azure.microsoft.com/fr-fr/free/students) avec l'adresse e-mail de l'université (100 $ de crédit, sans carte bancaire).
2. Ouvrir **Cloud Shell** (mode Bash) sur https://portal.azure.com et choisir un nom unique :

```bash
NOM=smartrecruit-demo        # à personnaliser : il fera partie de l'adresse du site
REGION=francecentral
az group create -n smartrecruit -l $REGION
az vm create -g smartrecruit -n smartrecruit-vm --image Ubuntu2404 --size Standard_B2s \
  --os-disk-size-gb 64 --admin-username azureuser --generate-ssh-keys \
  --public-ip-sku Standard --public-ip-address-dns-name $NOM
az vm open-port -g smartrecruit -n smartrecruit-vm --port 80,443 --priority 900
ssh azureuser@$NOM.$REGION.cloudapp.azure.com
```

Si Azure refuse la région ou la taille, essayer une autre région autorisée par l'abonnement, ou une autre taille avec 4 Go de mémoire.

## 2. Installer et démarrer

Sur la machine virtuelle, en remplaçant l'adresse `SITE_DOMAIN` :

```bash
curl -fsSL https://get.docker.com | sudo sh
git clone https://github.com/inesmezni/projet-federateur-smartrecruit.git
cd projet-federateur-smartrecruit

cat > .env <<EOF
POSTGRES_PASSWORD=$(openssl rand -hex 16)
JWT_SECRET=$(openssl rand -hex 32)
SITE_DOMAIN=smartrecruit-demo.francecentral.cloudapp.azure.com
COMPOSE_FILE=docker-compose.yml:docker-compose.prod.yml
EOF

sudo docker compose up -d --build
sudo docker compose ps
```

`COMPOSE_FILE` évite de répéter les deux fichiers à chaque commande.

## 3. Changer le mot de passe du recruteur

Le mot de passe de démonstration est écrit dans le dépôt : il faut le remplacer dès que le site est public.

```bash
read -rsp "Nouveau mot de passe : " MDP; echo
sudo docker compose exec -T db psql -U postgres -d smartrecruit_db -v mdp="$MDP" <<'SQL'
CREATE EXTENSION IF NOT EXISTS pgcrypto;
UPDATE users SET hashed_password = crypt(:'mdp', gen_salt('bf', 10));
SQL
```

La commande change le mot de passe de tous les comptes présents : la lancer juste après l'installation.

## 4. Vérifier

- Le site s'ouvre en `https://` sans avertissement.
- Un candidat s'inscrit, dépose `data/cv_fr_01_nominal_java.pdf` et obtient un score de 90.
- Le résultat est enregistré :

```bash
sudo docker compose exec db psql -U postgres -d smartrecruit_db \
  -c "SELECT status, score_global, latency_ms, created_at FROM ai_analyses ORDER BY created_at DESC LIMIT 3;"
```

## 5. Exploiter

| Besoin | Commande |
|---|---|
| Mettre à jour | `git pull && sudo docker compose up -d --build` |
| Lire les journaux | `sudo docker compose logs --tail 50 backend` |
| Arrêter la facturation de la machine (Cloud Shell) | `az vm deallocate -g smartrecruit -n smartrecruit-vm` |
| Rallumer (les conteneurs redémarrent seuls) | `az vm start -g smartrecruit -n smartrecruit-vm` |

## Solution de secours : GitHub Codespaces

1. Sur GitHub : **Code → Codespaces → Create codespace on main**.
2. Dans le terminal :

```bash
printf 'POSTGRES_PASSWORD=%s\nJWT_SECRET=%s\n' "$(openssl rand -hex 16)" "$(openssl rand -hex 32)" > .env
docker compose up -d --build
```

3. Onglet **Ports** : clic droit sur le port 3000, **Port Visibility → Public**, puis ouvrir l'adresse en `https://`.

Codespaces est prévu pour le test : il s'arrête après 30 minutes d'inactivité par défaut. À garder pour dépanner.
