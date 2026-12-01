---
name: intelliflood-clean-code
description: >-
  Standards d'architecture et Clean Code niveau Senior / Staff Engineer pour IntelliFloodBackend
  (Java 21, Spring Boot 3.4, Maven, Flyway). Couvre la séparation stricte des couches, les idiomes
  Java 21, la prévention N+1 JPA, les transactions hors I/O et la discipline Flyway.
  Utiliser lors de toute création, modification ou revue de code Java.
---

# Clean Code & Architecture — IntelliFloodBackend (Java 21)

## 1. Architecture en couches stricte
Sens unique des dépendances : `controller` → `service` → `repository` / `entity`, avec `transformer` ↔ `dto` et `exception` transverse.
- **`controller/`** : **zéro logique métier**, zéro `if` métier, zéro accès `Repository`. Uniquement `@Valid`, délégation à un `service`, et retour `ResponseEntity` (`200`, `201`, `204`).
- **`service/`** : porte toute la logique métier. Toute erreur technique ou métier est interceptée par `try/catch` et traduite en `AppException` typée (`400`, `401`, `403`, `404`, `409`, `422`, `429`, `500`), puis formatée uniformément par `GlobalExceptionHandler`.
- **`transformer/`** : isole 100 % du mapping `Entity` ↔ `DTO` via **MapStruct** (`@Mapper(componentModel = MappingConstants.ComponentModel.SPRING, unmappedTargetPolicy = ReportingPolicy.ERROR)`), avec `@MappingTarget` + `NullValuePropertyMappingStrategy.IGNORE` pour les `PATCH`. Aucune `@Entity` JPA ne doit être exposée dans une réponse HTTP.
- **`AnalysisService`** : cœur métier **pur** (sans accès DB ni HTTP), testable unitairement en quelques millisecondes.

## 2. Idiomes Java 21
- **Immuabilité par défaut** : utiliser des `record` Java 21 pour les DTOs, snapshots internes (`DispatchSnapshot`), résultats (`Evaluation`, `FilterResult`) et contextes (`AlertContext`).
- **Injection par constructeur uniquement** : champs `private final`, zéro `@Autowired` sur champ.
- **Clarté & concision** : *early returns* pour éviter l'imbrication, *switch expressions*, pas de *magic numbers* (constantes nommées), méthodes courtes (< 30 lignes) à responsabilité unique.

## 3. Performance JPA, Transactions & Virtual Threads
- **`open-in-view=false`** : strictement activé dans `application.properties` (aucun lazy-loading implicite dans les contrôleurs).
- **Zéro requête N+1** : utiliser `JOIN FETCH` (avec `countQuery` explicite sur les requêtes paginées `Page<T>`) dans les repositories.
- **`@Transactional(readOnly = true)`** : obligatoire sur les services/méthodes de lecture pure (désactive le *dirty checking* Hibernate).
- **Règle d'or transactionnelle** : **aucun appel réseau externe (Gemini, SMS, Push, SMTP) dans une transaction DB**. Utiliser `TransactionTemplate` en 3 temps (*Read Snapshot → External I/O → Persist Result*), et publier sur WebSocket uniquement dans `afterCommit()` (`RealtimeWebSocketHandler.publishAfterCommit()`).
- **Virtual Threads** (`spring.threads.virtual.enabled=true`) : éviter `synchronized` autour d'appels I/O bloquants pour ne pas *pinner* les *carrier threads*.

## 4. Flyway & Validation
- Toute évolution de schéma passe par une nouvelle migration immuable `src/main/resources/db/migration/V<N>__description.sql` (compatible PostgreSQL et H2 `MODE=PostgreSQL`), avec `spring.jpa.hibernate.ddl-auto=validate`.
- Ne jamais modifier une migration déjà appliquée.
- Toujours exécuter `mvn test` avant de conclure une tâche.

> Exemples concrets « Anti-pattern vs Pattern Senior » : [java21-spring-patterns.md](./references/java21-spring-patterns.md).
