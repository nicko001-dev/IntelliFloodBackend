---
name: intelliflood-deploy
description: >-
  Procédure de déploiement et conteneurisation Docker (Java 21 / Maven) pour IntelliFloodBackend sur Render.
  Utiliser pour construire l'image Docker, configurer la production PostgreSQL/Gemini et vérifier le service.
---

# Déploiement — IntelliFloodBackend (Java 21 / Render)

## Build de l'image Docker multi-stage (`Dockerfile`)
```bash
docker build -t intelliflood-backend-spring:latest .
```
- Stage 1 : `maven:3.9-eclipse-temurin-21` compile le JAR.
- Stage 2 : `eclipse-temurin:21-jre-alpine` exécute `/srv/app.jar` sous `appuser` (non-root) sur `${PORT:-8000}` (compatible Render `$PORT` et local `8000`).

Test local simulant Render (`PORT=10000`) :
```bash
docker run -d --rm --name if-spring-test -e PORT=10000 -p 10000:10000 intelliflood-backend-spring:latest
curl -fsS http://localhost:10000/api/v1/health
docker stop if-spring-test
```

## Prérequis de production (Render)
1. **Variables obligatoires** (`StartupValidator` bloque sinon) :
   - `SPRING_PROFILES_ACTIVE=prod` (ou `ENVIRONMENT=production`)
   - `DATABASE_URL=jdbc:postgresql://...` (ou URL PostgreSQL Render)
   - `ADMIN_API_KEY` (≥ 16 caractères aléatoires)
   - `CORS_ORIGINS` (URL explicite du frontend, jamais `*`)
   - `TRUST_PROXY=true` (pour que `RateLimitFilter` lise `X-Forwarded-For` derrière Render)
2. **IA Gemini (optionnel, gratuit)** : `AI_PROVIDER=gemini`, `GEMINI_API_KEY=...`, `AI_MODEL=gemini-2.5-flash-lite`.
3. **Health Check Path Render** : `/api/v1/health`.
4. **Seed initial** : lancer avec `INTELLIFLOOD_SEED=true` (ou argument `--seed`) au premier démarrage.
