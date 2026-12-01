---
name: intelliflood-clean-code
description: >-
  Standards de qualité de code et de lint pour IntelliFloodBackend (Python 3.11+, Ruff).
  Utiliser lors de toute création, modification ou revue de code Python dans le projet.
---

# Clean Code — IntelliFloodBackend

## Linter et configuration (`pyproject.toml`)
Toujours exécuter avant de conclure une modification :
```bash
ruff check .
```
Règles actives dans `pyproject.toml` :
- `target-version = "py311"`, `line-length = 130`
- Jeux de règles : `E`, `F`, `I` (tri des imports), `UP` (syntaxe moderne Python 3.11+), `B` (flake8-bugbear)
- Exceptions configurées : `B008` (`Depends()` FastAPI) et `E501` (textes français longs).

## Conventions du projet
1. **Typage et imports** : utiliser `from __future__ import annotations` dans les modules métier et des annotations de type explicites (`str | None`, `list[...]`, `dict[...]`).
2. **Fonctions courtes et ciblées** : privilégier les retours anticipés (*early returns*), éviter les imbrications profondes et extraire des helpers nommés plutôt que dupliquer une logique (ex. entre ingestion HTTP et MQTT).
3. **Réutilisation des utilitaires existants** :
   - Helpers de routeurs : `get_zone_or_404()`, `get_point_or_404()`, `alert_out()`, `unique_slug()` (`app/deps.py`).
   - Utilitaires : `utcnow()`, `mask_phone()`, `normalize_phone()` (`app/utils.py`).
   - Enums métier : `AlertLevel`, `ObstructionClass`, `AlertStatus`, `Connectivity`, `Channel`, `NotificationStatus` (`app/enums.py`).
4. **Commentaires et docstrings** : docstrings concises en français pour les modules/fonctions publiques ; commentaires réservés au *pourquoi* (ex. contraintes ESP32, anti-spam, GSM-7), pas au *quoi*.
5. **Intégrité** : préserver les commentaires et docstrings existants non liés à la modification en cours.
