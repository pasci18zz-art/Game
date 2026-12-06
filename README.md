# THE DEEP CONTAINER

Ein Container-Opening- und Sammelspiel für Android-Tablets im Querformat (Zielgerät: Galaxy Tab S10+).
Komplett offline, ohne Werbung, ohne Echtgeld, mit lokalen Spielständen.

## Installieren

1. Auf GitHub im Bereich **Releases** die Version **„neueste-version“** öffnen.
2. `DeepContainer-<Build>.apk` auf dem Tablet herunterladen.
3. Antippen und installieren. Beim ersten Mal muss eventuell „Aus unbekannten Quellen installieren“ für den Browser bzw. die Dateien-App erlaubt werden.

Jeder Push baut automatisch eine neue APK (GitHub Actions: Tests → Build → Release).
Updates lassen sich über die alte Version installieren, der Spielstand bleibt erhalten.

## Inhalt

- 8 Container mit eigenen Levels (bis 25), Upgrades und Freischaltbedingungen
- 505 Gegenstände mit humorvollen Beschreibungen, 8 Seltenheiten, 11 Geheimnisse
- 33 Modifikatoren und 15 Kombinationen
- 8 Maschinen (Terminal, Auto-Opener, Scanner, Analysator, Duplikator, Labor, Extraktor, Indexer), die nur laufen, während das Spiel geöffnet ist
- Skill Tree mit 54 Knoten (Zoom/Pan), 37 Forschungen, 61 Erfolge
- Album mit Silhouetten, Meilensteinen, Modifikatorarchiv und Geheimnissen
- Statistiken mit Diagrammen, Spielerprofil und Titeln
- Prozedurale Soundeffekte und generative Musik, Vibration, Animations-Optionen
- Robuste Speicherstände mit Prüfsumme, Sicherungen sowie Export und Import

## Screenshots

Gerendert in Tablet-Auflösung (2800×1752) mit `tools/screenshots`.

| Werkstatt | Öffnung |
|---|---|
| ![Werkstatt](docs/screenshots/1_workshop.png) | ![Fund](docs/screenshots/15_oeffnen_hoch_5000.png) |
| ![Sammlung](docs/screenshots/3_collection.png) | ![Skill Tree](docs/screenshots/4_skills.png) |
| ![Forschung](docs/screenshots/6_research.png) | ![Gegenstände](docs/screenshots/14_gallery.png) |

Details zur Technik stehen in [docs/ARCHITEKTUR.md](docs/ARCHITEKTUR.md).
