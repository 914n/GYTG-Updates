# GYTG Updates

Öffentliche Ablage der fertigen APKs der GYTG-Apps (Vault, Mind, Move, Home) und das gemeinsame Modul `core/update`,
mit dem jede App beim Start einen Hinweis „Update auf X verfügbar“ zeigt.
Der Code der Apps selbst liegt in privaten Repos; hier liegen nur die installierbaren APKs.

## Releases

Tags haben die Form `<app>-v<version>`, z. B. `vault-v0.1.3`. Sie entstehen automatisch, wenn in einem App-Repo
ein Release gebaut wird (siehe `release-step.yml`). Hier nie von Hand Releases anlegen.

## core/update in eine App übernehmen

1. Ordner `core/update` ins App-Repo kopieren.
2. In `settings.gradle.kts`: `include(":core:update")`
3. In `apps/<app>/build.gradle.kts`: `implementation(project(":core:update"))`
4. In der App oben auf dem Start-Bildschirm einsetzen:
   ```kotlin
   UpdateBanner(app = "vault")   // "mind", "move" oder "home"
   ```
   Der Banner zeigt nichts, solange es kein Update gibt. Er prüft höchstens einmal am Tag,
   nie in Debug-Builds, und „Später“ blendet ihn für diese Version drei Tage aus.
   „Laden“ öffnet die APK im Browser; danach fragt Android, ob installiert werden soll.
4b. In den Einstellungen der App die Zeile mit dem Knopf „Nach Update suchen“ einsetzen:
   ```kotlin
   UpdateSettingsItem(app = "vault")
   ```
   Ein Druck sucht sofort (ohne Tages-Pause); gibt es ein Update, startet direkt der Download der APK.
   Sonst steht dort „Version X ist aktuell“ bzw. „Keine Verbindung“.
5. Den Schritt aus `release-step.yml` ans Ende von `.github/workflows/release.yml` hängen.
6. Repo-Secret `GYTG_UPDATES_TOKEN` setzen: ein Fine-grained Token, der nur auf `914n/GYTG-Updates`
   „Contents: Read and write“ darf. Fehlt es, wird der Schritt übersprungen.

Benötigte Einträge in `gradle/libs.versions.toml` (in den App-Repos schon vorhanden):
`androidx-core-ktx`, `kotlinx-coroutines-android`, `androidx-compose-bom`, `androidx-compose-ui`,
`androidx-compose-material3`, `junit`, Plugin `kotlin-compose`.

## Lokal prüfen

`.\gradlew.bat :core:update:testDebugUnitTest`
