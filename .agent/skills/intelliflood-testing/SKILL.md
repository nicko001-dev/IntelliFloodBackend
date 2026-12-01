---
name: intelliflood-testing
description: >-
  Guide de tests automatisés pour IntelliFloodBackend avec pytest.
  Utiliser pour exécuter la suite de tests, diagnostiquer un échec ou écrire de nouveaux tests
  (logique métier, API FastAPI, WebSocket, IA, SMS/Push mockés, MQTT).
---

# Tests — IntelliFloodBackend

## Commandes de référence (alignées sur `.github/workflows/ci.yml`)
```bash
pytest -q
```
Pour cibler un fichier précis :
```bash
pytest -q tests/test_analysis.py
```

## Organisation de la suite (`tests/`)
- `tests/conftest.py` : fixtures partagées (`ENVIRONMENT=test`, base SQLite isolée, client FastAPI `TestClient`).
- `tests/test_analysis.py` : tests unitaires purs de `app/services/analysis.py` (aucune DB requise).
- `tests/test_api.py` : tests de bout en bout des routes REST et du WebSocket `/ws`.
- `tests/test_messages_ai.py` : validation des sorties IA, garde-fous anti-invention, encodage GSM-7 et messages de secours.
- `tests/test_providers_mqtt.py` : mocks des fournisseurs SMS/Push et ingestion MQTT (`handle_message()`).

## Cas limites à couvrir pour toute nouvelle évolution
1. **Capteurs & filtrage** : lectures hors plage (`< 2 cm` ou `> 400 cm`), valeurs aberrantes, `batch` dans le désordre et mesures différées (`state_updated=False`).
2. **Machine à états des alertes** : escalade (`vert -> orange -> rouge`), désescalade sans doublon, cooldown anti-spam (`alert_cooldown_seconds`), retour au vert.
3. **Sécurité** : `401` sans `X-API-Key` / `X-Admin-Key`, `403` sur point désactivé (`active=False`).
4. **Fournisseurs externes** : toujours mocker les appels HTTP (`httpx`) et vérifier le comportement de repli (`fallback`).
5. **Non-régression** : ne jamais marquer une tâche terminée sans avoir exécuté `pytest -q` après la dernière modification.
