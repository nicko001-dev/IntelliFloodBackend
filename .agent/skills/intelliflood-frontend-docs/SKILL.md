---
name: intelliflood-frontend-docs
description: >-
  Met à jour la spécification OpenAPI et génère le fichier PDF de documentation API
  destiné à l'équipe frontend (`docs/IntelliFlood_API_Frontend.pdf`). Utiliser dès qu'une
  route, un schéma Pydantic ou un événement WebSocket est ajouté/modifié, ou lorsque
  l'utilisateur demande le PDF ou la doc API à envoyer au frontend.
---

# Documentation PDF Frontend — IntelliFloodBackend

## Prérequis
- `docs/openapi.json` à jour (généré par `scripts/export_openapi.py`).
- Google Chrome installé (`/Applications/Google Chrome.app/Contents/MacOS/Google Chrome`) pour l'impression HTML → PDF sans dépendance externe.

## Procédure de mise à jour et génération

1. **Régénérer `docs/openapi.json`** (après toute modification de route ou schéma) :
   - Via l'image Docker du projet :
     ```bash
     docker run --rm -v "$PWD:/srv" intelliflood-backend:latest python -m scripts.export_openapi
     ```
   - Ou directement en local si l'environnement Python du projet est activé :
     ```bash
     python -m scripts.export_openapi
     ```

2. **Générer le PDF** avec [generate_pdf.py](./scripts/generate_pdf.py) :
   ```bash
   python3 .agent/skills/intelliflood-frontend-docs/scripts/generate_pdf.py
   ```
   Options disponibles :
   - `--input docs/openapi.json` (par défaut)
   - `--output docs/IntelliFlood_API_Frontend.pdf` (par défaut)

3. **Vérifier le résultat** :
   - Contrôler que `docs/IntelliFlood_API_Frontend.pdf` existe et est non vide.
   - Note : `docs/*.pdf` est ignoré dans `.gitignore` (non versionné).
