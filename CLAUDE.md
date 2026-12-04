# CLAUDE.md – Gala

Kontext für Claude-Sessions (lokal oder in der Cloud). Bitte aktuell halten,
wenn sich Build, Architektur oder Plan ändern.

## Was ist Gala?

Android-App (Java), Paket `de.cak85.gala`: ein **Launcher für Spiele mit
Gamepad-Unterstützung**. Zeigt installierte Spiele als Raster mit Bildern und
Beschreibung, lässt sich nach Verbinden eines ausgewählten Bluetooth-Geräts
(z. B. Controller) automatisch starten. UI-Sprachen: Englisch und Deutsch
(`values/`, `values-de/`).

Stand: Version 1.1.8 (`versionCode 10`), letzter Commit November 2019.
Default-Branch: `master`.

## Projektstruktur

```
app/src/main/java/de/cak85/gala/
  applications/        ApplicationManager (Kernlogik: Apps finden, Play-Store-Daten
                       holen, Liste laden/speichern), ApplicationItem (Modell)
    database/          DBHelper + CategoryContract: SQLite "Categories.db",
                       merkt sich pro Paket, ob es ein Spiel ist
  launcher/            GameListActivity (Hauptscreen, Raster), DetailsActivity,
                       EditGamesActivity (Spiele verwalten, Drag & Drop),
                       StartScreenFragment, ItemTouchHelperCallback, GridDividerItemDecoration
  preferences/         PreferencesActivity/-Fragment (Spalten, Abstand, Schatten,
                       Höhe, Ausrichtung, überwachte Bluetooth-Geräte …)
  receivers/           BluetoothDetectionReceiver (ACL_CONNECTED → Gala starten),
                       BootCompletedReceiver (im Manifest auskommentiert)
  services/            BluetoothDetectionService (im Manifest auskommentiert)
  interfaces/, util/   Hilfsklassen
app/src/main/res/      Layouts, Strings (en/de), Preferences-XML
```

Wichtige Details:
- **Spieleliste** wird als JSON (Gson) in den Default-SharedPreferences gespeichert
  (`ApplicationManager.load/save`).
- **Spiele-Erkennung und Metadaten** (Titel, Beschreibung, Bild, Genre) kommen per
  **HTML-Scraping von play.google.com** (`RetrieveInfosTask` in `ApplicationManager`,
  URL in `strings.xml` → `scrapepage`). Das Parsing hängt an altem Play-Store-Markup
  (`data-screenshot-item`, `itemprop="genre"` …) und ist **sehr wahrscheinlich kaputt**.
- Hintergrundarbeit läuft über `AsyncTask` (seit API 30 deprecated).

## Build

Toolchain (veraltet, Stand 2019):
- Gradle Wrapper 5.6.2, Android Gradle Plugin 3.5.2
- `compileSdk`/`targetSdk` 29, `minSdk` 16, Java 8
- Repositories enthalten `jcenter()` (abgeschaltet) → Build schlägt heute
  voraussichtlich beim Auflösen der Abhängigkeiten fehl.

Befehle (sobald der Build modernisiert ist):
```
./gradlew assembleDebug     # Debug-APK → app/build/outputs/apk/debug/
./gradlew test              # Unit-Tests (aktuell keine vorhanden)
./gradlew lint
```
`./gradlew clearData` löscht die App-Daten auf einem per adb verbundenen Gerät.

**Cloud-Sessions:** Dort sind dl.google.com, maven.google.com und
services.gradle.org nicht erreichbar – kein Android SDK, kein Gradle-Build.
Bauen/Testen dann über GitHub Actions bzw. lokal. Lokale Claude-Code-Sessions mit
installiertem Android SDK können direkt bauen und im Emulator testen.

## Modernisierungsplan (offen)

Vorgeschlagene Reihenfolge, jeweils als eigener PR:
1. **Build lauffähig machen:** Gradle/AGP aktualisieren, `jcenter()` durch
   `mavenCentral()`/`google()` ersetzen, `namespace` in `build.gradle`,
   compile/targetSdk auf aktuellen Stand, `android:exported` im Manifest ergänzen,
   Abhängigkeiten aktualisieren.
2. **CI:** GitHub Actions-Workflow, der bei jedem PR `assembleDebug`, `lint` und
   `test` ausführt und das APK als Artefakt anhängt.
3. **Berechtigungen:** Bluetooth ab Android 12 (`BLUETOOTH_CONNECT`),
   Paket-Sichtbarkeit ab Android 11 (`<queries>` bzw. `QUERY_ALL_PACKAGES`) –
   ohne das findet die App installierte Spiele nicht mehr.
4. **Spiele-Erkennung ersetzen:** statt Play-Store-Scraping
   `ApplicationInfo.category == CATEGORY_GAME` / `FLAG_IS_GAME` nutzen, Icons/Banner
   lokal aus dem PackageManager.
5. **`AsyncTask` ablösen** (z. B. `ExecutorService` oder Kotlin Coroutines).
6. Optional: Umstieg auf Kotlin, Room statt manuellem SQLite, Material 3.

## Konventionen

- Arbeit auf Feature-Branches, Änderungen per Pull Request gegen `master`.
- Bestehender Code nutzt Tabs (teils gemischt mit Leerzeichen) – beim Bearbeiten
  den Stil der jeweiligen Datei beibehalten, keine reinen Formatierungs-Diffs.
- Neue Strings immer in `values/strings.xml` **und** `values-de/strings.xml`.
- Keine Signing-Keys oder Keystores ins Repo.
