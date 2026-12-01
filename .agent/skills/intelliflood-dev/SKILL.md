---
name: intelliflood-dev
description: >-
  Guide de développement pour IntelliFloodBackend (FastAPI, SQLAlchemy 2.0, Pydantic v2).
  Utiliser lors de l'ajout ou la modification d'endpoints, de modèles, de règles métier,
  d'ingestion HTTP/MQTT, de WebSocket ou de fournisseurs externes (IA, SMS, Push).
---

# Développement — IntelliFloodBackend

## Architecture et séparation des couches
- **Logique métier pure (sans DB)** : `app/services/analysis.py`. Toute règle de calcul (filtrage médiane+MAD, hauteur d'eau, pente `compute_rise_rate`, obstruction, blocage amont/aval, règle combinée) doit rester pure et testable sans SQLAlchemy.
- **Ingestion & machine à états** : `app/services/ingestion.py` et `app/services/alerting.py`. Toute mesure HTTP (`app/routers/sensors.py`) et MQTT (`app/services/mqtt.py`) doit passer par `ingest_measurement()`.
- **Routeurs API** (`/api/v1` dans `app/main.py`) :
  - `sensors.py` : écritures capteurs (`X-API-Key`)
  - `public.py` : lecture mobile publique (`/points`, `/points/geojson`, `/alerts`, `/stats/summary`)
  - `citizens.py` : écritures publiques (`/subscriptions`, `/devices`, `/reports`)
  - `authorities.py` & `admin.py` : vues autorités et administration (`X-Admin-Key`)
  - `ws.py` : WebSocket `/ws` via `app/services/realtime.py`

## Invariant métier critique
- **Le niveau d'alerte (`vert`, `orange`, `rouge`) est décidé UNIQUEMENT par les seuils déterministes dans `app/services/analysis.py` (`evaluate()`).**
- L'IA (`app/services/ai.py`) ne décide jamais le niveau d'alerte : elle rédige uniquement les messages `habitants` et `onpc`, avec repli automatique sur `fallback_messages()` (`app/services/messages.py`).

## Procédure pour une nouvelle fonctionnalité
1. **Configuration** : ajouter toute nouvelle variable d'environnement dans `Settings` (`app/config.py`) et documenter dans `.env.example`.
2. **Modèles & Schémas** : définir les modèles ORM dans `app/models.py` (utiliser `UTCDateTime` de `app/db.py` pour les dates) et les schémas Pydantic dans `app/schemas.py`.
3. **Fournisseur externe** : implémenter le `Protocol` correspondant (`AiProvider`, `SmsProvider`, ou équivalent Push) avec un mode simulation par défaut (`none` / `console`) afin que le backend reste exécutable sans compte externe.
4. **Temps réel** : publier les événements via `publish()` de `app/services/realtime.py` uniquement **après** `db.commit()`.
5. **Vérification** : lancer `ruff check .` et `pytest -q` (voir le skill `intelliflood-testing`).
