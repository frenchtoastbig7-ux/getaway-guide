# Pocket Guide

An unofficial, fan-made Android companion for Grand Theft Auto VI. The guide ships inside the app and works offline:
story missions in play order, things to find by region, and reference pages, with your progress tracked per
playthrough. AI is an optional extra on top, never a requirement. The app contains no game artwork.

> Not affiliated with, endorsed by or sponsored by Rockstar Games or Take-Two Interactive. Grand Theft Auto is a
> trademark of Take-Two Interactive Software, Inc.

## What it does

- **Map (home).** Tap a region of Leonida, pick what you're after there (Story, Loot, Easter eggs, Collectibles,
  Activities) and open the walkthrough for any entry. Out of the box the map is hand-drawn for this app from the layout of the
  game world (simplified outlines in a map-like style); it is not the in-game map artwork, which is Rockstar's.
  Import a screenshot or photo of your own map and it becomes the home map, with the regions as labels you can
  hold and drag to where they really are.
- **Playthroughs.** `+ New Playthrough` asks how you want to play and the character build you intend. Ticks are kept
  per playthrough, so the home card always shows how far the story is and which mission is next.
- **Story / Explore / Reference.** The same pages as lists: the story in play order, everything else by region, and
  reference sections for characters, vehicles, weapons, locations, activities, money and cheats.
- **Ask.** Free-form questions. Claude is told the active playthrough's play style, build and progress, and is asked
  not to spoil anything past the last mission you completed.
- **AI button.** Opens the assistant you already pay for (Claude or ChatGPT) in a browser panel inside the guide, with
  your question and playthrough filled in. You sign in on the provider's own page with your own subscription; the app
  never sees the login or the chat and runs no script in the page. Gemini opens in its own app or the phone's browser,
  because Google refuses sign-in from browsers embedded in other apps.
- **My pins.** Drop your own pins on the same map picture.

## The built-in guide

`app/src/main/assets/content/pack.json` is loaded into the database on first run and again whenever an update carries a
newer version. An update refreshes built-in pages only: ticks, notes the player wrote and entries they added are kept.

The pack is built from the research files in `content/` with `tools/build_pack.py VERSION content/missions.json
content/explore.json content/reference.json`. Every row there was written for this app, in its own words, from public
guides and wikis, and carries its sources and a confidence. The build drops low-confidence rows, marks single-source
ones on the page, and lists sources under each write-up. Nothing is filled in by guessing: a mission with no confirmed
region has none, and a mission with no confirmed walkthrough has none.

Players can add their own entries and write or edit the notes on any page.

## AI extras (optional)

- The **AI button** opens the player's own Claude or ChatGPT subscription in a browser panel (see above).
- A **Claude API key** in Settings adds a built-in chat and AI drafts for pages the guide does not cover
  (`ai/ClaudeService.kt`, with Anthropic's web search tool). AI drafts are labelled as such. Usage is billed to the key.

## Build

Same toolchain as the other Pocket apps: JDK 21, AGP 9.4, Compose, compileSdk 37.2, minSdk 31. Storage is plain SQLite
(`data/GuideDb.kt`), with no server.

```bash
./gradlew :app:assembleDebug :app:testDebugUnitTest
```

Debug builds can be filled with obviously fake sample rows for looking at the screens:

```bash
adb shell am start -a com.sovereignedge.pocketguide.SEED_DEMO -n com.sovereignedge.pocketguide.debug/com.sovereignedge.pocketguide.MainActivity
```

Release signing reads `pocketguide.storeFile`, `pocketguide.storePassword`, `pocketguide.keyAlias` and
`pocketguide.keyPassword` from `~/.gradle/gradle.properties`.

## Licence

Apache License 2.0. Copyright 2026 Sovereign Edge Inc. See `LICENSE` and `NOTICE`.
