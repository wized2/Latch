<p align="center">
  <img src="assets/latch-logo.svg" width="96" height="96" alt="Latch logo"/>
</p>

<h1 align="center">Latch</h1>

<p align="center">
  <b>Privacy-first Android automation</b><br/>
  Local <i>if → then</i> rules. No account, no cloud, no ads, no trackers.
</p>

<p align="center">
  <a href="https://github.com/wized2/Latch/actions/workflows/build.yml"><img src="https://github.com/wized2/Latch/actions/workflows/build.yml/badge.svg" alt="Build"/></a>
  <a href="https://github.com/wized2/Latch/releases/latest"><img src="https://img.shields.io/github/v/release/wized2/Latch?label=release" alt="Release"/></a>
  <a href="https://github.com/wized2/Latch/stargazers"><img src="https://img.shields.io/github/stars/wized2/Latch?style=social" alt="Stars"/></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-MIT-blue.svg" alt="MIT"/></a>
  <img src="https://img.shields.io/badge/Android-8%2B-green.svg" alt="Android 8+"/>
</p>

<p align="center">
  <a href="https://wized2.github.io/Latch/"><b>Website</b></a> ·
  <a href="https://github.com/wized2/Latch/releases/latest"><b>Download APK</b></a> ·
  <a href="README.es.md"><b>Español</b></a>
</p>

## Screenshots

| Home | Settings | Settings (more) | Edit rule |
|:---:|:---:|:---:|:---:|
| <img src="docs/screenshots/01_home.png" width="160" alt="Home"/> | <img src="docs/screenshots/02_settings.png" width="160" alt="Settings"/> | <img src="docs/screenshots/03_settings_scrolled.png" width="160" alt="Settings more"/> | <img src="docs/screenshots/04_edit_rule.png" width="160" alt="Edit rule"/> |

## Engine (always-on)

- **Sticky foreground monitor** (`specialUse`) hosts **dynamic** receivers (Wi‑Fi, power, screen, …)
- **Accessibility** for instant **App opened** rules (Usage access is fallback only)
- **Exact alarms** for daily time windows
- **Shizuku/root** for elevated actions — bound only while a command runs

## Features

### Triggers
Battery · charger · headphones · daily time · boot · **Wi‑Fi** · **SSID** · **Bluetooth** · **app opened** · screen · **custom broadcast**

### Actions (chainable)
Notify · toast · ringer · **open app** · **open URL** · **brightness** · **shell** (optional root) · wait · **plugin broadcast**

### More
- Multi-step action lists per rule  
- Cooldown + notes on each rule, fire count and last-fired time  
- Tag filters, sort by recent, undo delete, timed pause (1 h / 8 h)  
- Rule-to-rule actions (enable / disable / run by name), profile switching  
- Variables: `%battery %ssid %time %date %day %profile %rule %charging %wifi`  
- **Search** on the home list (name / trigger)  
- Home-screen **widget** (toggle a rule)  
- **Plugin API** for other FOSS apps  
- JSON export / import of recipes  
- Material You theme (light / dark / system, seed color chips)  

## Elevated access

Optional **Shizuku** (preferred) or root `su` for shell / `svc` style actions. Enable in Settings and grant when prompted.

## Privacy

No analytics, no accounts, no telemetry. Rules stay on device unless you export them. The `INTERNET` permission is used only by the optional **HTTP GET** action, which accepts `http://` and `https://` URLs and logs the host only (never the query string).

## Plugin API

```text
com.endroid.latch.api.FIRE_TRIGGER   extra trigger=<string>
com.endroid.latch.api.RUN_RULE       extra rule_id=<uuid>
```

Any installed app can send these broadcasts, so they can be switched off in Settings (**Plugin API**). When off, Latch ignores them. Turn it off if you have rules with shell actions and do not use plugins.

## Stable vs beta

| Channel | Branch | Application id |
|---------|--------|----------------|
| Stable | `main` | `com.endroid.latch` |
| Beta | `beta` | `com.endroid.latch.beta` |

## Install

- [Latest release APK](https://github.com/wized2/Latch/releases/latest)
- Or build from source (below)

## Build

```bash
./gradlew assembleRelease
```

## Related

| Project | What |
|---------|------|
| **[Fern](https://github.com/wized2/Fern)** | Material You system monitor (CPU, RAM, battery, Shizuku) |


## Why Latch vs others?

| | Latch | Tasker | MacroDroid |
|--|-------|--------|------------|
| Cloud / account | Never | Optional | Optional |
| Trackers / ads | None | None (paid) | Free has limits |
| Open source | MIT | No | No |
| Shizuku / root optional | Yes | Plugin ecosystem | Limited |
| Beginner recipes | JSON packs in `/recipes` | Community | Built-in |

## Install options

- **GitHub Releases** — [latest APK](https://github.com/wized2/Latch/releases/latest)
- **[Obtainium](https://github.com/ImranR98/Obtainium)** — add `https://github.com/wized2/Latch` for update checks
- **F-Droid / IzzyOnDroid** — metadata prepared under `fastlane/`; listing pending

## Recipe packs

Import JSON from [`recipes/`](recipes/) (work Wi‑Fi silent, headphones → music, night silent, low battery, boot notify, …).


## Why Latch?

Tasker-class power without cloud accounts or trackers. Rules are plain local data; optional elevation is explicit.


## Example recipes

See [docs/RECIPES.md](docs/RECIPES.md) and JSON under `recipes/`.

OEM battery tips: [docs/OEM_BATTERY.md](docs/OEM_BATTERY.md).

## Contributing

Growth norms (no fake stars / spam): [docs/GROWTH.md](docs/GROWTH.md).


1. Read **[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)**.
2. Work on **`beta`** and open PRs against **`beta`** (`com.endroid.latch.beta`).
3. Grab a [good first issue](https://github.com/wized2/Latch/labels/good%20first%20issue).

Spanish overview: [README.es.md](README.es.md).

## Example recipes

See [docs/RECIPES.md](docs/RECIPES.md) and JSON under `recipes/`.

OEM battery tips: [docs/OEM_BATTERY.md](docs/OEM_BATTERY.md).

## Contributing detail

PRs welcome — especially new triggers/actions, OEM battery tips, and accessibility.

## License

MIT · Project Endroid

---

<p align="center">If Latch helps you automate privately, a <b>star</b> helps others find it ⭐</p>


## First contribution in 15 minutes

1. Fork and clone
2. `./gradlew assembleDebug` or open in Android Studio
3. Create a TIME_DAILY toast rule or import `recipes/*.json`
4. Pick a [good first issue](https://github.com/wized2/Latch/labels/good%20first%20issue)
5. PR against **`beta`** when possible

See [CONTRIBUTING.md](CONTRIBUTING.md) and [docs/RECIPES.md](docs/RECIPES.md).

## Contribute / contributor hunt

First-time contributors welcome:

| Start here | Link |
| --- | --- |
| Good first issues | https://github.com/wized2/Latch/labels/good%20first%20issue |
| Contributor hunt | https://github.com/wized2/Latch/labels/contributor-hunt |
| Help wanted | https://github.com/wized2/Latch/labels/help%20wanted |
| Recipes guide | [docs/RECIPES.md](docs/RECIPES.md) |
| Guide | [CONTRIBUTING.md](CONTRIBUTING.md) |

Easy first PRs: recipe JSON, accessibility labels, empty-state copy, docs.
