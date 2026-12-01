# Patterns Java 21 / Spring Boot — IntelliFloodBackend

## 1. Contrôleur pur (zéro logique)
**À éviter** : valider des seuils ou interroger un `Repository` dans un `@RestController`.
**Pattern attendu** :
```java
@PostMapping("/points")
public ResponseEntity<PointCreated> createPoint(@Valid @RequestBody PointCreate payload) {
    return ResponseEntity.status(HttpStatus.CREATED).body(adminService.createPoint(payload));
}
```

## 2. Service avec `try/catch` et `AppException` typée
**Pattern attendu** :
```java
@Transactional
public ZoneOut createZone(ZoneCreate payload) {
    try {
        if (zoneRepo.existsBySlug(slug)) {
            throw new ConflictException("Ce slug existe déjà"); // -> HTTP 409
        }
        return zoneTransformer.toOut(zoneRepo.save(zone));
    } catch (AppException ex) {
        throw ex;
    } catch (Exception ex) {
        throw new InternalErrorException("Erreur lors de la création de la zone", ex); // -> HTTP 500
    }
}
```

## 3. Transactions courtes hors I/O réseau (`DispatchService`)
**À éviter** : `@Transactional` sur une méthode qui appelle Gemini/Twilio/FCM.
**Pattern attendu** :
1. `txTemplate.execute(...)` → charger un `record` snapshot immuable et libérer la connexion DB.
2. Appels HTTP externes (IA, SMS, Push) hors transaction.
3. `txTemplate.executeWithoutResult(...)` → persister les résultats et publier l'événement WebSocket dans `afterCommit()`.

## 4. Pagination JPA sans N+1
**Pattern attendu** :
```java
@Query(
    value = "SELECT a FROM Alert a JOIN FETCH a.point p JOIN FETCH p.zone WHERE ...",
    countQuery = "SELECT COUNT(a) FROM Alert a JOIN a.point p WHERE ..."
)
Page<Alert> search(..., Pageable pageable);
```
