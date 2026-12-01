# Site maps

Each `*.json` here (except `shapes.json`, which is generated) is a list of site rows: the real place a walkthrough's
objective happens, drawn from the community map of the game at gtadb.org (CC BY 4.0).

```json
{
 "kind": "ROBBERY", "title": "Brooks Boatworks (Kolt & Associates)",   // must match the walkthrough row exactly
 "site": "Brooks Boatworks",          // the place shown
 "x": -6557, "y": 4338, "span": 110,  // centre in world metres (north up) and metres across the map
 "confidence": "medium",              // high or medium that this is the right spot; otherwise leave the row out
 "labels": [{"t": "main warehouse", "x": 40, "y": 30}],    // 1-8 names, each at most 22 characters
 "areas": [{"label": "main gate", "kind": "hazard", "x": 61, "y": 48, "w": 11, "h": 6}],  // optional hazard/pickup boxes
 "points": [{"steps": [1], "x": 50, "y": 63, "label": "fence climb"}],  // the route on the site, in step order
 "off": [6],                          // steps that happen somewhere else (the drive there, the trip home)
 "legend": [{"kind": "hazard", "label": "Guarded gate: go round it"}],
 "note": "What is uncertain about this map, at most 220 characters."
}
```

Grid: 100 wide, 70 tall, origin top left; one unit is span/100 metres. Stops are at least 9 apart and 6 from an edge.

Tools:
- `.cache/venv/bin/python tools/site_map.py X Y SPAN --preview out.png` traces one place and numbers its buildings.
- `.cache/venv/bin/python tools/site_map.py --file content/sites/NAME.json --previews DIR` previews a file's sites with
  their stops and labels.
- `python3 tools/check_maps.py content/sites/NAME.json` checks a file against the walkthroughs.
- `.cache/venv/bin/python tools/site_map.py --all` regenerates `shapes.json`; then run `tools/build_pack.py`.
