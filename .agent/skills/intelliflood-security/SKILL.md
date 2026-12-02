---
name: intelliflood-security
description: >-
  Standards de sécurité niveau Senior / Staff Engineer pour IntelliFloodBackend (Java 21, Spring Boot 3.4).
  Couvre OWASP API Security (AuthN/AuthZ, temps constant, anti-DoS, pagination), OWASP LLM Top 10
  (garde-fous Gemini/IA), protection PII (ARTCI / RGPD), durcissement production et conteneur.
  Utiliser pour toute revue, ajout de route, filtre, intégration IA ou configuration.
---

# Sécurité — IntelliFloodBackend (Java 21 / Spring Boot)

## 1. Cryptographie, Authentification & Contrôle d'accès (OWASP API2 / API5)
- **Génération & stockage des clés** :
  - Clés capteurs générées via `SecureRandom` (256 bits, préfixe `if_`) dans `ApiKeyService.java`.
  - Stockage **uniquement** sous forme de hash `SHA-256` (`api_key_hash`) ; la clé brute n'est retournée qu'une seule fois à la création ou rotation (`POST /admin/points`, `POST /admin/points/{id}/rotate-key`).
- **Comparaison en temps constant** : toujours utiliser `ApiKeyService.constantTimeEquals()` (`MessageDigest.isEqual`) pour `X-API-Key`, `X-Admin-Key` et `SENSOR_API_KEY` afin d'éliminer les *timing attacks*.
- **Séparation des périmètres** :
  - `AdminAuthFilter` (`@Order(1)`) protège `/api/v1/admin/**` et `/api/v1/authorities/**` avant tout contrôleur.
  - L'ingestion capteur (`IngestionService.authenticatePoint()`) vérifie la clé sous verrou pessimiste (`PESSIMISTIC_WRITE`) et rejette tout point inactif (`403 Forbidden`).

## 2. Anti-DoS & Maîtrise des ressources (OWASP API4)
- **Rate-Limiting double barrière** (`RateLimitFilter`, `@Order(2)`) :
  - Limite globale par IP sur `/api/v1/**` (hors `/api/v1/health`) : `120 req/min` par défaut (`RATE_LIMIT_GLOBAL_PER_MINUTE`).
  - Limites strictes sur écritures sensibles : `/subscriptions` (`10/h`), `/reports` (`20/h`), `/devices` (`60/h`), `/measurements*` (`120/min`).
  - Réponse uniforme `429 Too Many Requests` (`ApiErrorResponse`) avec en-têtes `X-RateLimit-Limit`, `X-RateLimit-Remaining`, `Retry-After` et purge périodique des buckets expirés.
- **Anti-IP Spoofing** : ne lire `X-Forwarded-For` que si `intelliflood.trust-proxy=true` (derrière Render / nginx / Cloudflare).
- **Pagination & Timeouts obligatoires** :
  - Toute route de liste doit utiliser `PageResponse<T>` avec `size` borné (`@Max(100)`).
  - Tout `RestClient` sortant (Gemini, Anthropic, Twilio, Africa's Talking) doit définir `connectTimeout` et `readTimeout` explicites.

## 3. Sécurité IA / LLM (OWASP LLM Top 10)
- **Zero Agency** : l'IA (`AiMessageService`) n'a aucun outil et **ne décide jamais** le niveau d'alerte (calculé uniquement par `AnalysisService`).
- **Isolation & Validation déterministe** (`MessageGuardrails`) :
  - Séparation `system_instruction` / données JSON utilisateur (`responseMimeType = "application/json"` sur Gemini).
  - Rejet systématique si : longueur > `160` car. (`habitants`) ou `500` car. (`onpc`), présence d'ordre d'évacuation (`FORBIDDEN` Unicode), ou **tout nombre absent** des mesures capteurs (`allowedNumbers()`, tolérance `±0.051`).
  - *Fail-safe* : toute erreur réseau, timeout ou rejet bascule silencieusement sur `fallbackMessages()` sans bloquer l'alerte.

## 4. Protection PII, Gestion des erreurs & Production
- **PII & Anti-énumération** : masquer les numéros (`SubscriptionTransformer.maskPhone()`) et e-mails dans `NotificationLog` et les logs ; `POST /subscriptions` retourne `already_subscribed=true` sans jamais révéler le `token` ; `DELETE /subscriptions/{token}` supprime physiquement l'enregistrement.
- **Zéro fuite technique** : `GlobalExceptionHandler` capture toute `Exception` non gérée et renvoie `500` (`ApiErrorResponse`) sans stacktrace ni détail SQL.
- **Fail-fast production** (`StartupValidator`) : en `ENVIRONMENT=production`, refuse de démarrer si `ADMIN_API_KEY` est par défaut ou `< 16` caractères, ou si `CORS_ORIGINS=*`.
- **Conteneur** : exécution sous utilisateur non-root (`appuser` dans `Dockerfile`), aucun secret commité (`.gitignore`, `.dockerignore`).

> Checklist complète de revue avant PR / mise en production : [security-audit-checklist.md](./references/security-audit-checklist.md).
