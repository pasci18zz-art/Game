# THE DEEP CONTAINER – Analyse, Architektur und Plan

## 1. Systemübersicht

| System | Kern | Wo |
|---|---|---|
| Container (8) | Kosten, Gewichte je Seltenheit, Level 0–25, Upgrades (Glück, Effizienz, Modifikator-Scanner, Detektor, Kern, Innenraum, Tiefe, Resonator), Fokus und Spezialisierung | `core/Containers.kt`, `GameEngine` |
| Gegenstände (505 + 11 geheim) | Datengetrieben über ein DSL (`PoolBuilder`). Grundwerte werden je Container auf einen Erwartungswert ≈ 1,12 × Kosten normiert. | `core/Items.kt`, `core/Pools*.kt`, `core/Secrets.kt` |
| Seltenheiten (8) | Common bis Transcendent: Gewicht × (1 + Glück × Skalierung), anschließend renormiert. Seltenheiten ohne verfügbare Gegenstände fallen heraus. | `core/Basics.kt`, `GameEngine.odds` |
| Modifikatoren (33) und Kombos (15) | Chance je Fund, 2. und 3. Modifikator über Skills, Softcap über ×100 (Wurzel) | `core/Modifiers.kt` |
| Wertberechnung | **Zentral** in `GameEngine.value/valueOf`, mit nachvollziehbarer Aufschlüsselung (`ValueBreakdown.lines`) | `core/Engine.kt` |
| Wahrscheinlichkeit | **Zentral** in `GameEngine.odds`: Seltenheits- und Gegenstandschancen inkl. Bonus für Unentdecktes, Fokus und Suchstrahl. Resonanz-Pity für Epic und besser. | `core/Engine.kt` |
| Wirtschaft | Verkauf, Schnellverkauf-Regeln, kompakte Zahlen, **kein** Offline-Einkommen | Engine und Settings |
| Maschinen (8) | Jobs mit Restzeit, nur über `tick()` im Vordergrund | `core/Machines.kt`, Engine |
| Skill Tree (54) und Forschung (37) | Effekte werden über `Effects.compute` (Stat-Enum und Flags) aggregiert und gecacht | `core/Skills.kt`, `core/Research.kt`, `core/Effects.kt` |
| Spielerlevel und Erfolge (61) | XP-Kurve 90·L^2,1 + 80, Skillpunkte, Erfolge als Prüffunktionen | `core/Achievements.kt` |
| Album | Silhouetten, Filter, Meilensteine 5–100 %, Geheimnisse, Abschlusssequenz bei 100 % | `ui/CollectionScreen.kt`, `ui/App.kt` |
| Speichern | JSON in einem Umschlag mit CRC32, atomar, rotierende Sicherungen, Export und Import über das Android-Dateisystem | `core/SaveCodec.kt`, `platform/SaveStore.kt` |
| Audio | Alle Klänge prozedural erzeugt (`platform/Synth.kt`): SoundPool für Effekte, MediaPlayer-Schleife für die Musik | `platform/` |

## 2. Architektur

```
de.deepcontainer.core      reines Kotlin, keine Android-Abhängigkeit → per JUnit testbar
   ├─ Definitionen (Container, Items, Modifiers, Skills, Research, Machines, Achievements)
   ├─ State (serialisierbar, ein einziger GameState)
   └─ GameEngine (alle Regeln, Ereignis-Queue GameEvent)
de.deepcontainer.ui        Jetpack Compose, ohne Android-APIs (nur über das Interface Platform)
   └─ GameController: Revisionszähler, Toasts, Overlays, Autosave, Tick
de.deepcontainer.platform  Android: SaveStore, AndroidPlatform (Audio, Vibration, Export/Import), Synth
MainActivity / DeepApp     Lebenszyklus, Spielschleife nur im Zustand RESUMED
```

Entscheidungen:

- **Kotlin und Jetpack Compose** statt einer Engine: Das Spiel besteht vor allem aus UI und Animationen, braucht keine Physik, ergibt eine kleine APK, startet schnell und ist offline.
- **Ein Zustandsobjekt**, mutiert nur durch die Engine. Die UI liest es und abonniert per `revision`/`tickRev`. Das ist einfach und beim Laden robust (`normalize()` repariert alte oder fehlerhafte Stände).
- **Kein Offline-Fortschritt:** Die Spielschleife läuft per `repeatOnLifecycle(RESUMED)`. Nach der Rückkehr wird `dt` auf 0,5 s begrenzt, dadurch gibt es kein Nachholen.
- **7 Tabs** (Werkstatt, Container, Sammlung, Skill Tree, Maschinen, Forschung, Statistiken). Statistik und Erfolge sind zu einem Tab zusammengefasst, Einstellungen öffnen sich als Dialog über das Zahnrad. Auf dem 12,4″-Tablet ist Platz für 7 gut lesbare Ziele.
- **Prozedurale Assets:** Gegenstände erscheinen als Emoji mit gezeichneten Effekten je Seltenheit und Modifikator, Container werden per Canvas gezeichnet, Sound wird synthetisiert. Es gibt keine Lizenzfragen und die APK bleibt klein.

## 3. Dateien und Module

Siehe die Paketstruktur oben. Die wichtigsten UI-Dateien sind `WorkshopScreen` (Bühne, Öffnungsanimation, Ergebnis, Quoten, Upgrades, Ablage), `ContainersScreen`, `CollectionScreen`, `SkillTreeScreen`, `MachinesScreen`, `ResearchScreen`, `StatsScreen` und `SettingsDialog`, dazu `ItemArt` und `ContainerArt` für die Grafik.

## 4. Balancing

- Normierung je Container: Der Erwartungswert ohne Upgrades liegt bei etwa 112 % der Kosten. Fortschritt entsteht durch Glück, Modifikatoren und Upgrades, nicht durch reinen Gewinn.
- Simulierter Bot-Pfad: Lost ≈ 0,3 h, Tech ≈ 0,8 h, Relic ≈ 1,5 h, Organic ≈ 2,2 h, Quantum ≈ 2,9 h, Void ≈ 5,5 h, Archive ≈ 10–13 h. Die vollständige Sammlung dauert deutlich länger (Ziel: viele Spielabende).
- Kostenreduktion ist bei 30 % gedeckelt, der Modifikator-Multiplikator hat einen Softcap.

## 5. Risiken

| Risiko | Gegenmaßnahme |
|---|---|
| Spielstandverlust | Atomares Schreiben, CRC, 8 rotierende Sicherungen, Sicherung vor Import und Reset, Fallback beim Laden |
| Balancing kippt | Zentrale Formeln, Normierung, Unit-Tests für Wahrscheinlichkeiten und Werte |
| Performance bei 500+ Gegenständen | Lazy-Listen, gecachte Effekte, Canvas statt Bitmaps |
| Kein lokales Android-SDK | CI baut die APK. Lokal werden Kern (JVM-Tests) und UI (Compose-Desktop-Typprüfung) geprüft. |
| Signatur wechselt zwischen Builds | Debug-Keystore wird in GitHub Actions gecacht. Optional eigener Schlüssel über die Secrets `SIGNING_KEYSTORE_BASE64` und `SIGNING_PASSWORD`. |

## 6. Speicherplan

- Datei `files/deepcontainer_save.json` mit `SaveEnvelope{format, savedAt, checksum, payload}`
- Gespeichert wird nach jeder wichtigen Aktion, alle 10 s und beim Pausieren (dann blockierend)
- `files/backups/`: alle 3 Minuten eine Sicherung, die neuesten 8 bleiben erhalten
- Laden in der Reihenfolge Hauptdatei → Temp-Datei → neueste gültige Sicherung → neuer Spielstand
- Export und Import als JSON-Datei. Beim Import wird die Prüfsumme kontrolliert, ein ungültiger Stand wird abgelehnt.
- Neue Felder haben Standardwerte (`ignoreUnknownKeys` und `coerceInputValues`). Ältere Stände bleiben dadurch ladbar.

## 7. Entwicklungsplan

1. **Phase 1 (erledigt):** Kern mit allen Systemen und Tests, komplette UI, Android-Schicht, CI-APK
2. **Phase 2:** Test auf dem Gerät, Feinschliff an Layout und Animationen, Balancing nach echter Spielzeit
3. **Phase 3:** zusätzliche Effekte, mehr Easter Eggs, Musikvarianten je Container
