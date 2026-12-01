---
name: intelliflood-dev
description: >-
  Guide de développement pour IntelliFloodBackend (Java 21, Spring Boot 3.4, JPA, Flyway).
  Utiliser lors de l'ajout ou la modification d'endpoints, d'entités, de règles métier,
  d'ingestion HTTP/MQTT, de WebSocket ou de fournisseurs externes (Gemini, SMS, Push).
---

# Développement — IntelliFloodBackend (Java 21 / Spring Boot)

## Architecture en couches (`com.intelliflood`)
- `entity/` & `enums/` : entités JPA + énumérations (`AlertLevel`, `ObstructionClass`, etc.).
- `repository/` : `JpaRepository` (`JOIN FETCH`, `PESSIMISTIC_WRITE`, pagination `Page<T>`).
- `dto/` & `transformer/` : records Java 21 + mappers isolés (`PageResponse<T>` pour toute liste).
- `service/` : toute la logique métier avec `try/catch` traduisant les erreurs en `AppException` (`400`–`500`).
- `controller/` : contrôleurs fins sans logique (`@Valid` + `ResponseEntity` sous `/api/v1`).
- `exception/` : `GlobalExceptionHandler` (`@RestControllerAdvice` → `ApiErrorResponse`).

## Invariant métier critique
- **Le niveau d'alerte (`vert`, `orange`, `rouge`) est décidé UNIQUEMENT par `AnalysisService.evaluate()`** à partir des seuils déterministes.
- L'IA (`AiMessageService` : `none`, `gemini`, `anthropic`, `openai_compatible`) rédige uniquement les messages avec repli automatique sur `MessageGuardrails.fallbackMessages()`.

## Procédure pour une nouvelle fonctionnalité
1. **Configuration** : ajouter les propriétés dans `IntelliFloodProperties.java`, `application.properties` et `.env.example`.
2. **Base de données** : créer une migration Flyway `src/main/resources/db/migration/V<N>__*.sql` et mettre à jour l'entité JPA (`ddl-auto=validate`).
3. **Temps réel** : publier sur `/ws` via `RealtimeWebSocketHandler.publishAfterCommit()`.
4. **Documentation & Tests** : annoter avec `@Operation` (Swagger) et lancer `mvn test` (qui régénère `docs/openapi.json` via `OpenApiExportTest`).
