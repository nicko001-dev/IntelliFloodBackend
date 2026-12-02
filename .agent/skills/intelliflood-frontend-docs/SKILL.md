---
name: intelliflood-frontend-docs
description: >-
  Met à jour la spécification OpenAPI (SpringDoc) et génère le fichier PDF de documentation API
  destiné à l'équipe frontend (`docs/IntelliFlood_API_Frontend.pdf`). Utiliser dès qu'une
  route, un DTO ou un événement WebSocket est ajouté/modifié, ou lorsque l'utilisateur demande le PDF.
---

# Documentation PDF Frontend — IntelliFloodBackend

## Procédure de mise à jour et génération

1. **Régénérer `docs/openapi.json`** (exécuté automatiquement par `OpenApiExportTest` lors de `mvn test`) :
   ```bash
   JAVA_HOME=/Users/macbookairm1/.sdkman/candidates/java/21.0.5-tem mvn test -Dtest=OpenApiExportTest
   ```

2. **Générer le PDF** avec [generate_pdf.py](./scripts/generate_pdf.py) (Google Chrome headless) :
   ```bash
   python3 .agent/skills/intelliflood-frontend-docs/scripts/generate_pdf.py
   ```
   Sortie par défaut : `docs/IntelliFlood_API_Frontend.pdf` (ignoré par Git via `.gitignore`).

3. **Vérifier le résultat** :
   - Contrôler que `docs/IntelliFlood_API_Frontend.pdf` existe et est non vide.
