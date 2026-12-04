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
                       – startet direkt mit Overlay-Erlaubnis, sonst Benachrichtigung;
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

Toolchain:
- Gradle Wrapper 8.9, Android Gradle Plugin 8.7.3, JDK 17
- `compileSdk` 35, `targetSdk` 35, `minSdk` 16, Java 8
- Edge-to-Edge ist per `android:windowOptOutEdgeToEdgeEnforcement` im `AppTheme`
  abgeschaltet (Layouts noch nicht angepasst). **Achtung:** Ab targetSdk 36 wird das
  ignoriert – vorher die Layouts auf Insets umstellen.
- `android.nonFinalResIds=false` / `android.nonTransitiveRClass=false` in
  `gradle.properties`, weil der Code `switch (R.id…)` nutzt
- Lint bricht vorerst nicht ab (`abortOnError false`)

**CI:** `.github/workflows/android.yml` läuft bei jedem PR und Push auf `master`
(`assembleDebug`, `test`, `lint`) und lädt Debug-APK und Lint-Bericht als
Artefakte hoch.

Befehle:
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
1. ~~Build lauffähig machen~~ (erledigt, PR #4). Offen: Abhängigkeiten aktualisieren.
2. ~~CI mit GitHub Actions~~ (erledigt, PR #4).
3. ~~Berechtigungen + targetSdk 35~~ (erledigt, PR #5): `BLUETOOTH_CONNECT` und
   `POST_NOTIFICATIONS` werden in den Einstellungen angefragt, `<queries>` für startbare
   Apps. Autostart aus dem Hintergrund (ab Android 10) nur mit „Über anderen Apps
   einblenden“, sonst Benachrichtigung zum Antippen. Beim App-Start Hinweis, falls die
   Erkennung an ist, aber die Berechtigung fehlt. Offen: auf echtem Gerät testen
   (Android 12/13/14+, beide Wege), Edge-to-Edge-Layouts, ggf. CompanionDeviceManager
   statt Overlay-Erlaubnis, `androidx.core` explizit als Abhängigkeit.
4. **Spiele-Erkennung ersetzen:** statt Play-Store-Scraping
   `ApplicationInfo.category == CATEGORY_GAME` / `FLAG_IS_GAME` nutzen, Icons/Banner
   lokal aus dem PackageManager.
5. **`AsyncTask` ablösen** (z. B. `ExecutorService` oder Kotlin Coroutines).
6. Optional: Umstieg auf Kotlin, Room statt manuellem SQLite, Material 3.

## Konventionen

- Arbeit auf Feature-Branches, Änderungen per Pull Request gegen `master`.
- Bestehender Code nutzt Tabs (teils gemischt mit Leerzeichen) – beim Bearbeiten
  den Stil der jeweiligen Datei beibehalten, keine reinen Formatierungs-Diffs.
- Neue Strings immer in `values/strings.xml` **und** `values-de/strings.xml`;
  deutsche Texte siezen (wie der Bestand).
- Keine Signing-Keys oder Keystores ins Repo.
