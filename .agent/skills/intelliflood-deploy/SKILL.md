---
name: intelliflood-deploy
description: >-
  Procédure de déploiement et conteneurisation Docker pour IntelliFloodBackend.
  Utiliser pour construire l'image Docker, orchestrer PostgreSQL/Mosquitto via Compose,
  configurer la production et vérifier l'état du service après déploiement.
---

# Déploiement — IntelliFloodBackend

## Conteneurisation Docker (`Dockerfile` & `docker-compose.yml`)
- **Build de l'image autonome (Render / registre)** :
  ```bash
  docker build -t intelliflood-backend:latest .
  ```
  Le `Dockerfile` écoute sur `${PORT:-8000}` pour s'adapter automatiquement au port dynamique injecté par Render (`PORT`).
- **Stack standard (API + PostgreSQL 16)** :
  ```bash
  cp .env.example .env   # adapter les secrets avant le lancement
  docker compose up -d --build
  ```
- **Avec broker MQTT Mosquitto (profil `mqtt`)** :
  ```bash
  docker compose --profile mqtt up -d --build
  ```
  Note : dans le réseau Docker Compose, `MQTT_HOST` doit pointer vers `mosquitto` (et non `localhost`), et en production `docker/mosquitto.conf` doit activer l'authentification et TLS (`allow_anonymous false`).
- **Initialisation des données de démonstration** :
  ```bash
  docker compose exec api python -m scripts.seed
  ```

## Prérequis de production (`app/config.py`)
Vérifier dans `.env` avant de passer `ENVIRONMENT=production` :
1. `ADMIN_API_KEY` : chaîne aléatoire d'au moins 16 caractères (jamais `change-me-admin-key`).
2. `CORS_ORIGINS` : origines explicites de l'application (jamais `*`).
3. `DATABASE_URL` : PostgreSQL (`postgresql://...`, normalisé automatiquement en `postgresql+psycopg://`).
4. `POSTGRES_PASSWORD` : mot de passe fort dans `.env`.
5. `TRUST_PROXY=true` si l'API est placée derrière un reverse proxy (nginx, Traefik, Cloudflare) afin que `RateLimiter` lise `X-Forwarded-For`.

## Contrainte d'exécution (workers)
- Conserver **1 seul worker Uvicorn** (`uvicorn app.main:app --host 0.0.0.0 --port 8000`) tant que `RateLimiter` (`app/ratelimit.py`) et `Hub` WebSocket (`app/services/realtime.py`) sont stockés en mémoire de processus.

## Vérifications post-déploiement
1. **Santé API + DB** :
   ```bash
   curl -fsS http://localhost:8000/api/v1/health
   ```
   Attendu : `{"status":"ok", ... , "database":"ok"}`.
2. **Tests fournisseurs (avec `X-Admin-Key`)** :
   - `POST /api/v1/admin/notifications/test-sms` pour valider la couverture Côte d'Ivoire du fournisseur SMS choisi (`twilio` / `africastalking`).
   - `POST /api/v1/admin/ai/preview` pour valider le fournisseur IA configuré.
3. **Latence alerte** : consulter `GET /api/v1/admin/stats/latency` après un scénario de test.
