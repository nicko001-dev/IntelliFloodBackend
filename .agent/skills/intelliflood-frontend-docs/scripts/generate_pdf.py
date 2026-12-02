"""Génère un PDF lisible pour l'équipe frontend à partir de docs/openapi.json."""

from __future__ import annotations

import argparse
import html
import json
import shutil
import subprocess
import tempfile
from pathlib import Path

DEFAULT_CHROME = "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
METHOD_ORDER = ("get", "post", "put", "patch", "delete")
METHOD_COLORS = {
    "GET": "#1d4ed8",
    "POST": "#15803d",
    "PATCH": "#b45309",
    "PUT": "#7c3aed",
    "DELETE": "#b91c1c",
}

CSS = """
@page { size: A4; margin: 16mm 14mm; }
* { box-sizing: border-box; }
body {
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, sans-serif;
  color: #0f172a; font-size: 11px; line-height: 1.45; margin: 0;
}
h1 { font-size: 22px; margin: 0 0 6px; color: #0f172a; }
h2 {
  font-size: 15px; margin: 22px 0 10px; padding-bottom: 4px;
  border-bottom: 2px solid #0284c7; color: #0369a1; page-break-after: avoid;
}
h3 { font-size: 12px; margin: 12px 0 4px; color: #1e293b; }
p, ul { margin: 4px 0 8px; }
code, pre {
  font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
  background: #f1f5f9; border-radius: 4px;
}
code { padding: 1px 4px; font-size: 10px; }
pre { padding: 8px 10px; font-size: 9.5px; overflow-x: auto; white-space: pre-wrap; border: 1px solid #e2e8f0; }
.header-box {
  background: #f0f9ff; border: 1px solid #bae6fd; border-radius: 8px;
  padding: 14px 16px; margin-bottom: 16px;
}
.meta { color: #475569; font-size: 10.5px; }
.endpoint {
  border: 1px solid #e2e8f0; border-radius: 6px; padding: 10px 12px;
  margin-bottom: 10px; page-break-inside: avoid;
}
.ep-head { display: flex; align-items: center; gap: 8px; margin-bottom: 4px; }
.method {
  color: #fff; font-weight: 700; font-size: 9.5px; padding: 2px 7px;
  border-radius: 4px; min-width: 52px; text-align: center;
}
.path { font-family: ui-monospace, Menlo, monospace; font-weight: 600; font-size: 11.5px; }
.summary { color: #334155; font-weight: 600; margin-bottom: 4px; }
.desc { color: #475569; margin-bottom: 6px; }
table { width: 100%; border-collapse: collapse; margin: 6px 0; font-size: 10px; }
th, td { border: 1px solid #e2e8f0; padding: 4px 6px; text-align: left; vertical-align: top; }
th { background: #f8fafc; font-weight: 600; color: #334155; }
.schema-card {
  border: 1px solid #e2e8f0; border-radius: 6px; padding: 8px 10px;
  margin-bottom: 8px; page-break-inside: avoid;
}
.badge {
  display: inline-block; background: #e2e8f0; color: #334155;
  border-radius: 3px; padding: 1px 5px; font-size: 9px; margin-left: 4px;
}
"""


def _esc(val: object) -> str:
    return html.escape("" if val is None else str(val))


def _ref_name(schema: dict) -> str:
    if "$ref" in schema:
        return schema["$ref"].rsplit("/", 1)[-1]
    if schema.get("type") == "array" and isinstance(schema.get("items"), dict):
        return f"array[{_ref_name(schema['items'])}]"
    if "anyOf" in schema:
        return " | ".join(_ref_name(s) for s in schema["anyOf"] if isinstance(s, dict))
    return schema.get("type", "object")


def _extract_schema(content: dict | None) -> str:
    if not content:
        return ""
    json_ct = content.get("application/json") or next(iter(content.values()), None)
    if not isinstance(json_ct, dict) or "schema" not in json_ct:
        return ""
    return _ref_name(json_ct["schema"])


def _render_endpoint(method: str, path: str, op: dict) -> str:
    m_up = method.upper()
    color = METHOD_COLORS.get(m_up, "#334155")
    parts = [
        '<div class="endpoint">',
        f'<div class="ep-head"><span class="method" style="background:{color}">{m_up}</span>'
        f'<span class="path">{_esc(path)}</span></div>',
    ]
    if op.get("summary"):
        parts.append(f'<div class="summary">{_esc(op["summary"])}</div>')
    if op.get("description"):
        parts.append(f'<div class="desc">{_esc(op["description"])}</div>')

    params = [p for p in op.get("parameters", []) if p.get("in") != "header" or p.get("name", "").startswith("X-")]
    if params:
        rows = "".join(
            f"<tr><td><code>{_esc(p.get('name'))}</code></td><td>{_esc(p.get('in'))}</td>"
            f"<td>{'oui' if p.get('required') else 'non'}</td>"
            f"<td><code>{_esc(_ref_name(p.get('schema', {})))}</code></td></tr>"
            for p in params
        )
        parts.append(
            "<table><tr><th>Paramètre</th><th>Source</th><th>Requis</th><th>Type</th></tr>"
            f"{rows}</table>"
        )

    req_schema = _extract_schema(op.get("requestBody", {}).get("content"))
    if req_schema:
        parts.append(f"<p><strong>Body (JSON) :</strong> <code>{_esc(req_schema)}</code></p>")

    resps = op.get("responses", {})
    if resps:
        resp_items = []
        for code, rdata in resps.items():
            r_schema = _extract_schema(rdata.get("content"))
            label = f"<code>{_esc(code)}</code>"
            if r_schema:
                label += f" → <code>{_esc(r_schema)}</code>"
            elif rdata.get("description"):
                label += f" ({_esc(rdata['description'])})"
            resp_items.append(label)
        parts.append(f"<p><strong>Réponses :</strong> {' · '.join(resp_items)}</p>")

    parts.append("</div>")
    return "\n".join(parts)


def _render_schemas(schemas: dict) -> str:
    cards: list[str] = []
    for name in sorted(schemas):
        s = schemas[name]
        props = s.get("properties", {})
        req = set(s.get("required", []))
        if not props:
            continue
        rows = "".join(
            f"<tr><td><code>{_esc(k)}</code>{' <span class=\"badge\">requis</span>' if k in req else ''}</td>"
            f"<td><code>{_esc(_ref_name(v))}</code></td>"
            f"<td>{_esc(v.get('description', ''))}</td></tr>"
            for k, v in props.items()
        )
        cards.append(
            f'<div class="schema-card"><h3>{_esc(name)}</h3>'
            f"<table><tr><th>Champ</th><th>Type</th><th>Description</th></tr>{rows}</table></div>"
        )
    return "\n".join(cards)


def build_html(spec: dict) -> str:
    info = spec.get("info", {})
    by_tag: dict[str, list[tuple[str, str, dict]]] = {}
    for path, methods in spec.get("paths", {}).items():
        for m in METHOD_ORDER:
            if m in methods:
                op = methods[m]
                tag = (op.get("tags") or ["Général"])[0]
                by_tag.setdefault(tag, []).append((m, path, op))

    sections = []
    for tag, items in by_tag.items():
        eps = "\n".join(_render_endpoint(m, p, op) for m, p, op in items)
        sections.append(f"<h2>{_esc(tag)}</h2>\n{eps}")

    ws_section = """
<h2>Temps réel — WebSocket (/ws)</h2>
<div class="endpoint">
  <div class="ep-head"><span class="method" style="background:#0f766e">WS</span><span class="path">/ws</span></div>
  <div class="desc">Flux d'événements temps réel. Le client peut envoyer <code>"ping"</code> et reçoit <code>{"type": "pong"}</code>.</div>
  <pre>{
  "type": "measurement",
  "point_id": 1, "point_code": "COC-001", "level": "orange",
  "water_height_cm": 65.0, "water_level_pct": 54.2,
  "rise_rate_cm_min": 2.4, "obstruction_pct": 12.0,
  "obstruction_class": "libre", "blockage_detected": false,
  "measured_at": "2026-12-01T15:00:00+00:00"
}</pre>
  <pre>{
  "type": "alert_created | alert_updated",
  "alert": {
    "id": 12, "point_id": 1, "level": "rouge", "status": "open",
    "reason": "...", "message_residents": "...", "message_source": "ia | fallback",
    "created_at": "2026-12-01T15:00:05+00:00"
  }
}</pre>
</div>
"""
    schemas_html = _render_schemas(spec.get("components", {}).get("schemas", {}))
    return f"""<!DOCTYPE html>
<html lang="fr">
<head><meta charset="utf-8"><title>{_esc(info.get('title', 'IntelliFlood API'))}</title><style>{CSS}</style></head>
<body>
  <div class="header-box">
    <h1>{_esc(info.get('title', 'IntelliFlood API'))} — Documentation Frontend</h1>
    <div class="meta">Version {_esc(info.get('version', '1.0.0'))} · OpenAPI {_esc(spec.get('openapi', '3.1.0'))} · Préfixe REST : <code>/api/v1</code></div>
    <p><strong>Authentification :</strong> Routes publiques mobile/habitants sans clé ; routes <code>/authorities/*</code> et <code>/admin/*</code> protégées par l'en-tête <code>X-Admin-Key</code> ; capteurs via <code>X-API-Key</code>.</p>
  </div>
  {''.join(sections)}
  {ws_section}
  <h2>Modèles de données (Schemas)</h2>
  {schemas_html}
</body>
</html>"""


def _find_chrome() -> str:
    if Path(DEFAULT_CHROME).exists():
        return DEFAULT_CHROME
    for candidate in ("google-chrome", "chromium", "chromium-browser"):
        found = shutil.which(candidate)
        if found:
            return found
    raise FileNotFoundError("Google Chrome / Chromium introuvable pour générer le PDF.")


def main() -> None:
    parser = argparse.ArgumentParser(description="Génère le PDF API frontend depuis docs/openapi.json")
    parser.add_argument("--input", default="docs/openapi.json")
    parser.add_argument("--output", default="docs/IntelliFlood_API_Frontend.pdf")
    args = parser.parse_args()

    spec = json.loads(Path(args.input).read_text(encoding="utf-8"))
    out_path = Path(args.output).resolve()
    out_path.parent.mkdir(parents=True, exist_ok=True)
    chrome = _find_chrome()

    with tempfile.NamedTemporaryFile("w", suffix=".html", encoding="utf-8", delete=False) as tmp:
        tmp.write(build_html(spec))
        tmp_path = Path(tmp.name)

    try:
        subprocess.run(
            [
                chrome,
                "--headless",
                "--disable-gpu",
                "--no-pdf-header-footer",
                f"--print-to-pdf={out_path}",
                tmp_path.as_uri(),
            ],
            check=True,
            stdout=subprocess.DEVNULL,
            stderr=subprocess.DEVNULL,
        )
    finally:
        tmp_path.unlink(missing_ok=True)

    print(f"PDF généré : {out_path} ({out_path.stat().st_size} octets)")


if __name__ == "__main__":
    main()
