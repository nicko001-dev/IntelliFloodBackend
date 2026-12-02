# Checklist d'Audit Sécurité — IntelliFloodBackend

À vérifier avant toute PR critique ou déploiement en production (Render) :

## Authentification & Accès
- [ ] Aucune nouvelle route `/api/v1/admin/**` ou `/api/v1/authorities/**` ne contourne `AdminAuthFilter`.
- [ ] Aucune comparaison de secret/clé avec `String.equals()` (utiliser `ApiKeyService.constantTimeEquals()`).
- [ ] Les clés capteurs ne sont jamais loggées en clair ni stockées sans `hashKey()`.

## Anti-DoS & Validation
- [ ] Tout nouvel endpoint de liste est paginé (`PageResponse<T>`, `size <= 100`).
- [ ] Tout DTO d'entrée utilise Jakarta Validation (`@NotBlank`, `@Size`, `@DecimalMin/@DecimalMax`, `@Pattern`).
- [ ] Tout appel HTTP sortant via `RestClient` configure `connectTimeout` et `readTimeout`.
- [ ] `TRUST_PROXY=true` est activé sur Render pour que `RateLimitFilter` isole les vraies IP clientes.

## Données & Erreurs
- [ ] Aucune `@Entity` JPA n'est retournée directement par un contrôleur (passer par `transformer/` → `dto/`).
- [ ] Aucune stacktrace, requête SQL ou variable d'environnement n'est exposée dans `ApiErrorResponse`.
- [ ] Les numéros de téléphone et e-mails sont masqués dans `NotificationLog` et les logs applicatifs.

## IA / LLM
- [ ] `AiMessageService` reste purement rédactionnel (aucune influence sur `AlertLevel`).
- [ ] Toute nouvelle sortie IA passe par `MessageGuardrails.validateAiOutput()` avant stockage ou envoi.

## Production & Secrets
- [ ] `ENVIRONMENT=production`, `ADMIN_API_KEY` (≥ 16 car. aléatoires), `CORS_ORIGINS` explicite (pas `*`).
- [ ] Aucun `.env`, `*.db`, `*.json.key`, `serviceAccount*.json` n'est suivi par Git.
