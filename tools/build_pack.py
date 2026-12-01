#!/usr/bin/env python3
"""Builds app/src/main/assets/content/pack.json, the guide that ships inside the app.

Input: one or more JSON files, each an array of rows with the keys
  kind, region, category, title, summary, body, confidence, sources
(the research format). Rows are kept in file order, which for missions is the story order.

  tools/build_pack.py VERSION content/missions.json content/explore.json content/reference.json

Build advice in content/builds/*.json ({"kind", "title", "build"}) is attached the same way.
Mini-maps in content/maps/*.json ({"kind", "title", "map"}) are attached to the row with the same kind and title.

Rules applied here so they are applied the same way every time:
  - rows marked low confidence are left out;
  - rows marked medium confidence say so on the page;
  - sources become a short "Sources" list at the foot of the page;
  - duplicate titles within a kind are dropped (first one wins).
The script prints what it kept and dropped; it never invents or rewrites content.
"""
import json, re, sys
from pathlib import Path

KINDS = {"MISSION", "PERSONAL", "ROBBERY", "ACTIVITY", "COLLECTIBLE", "CARDS", "VEHICLE", "WEAPON", "STYLE", "FOOD", "LOCAL", "REFERENCE"}
REGIONS = {"", "Vice City", "Leonida Keys", "Grassrivers", "Port Gellhorn", "Ambrosia", "Mount Kalaga"}
OUT = Path(__file__).resolve().parent.parent / "app/src/main/assets/content/pack.json"


def host(url: str) -> str:
    return re.sub(r"^www\.", "", re.sub(r"^https?://([^/]+).*$", r"\1", url))


def main() -> None:
    version = int(sys.argv[1])
    maps = {}
    # The box sketches in content/maps are no longer shipped: they drew a whole journey from descriptions. They stay in
    # the repository as the record of which entries wanted a map.
    # Site maps replace sketches: the real outlines of the place the objective happens (see tools/site_map.py).
    sites_dir = Path(__file__).resolve().parent.parent / "content/sites"
    shapes = json.loads((sites_dir / "shapes.json").read_text()) if (sites_dir / "shapes.json").exists() else {}
    sited = 0
    for path in sorted(sites_dir.glob("*.json")):
        if path.name == "shapes.json":
            continue
        for item in json.loads(path.read_text()):
            traced = shapes.get(f'{item["x"]:.0f},{item["y"]:.0f},{item["span"]:.0f}')
            if not traced or not item.get("points"):
                continue
            maps[(item.get("kind"), item.get("title"))] = {
                "site": item.get("site", ""), "span": item["span"], "shapes": traced,
                "labels": item.get("labels", []), "areas": item.get("areas", []), "points": item["points"],
                "legend": item.get("legend", []), "note": item.get("note", ""),
            }
            sited += 1
    print(f"{sited} site maps")
    mapped = 0
    builds = {}
    for path in sorted((Path(__file__).resolve().parent.parent / "content/builds").glob("*.json")):
        for item in json.loads(path.read_text()):
            if item.get("build"):
                builds[(item.get("kind"), item.get("title"))] = item["build"]
    advised = 0
    entries, seen, dropped = [], set(), {"low": 0, "bad": 0, "duplicate": 0}
    for path in sys.argv[2:]:
        for row in json.loads(Path(path).read_text()):
            kind, title = str(row.get("kind", "")), str(row.get("title", "")).strip()
            region = str(row.get("region", "")).strip()
            if kind not in KINDS or not title or region not in REGIONS:
                dropped["bad"] += 1
                continue
            confidence = str(row.get("confidence", "medium")).lower()
            if confidence == "low":
                dropped["low"] += 1
                continue
            key = (kind, re.sub(r"[^a-z0-9]", "", title.lower()))
            if key in seen:
                dropped["duplicate"] += 1
                continue
            seen.add(key)
            body = str(row.get("body", "")).strip()
            if body and confidence != "high":
                body += "\n\n*Not yet cross-checked against a second source.*"
            sources = [s for s in row.get("sources", []) if isinstance(s, str) and s.startswith("http")][:3]
            if body and sources:
                body += "\n\n### Sources\n" + "\n".join(f"- [{host(s)}]({s})" for s in sources)
            entry = {
                "kind": kind, "region": region, "category": str(row.get("category", "")).strip() or "General",
                "title": title, "summary": str(row.get("summary", "")).strip(), "body": body,
            }
            if (kind, title) in maps and body:
                entry["map"] = maps[(kind, title)]
                mapped += 1
            if (kind, title) in builds and body:
                entry["build"] = builds[(kind, title)]
                advised += 1
            entries.append(entry)
    OUT.write_text(json.dumps({"version": version, "entries": entries}, ensure_ascii=False, indent=1) + "\n")
    by_kind = {}
    for e in entries:
        by_kind[e["kind"]] = by_kind.get(e["kind"], 0) + 1
    print(f"pack v{version}: {len(entries)} entries {by_kind}; with a write-up: {sum(1 for e in entries if e['body'])}; with a map: {mapped}; with build advice: {advised}; dropped {dropped}")


if __name__ == "__main__":
    main()
