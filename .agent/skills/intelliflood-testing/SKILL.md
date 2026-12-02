---
name: intelliflood-testing
description: >-
  Guide de tests automatisés pour IntelliFloodBackend avec JUnit 5, MockMvc et Maven (Java 21).
  Utiliser pour exécuter la suite de tests, diagnostiquer un échec ou écrire de nouveaux tests
  (logique métier, API REST, pagination, rate-limit 429, IA Gemini mockée).
---

# Tests — IntelliFloodBackend (Java 21 / Maven)

## Commande de référence
```bash
JAVA_HOME=/Users/macbookairm1/.sdkman/candidates/java/21.0.5-tem mvn test
```
Cibler une classe de test :
```bash
JAVA_HOME=/Users/macbookairm1/.sdkman/candidates/java/21.0.5-tem mvn test -Dtest=ApiIntegrationTest
```

## Organisation de la suite (`src/test/java/com/intelliflood/`)
- `AnalysisServiceTest` : tests unitaires purs de `AnalysisService` (filtrage médiane+MAD, pente, obstruction, règle combinée).
- `MessageGuardrailsTest` : encodage GSM-7, blocage des ordres d'évacuation, chiffres autorisés.
- `AiMessageServiceTest` : mocks HTTP (`HttpServer` JDK 21) pour Google Gemini (`source="ia"`, rejet hallucination, repli erreur 500 / clé absente).
- `RateLimitFilterTest` : vérification du `429 Too Many Requests`, `X-RateLimit-*` et `Retry-After`.
- `ApiIntegrationTest` : bout-en-bout `MockMvc` + Flyway + H2 (`200`, `201`, `400`, `401`, `404`, `409`, pagination `PageResponse`).
- `OpenApiExportTest` : export automatique de `/openapi.json` vers `docs/openapi.json`.

## Règle de non-régression
Ne jamais marquer une tâche terminée sans avoir exécuté `mvn test` avec `0` échec après la dernière modification.
