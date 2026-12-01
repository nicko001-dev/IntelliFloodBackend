"""Exporte le schéma OpenAPI (Swagger) de l'application vers docs/openapi.json."""

import json
from pathlib import Path

from app.main import app

OUT = Path(__file__).resolve().parent.parent / "docs" / "openapi.json"


def main() -> None:
    schema = app.openapi()
    OUT.parent.mkdir(parents=True, exist_ok=True)
    OUT.write_text(json.dumps(schema, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")
    print(f"Schéma OpenAPI exporté : {OUT} ({len(schema.get('paths', {}))} routes)")


if __name__ == "__main__":
    main()
