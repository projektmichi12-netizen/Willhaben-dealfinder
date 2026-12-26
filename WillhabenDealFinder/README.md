# Willhaben Deal Finder (Android)

Ein schlankes Android-Projekt (Kotlin + Jetpack Compose) für die Anzeige der vom eigenen Cloudflare Worker gelieferten Willhaben-Angebote.

## Wichtig: aktueller API-Stand

Die Worker-Startadresse `https://willhabenbot.projektmichi12.workers.dev` wurde beim Erstellen dieses Projekts aufgerufen. Sie antwortet aktuell mit dem Text `willhabenbot ready`. Das ist ein Health-Check, aber noch **keine Deal-JSON-API**. Die App probiert deshalb diese üblichen Routen:

- `/deals`
- `/api/deals`
- `/v1/deals`

Mindestens eine davon muss im Worker eine JSON-Antwort liefern. Wenn dein Worker eine andere Route verwendet, ändere `candidatePaths` in `DealsRepository.kt`.

## JSON-Format

Die App akzeptiert entweder direkt ein Array oder ein Objekt mit einem Array unter `deals`, `items`, `results` oder `data`.

Beispiel (empfohlen):

```json
{
  "deals": [
    {
      "id": "willhaben-123456789",
      "title": "Nintendo Switch OLED mit Zubehör",
      "price": "175 €",
      "date": "2026-12-26T14:30:00+01:00",
      "source": "Willhaben-Suchagent",
      "url": "https://www.willhaben.at/iad/kaufen-und-verkaufen/d/...",
      "description": "Konsole, Joy-Cons und Dock; Zustand gebraucht."
    }
  ]
}
```

Felder:

| Feld | Pflicht? | Zweck |
|---|---|---|
| `title` | Ja | Titel der Anzeige (`name`/`headline` gehen auch) |
| `price` | Nein | Preis (`displayPrice`/`amount` gehen auch) |
| `date` | Nein | Datum (`createdAt`/`publishedAt`/`timestamp` gehen auch) |
| `source` | Nein | Quelle, Standard „Willhaben“ |
| `url` | Nein | Link zur Anzeige (`link`/`href` gehen auch) |
| `id` | Nein | Eindeutige ID; sonst wird ein Ersatzschlüssel erzeugt |
| `description` | Nein | Beschreibung (`text`/`subtitle` gehen auch) |

Die App erwartet, dass der Worker nur bereits gefilterte Deals zurückgibt. Filterregeln, KI-Bewertungen, PayLivery-Prüfung und Margenberechnung gehören in den Worker und werden durch diese Anzeige-App nicht neu erfunden.

## API-Key (optional)

Standardmäßig wird kein Schlüssel gesendet. Falls der Worker einen API-Key verlangt, kann er beim Build als Gradle-Property gesetzt werden:

```bash
gradle assembleDebug -PWILLHABEN_API_KEY=DEIN_SCHLUESSEL
```

Die App sendet den Wert als `Authorization: Bearer ...` und `X-API-Key: ...`. Passe das in `DealsRepository.kt` an, falls dein Worker einen anderen Header erwartet. **Einen echten Schlüssel niemals in GitHub-Code committen.** Für GitHub Actions ein Repository Secret namens `WILLHABEN_API_KEY` anlegen.

Hinweis: Ein Schlüssel, der in eine APK eingebaut wird, kann von technisch versierten Personen ausgelesen werden. Für eine private App ist ein öffentlicher, stark begrenzter Lese-Endpunkt oder ein kurzlebiges Token sicherer als ein dauerhaftes Geheimnis in der APK.

## Gmail-Hinweis

Die App zeigt `michiprojekt12@gmail.com` als zugehörige Suchagenten-Adresse an. Sie speichert kein Gmail-Passwort, kein OAuth-Refresh-Token und meldet sich nicht bei Gmail an. Der angezeigte Status bezieht sich auf den letzten erfolgreichen Abruf des Workers, nicht auf eine direkte Gmail-Kontoprüfung.

## APK mit Android Studio bauen

1. Installiere Android Studio und ein JDK 17 (Android Studio bringt üblicherweise ein passendes JBR mit).
2. Entpacke das Projekt und öffne den Ordner `WillhabenDealFinder` über **File → Open**.
3. Warte, bis Gradle Sync abgeschlossen ist. Falls Android Studio ein Android SDK Platform 35 verlangt, installiere es über SDK Manager.
4. Optional: Lege im Projekt-Stamm eine `local.properties` an und ergänze `WILLHABEN_API_KEY=...` (nicht committen).
5. Wähle **Build → Build Bundle(s) / APK(s) → Build APK(s)**.
6. Die Debug-APK liegt danach unter `app/build/outputs/apk/debug/app-debug.apk`.
7. Übertrage die APK aufs Android-Handy, öffne sie und erlaube bei Nachfrage die Installation aus dieser Quelle.

Die Debug-APK ist zum privaten Testen geeignet. Für eine längerfristige Weitergabe empfiehlt sich eine signierte Release-APK. Verwende dafür in Android Studio **Build → Generate Signed Bundle / APK → APK** und bewahre den Keystore samt Passwort sicher auf. Jede spätere Aktualisierung muss mit demselben Signaturschlüssel signiert werden, damit Android die App als Update akzeptiert.

## APK kostenlos mit GitHub Actions bauen

1. Erstelle ein privates GitHub-Repository und lade den Inhalt dieses Projektordners hoch.
2. Falls nötig, öffne **Settings → Secrets and variables → Actions** und lege `WILLHABEN_API_KEY` an. Wenn kein API-Key benötigt wird, lass das Secret weg.
3. Öffne den Tab **Actions**.
4. Starte **Build Android APK** über **Run workflow** (oder pushe auf `main`).
5. Nach erfolgreichem Lauf findest du unter **Artifacts** das ZIP-Artefakt `WillhabenDealFinder-debug-apk`. Darin liegt `app-debug.apk`.

GitHub Actions baut hier eine Debug-APK. Für eine signierte Release-APK müsste zusätzlich ein Keystore sicher als GitHub Secret hinterlegt und der Workflow um den Signierschritt erweitert werden.

## App-Bedienung

- Beim Start werden die API-Routen abgefragt.
- Nach unten ziehen oder oben auf ↻ tippen lädt neu.
- Ein Deal antippen zeigt die Beschreibung und den Button zum Öffnen des Inserats.
- ⇩ speichert die aktuell geladenen Deals als JSON-Datei über den Android-Dateidialog.
- Die APK selbst kannst du nach dem Build als normale Datei weitergeben (z. B. über Nearby Share/Quick Share, Bluetooth oder Messenger).

## Bekannte Grenzen

- Die App ist ein Anzeige-Client. Sie liest keine Gmail-Nachrichten direkt.
- Sie kann nur anzeigen, was der Worker als JSON liefert.
- Sie prüft nicht selbst, ob PayLivery tatsächlich für ein Inserat verfügbar ist.
- Die App hat keine automatische Hintergrundaktualisierung; Aktualisierung erfolgt beim Öffnen, per Pull-to-Refresh oder über den Button.
- Vor Veröffentlichung/Weitergabe muss der API-Endpunkt getestet und die App auf einem echten Android-Gerät geprüft werden.
