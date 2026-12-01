---
name: intelliflood-security
description: >-
  Règles de sécurité pour IntelliFloodBackend : authentification par clés API, garde-fous IA,
  protection des données personnelles (PII), limitation de débit et checklist production.
  Utiliser lors de toute modification liée à l'auth, aux routes publiques, à l'IA ou à la config.
---

# Sécurité — IntelliFloodBackend

## Authentification et contrôle d'accès
- **Clés capteurs (`X-API-Key`)** : stockées hachées en SHA-256 (`hash_key()` dans `app/security.py`), affichées une seule fois à la création ou rotation (`POST /admin/points`, `POST /admin/points/{id}/rotate-key`).
- **Comparaison en temps constant** : toujours utiliser `_eq()` (`hmac.compare_digest`) pour comparer `X-Admin-Key`, `SENSOR_API_KEY` ou les hashes de clés.
- **Clé admin (`X-Admin-Key`)** : protéger systématiquement toute nouvelle route `/authorities/*` ou `/admin/*` avec `Depends(require_admin)`.

## Garde-fous IA (`app/services/messages.py` & `app/services/ai.py`)
- Toute sortie LLM doit passer par `validate_ai_output()` avant envoi ou stockage :
  - Longueur max : `160` caractères (`habitants`, converti en GSM-7 via `to_sms_text()`), `500` caractères (`onpc`).
  - Interdiction stricte d'ordres d'évacuation (`_FORBIDDEN`).
  - Vérification que tous les nombres présents dans les messages proviennent des données capteurs (`_allowed_numbers()`).
- En cas de rejet ou d'erreur réseau/timeout, utiliser `fallback_messages()` sans lever d'exception.

## Protection des données personnelles (PII) et anti-abus
- **Masquage dans les logs et réponses** : utiliser `mask_phone()` (`app/utils.py`) et masquer les adresses e-mail dans `NotificationLog`.
- **Désinscription** : `DELETE /subscriptions/{token}` effectue une suppression réelle en base (`db.delete(sub)`).
- **Réinscription** (`POST /subscriptions`) : ne jamais révéler le `token` ni modifier une inscription existante tant que la vérification OTP n'est pas implémentée.
- **Rate limiting** : appliquer `RateLimiter` (`app/ratelimit.py`) sur tout nouvel endpoint public en écriture (`citizens.py`).

## Checklist pré-commit et production
- Ne jamais commiter `.env`, `*.db`, `*.json.key`, `serviceAccount*.json`, `firebase-*.json` (vérifier `.gitignore`).
- En `ENVIRONMENT=production`, `Settings.assert_production_ready()` (`app/config.py`) bloque le démarrage si :
  - `ADMIN_API_KEY` vaut la valeur par défaut ou fait moins de 16 caractères ;
  - `CORS_ORIGINS` vaut `*`.
