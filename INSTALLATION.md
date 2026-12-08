# Mise en place du pipeline CI/CD, JB Securite

Chaque push sur `main`, `staging` ou `dev` lance les tests, construit l'image
Docker, la publie sur Docker Hub (`<DOCKERHUB_USERNAME>/sitejbsecurite`) puis
la deploie sur le VPS :

| Branche | Tag de l'image | Dossier sur le VPS |
|---|---|---|
| `main` | `latest` | `/opt/jb-securite/prod` |
| `staging` | `staging` | `/opt/jb-securite/staging` |
| `dev` | `dev` | `/opt/jb-securite/dev` |

## 1. Secrets a creer dans GitHub

Depot > Settings > Secrets and variables > Actions > New repository secret :

| Secret | Valeur |
|---|---|
| `DOCKERHUB_USERNAME` | identifiant Docker Hub |
| `DOCKERHUB_TOKEN` | token d'acces Docker Hub (Account settings > Personal access tokens) |
| `VPS_HOST` | IP du VPS Hostinger |
| `VPS_USER` | utilisateur SSH, par exemple `deploy` |
| `VPS_SSH_KEY` | cle privee SSH complete, y compris les lignes BEGIN et END |
| `VPS_PORT` | facultatif, `22` par defaut |

## 2. Cle SSH dediee

Sur ton poste :

    ssh-keygen -t ed25519 -C "github-actions-jb-securite" -f jb_deploy

Partie publique sur le VPS :

    ssh-copy-id -i jb_deploy.pub deploy@IP_DU_VPS

Partie privee (`jb_deploy`) dans le secret `VPS_SSH_KEY`. Ne la commite jamais.
L'utilisateur `deploy` doit pouvoir lancer docker : `sudo usermod -aG docker deploy`.

## 3. Preparation du VPS (production)

    sudo mkdir -p /opt/jb-securite/prod
    sudo chown -R deploy:deploy /opt/jb-securite
    cd /opt/jb-securite/prod

Depose `docker-compose.yml` et `Caddyfile` du depot, puis cree `.env` :

    ADMIN_EMAIL=contact@jbsecurite.fr
    ADMIN_PASSWORD_HASH=$2a$10$ton_hash_bcrypt
    MAIL_HOST=smtp.gmail.com
    MAIL_PORT=587
    MAIL_USERNAME=adresse@gmail.com
    MAIL_PASSWORD=mot_de_passe_application
    MAIL_FROM=adresse@gmail.com
    DEVIS_NOTIFY_EMAIL=contact@jbsecurite.fr
    APP_PUBLIC_URL=https://jbsecurite.fr
    GOOGLE_PLACES_API_KEY=cle_api_google_places
    GOOGLE_PLACE_ID=identifiant_du_lieu_google

Les deux dernieres lignes affichent les avis Google Business sur l'accueil
(facultatives : sans elles, ce sont les temoignages de l'admin qui s'affichent).

`ADMIN_EMAIL` / `ADMIN_PASSWORD_HASH` ne servent qu'au tout premier demarrage,
quand la base est vide. Ensuite le mot de passe se change dans l'admin.

Protege le fichier :

    chmod 600 .env

Si l'image Docker Hub est privee, fais une fois sur le VPS : `docker login`.

## 4. DNS

Fais pointer `jbsecurite.fr` et `www.jbsecurite.fr` (enregistrements A) sur
l'IP du VPS. Caddy obtient le certificat Let's Encrypt tout seul au premier
demarrage.

## 5. Reprendre le contenu du site local (textes, photos, videos)

Le contenu modifie dans le back-office vit dans `data/` (jamais sur GitHub).
Site local arrete, depuis le poste :

    scp -r data/jb-securite.mv.db data/media deploy@IP_DU_VPS:/tmp/jb-data/

Puis sur le VPS :

    cd /opt/jb-securite/prod
    docker compose --env-file .env --env-file .env.image stop front-office
    docker run --rm -v prod_jb_data:/data -v /tmp/jb-data:/src alpine sh -c "cp -r /src/. /data/"
    docker compose --env-file .env --env-file .env.image start front-office
    rm -rf /tmp/jb-data

(`docker volume ls | grep jb_data` donne le nom exact du volume.)
Attention : cela remplace la base du serveur (devis, candidatures, compte admin).

## 6. Premier deploiement

    git push origin main

Suis l'execution dans l'onglet Actions. Le job `deploy` echoue si
l'application ne repond pas dans les 2 minutes, et affiche les logs.

## Points de vigilance

- Le volume `jb_data` contient la base H2 et les medias. Ne jamais faire
  `docker compose down -v`, qui l'effacerait.
- Sauvegarde : `docker run --rm -v prod_jb_data:/data -v $PWD:/out alpine tar czf /out/backup-$(date +%F).tgz -C /data .`
  en tache cron.
- Un seul Caddy peut occuper les ports 80/443 du VPS : arrete tout ancien
  conteneur (`docker ps`) avant le premier lancement. Staging et dev ne
  peuvent pas lancer leur propre Caddy sur le meme VPS sans adaptation.
