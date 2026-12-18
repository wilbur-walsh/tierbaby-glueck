# Tierbaby-Glück – Android-App (Kotlin, Jetpack Compose, SQLite)

28 handgezeichnete Tierbabys zum Wegwischen, Konfetti beim Antippen und ein Herzchenregen per Herz-Knopf.

## Funktionen
- **Nach rechts wischen = süß:** Das Tierbaby meldet sich ab dann **einmal am Tag** mit einer Push-Nachricht, **zu einer zufälligen Uhrzeit zwischen 7 und 22 Uhr**, jeden Tag anders. Die erste Nachricht kann noch am selben Tag kommen (frühestens 30 Minuten nach dem Bewerten), danach höchstens eine pro Tag. Nachts wird nie gesendet: Verschiebt Android einen Auftrag (etwa bei niedrigem Akku) über 22 Uhr hinaus, wird neu ausgelost. Wischen nach links zeigt einfach das nächste Tier.
- **Süß-Knopf und „Rückgängig“:** Unter der Karte stehen drei Knöpfe: links „‹“ (nächstes Tierbaby, nicht süß), in der Mitte das Herz, rechts der **Süß-Knopf** mit einem strahlenden Gesicht (wirkt wie Wischen nach rechts). Nach jedem neuen Süßen erscheint unten einige Sekunden die Leiste **„Süß gemerkt 💌 · Rückgängig“**. Ein Tipp auf „Rückgängig“ nimmt das Süßen zurück: Das Tierbaby meldet sich nicht, seine Karte kommt wieder nach oben, Herz und Name bleiben. Ist danach kein Tierbaby mehr süß, endet die tägliche Hintergrundarbeit. War ein Tierbaby schon süß, gibt es nichts zurückzunehmen und keine Leiste.
- Jedes Tier hat **4 eigene Nachrichten**. Ausgewählt wird zufällig, aber nie zweimal hintereinander dieselbe. Sind mehrere Tiere als süß bewertet, kommen sie fair abwechselnd dran.
- Die Push-Nachricht zeigt das **Bild des Tierbabys** als Symbol und, aufgeklappt, groß. Gezeichnet wird mit derselben Grafik wie in der App.
- **Herz-Knopf:** Herzchenregen, und das Tierbaby bekommt ein Herz. Ab dann **funkeln seine Augen** (Schimmer, Lichtpunkt, pulsierendes Sternchen, Glitzer ringsum), in der App und im Bild der Push-Nachricht.
- **Namen geben:** Mit seiner **3. Push-Nachricht** fragt ein Tierbaby, ob du ihm einen Namen gibst („Ich hab übrigens noch gar keinen richtigen Namen … Magst du mir einen geben? 🥺“). Der Knopf **„Namen geben“** (oder ein Tipp auf die Nachricht) öffnet die App mit einem Dialog. Der Name wird gespeichert und steht danach auf der Karte („Mausi“, darunter „dein Kätzchen“) und im Titel jeder Push-Nachricht („Mausi denkt an dich“).
  - **Nein danke** führt zur Frage: **Später fragen** (dann erneut 5 Nachrichten später, also mit der 8., 13., 18. … Nachricht) oder **Nicht mehr fragen**. Wer die Frage einfach ignoriert, wird ebenfalls 5 Nachrichten später wieder gefragt.
  - Die Eingabe wird **vor dem Speichern geprüft**: 1 bis 20 Zeichen; Buchstaben (auch Umlaute und Akzente), Ziffern, Leerzeichen, `- ' .` und Emojis. „Speichern“ ist erst mit gültigem Namen aktiv, Fehler stehen direkt unter dem Feld. Die Datenbank prüft die Länge zusätzlich per `CHECK`.
  - Gezählt wird pro Tier. „Nicht mehr melden“ behält den Namen, „Alles zurücksetzen“ löscht ihn.
  - **Nicht ewig warten:** Bei vielen süßen Tierbabys kommt jedes nur selten an die Reihe, bis zur 3. Nachricht könnten Wochen vergehen. Deshalb ist die **erste Namensfrage eine Woche nach der ersten Nachricht** des Tierbabys fällig. Dann darf es vor der Reihe fragen, aber höchstens jede zweite Push-Nachricht ist so vorgezogen: Die anderen Tierbabys kommen weiter dran. Bei wenigen Tierbabys ändert sich nichts. Wiederholungen nach einem „Nein danke“ zählen wie bisher. Die Frist steht in `data/model/Nickname.kt`, gespeichert in `rating.name_prompt_due_at` (Datenbank-Version 5; Tierbabys, die sich schon gemeldet haben, bekommen die Frist ab ihrer letzten Nachricht).
- **Liebe Gesten** (nur für Tierbabys **mit Namen**): Unten auf der Karte stehen fünf Symbole, ohne Beschriftung: Streicheln ✋, Kraulen, ganz lieb zusprechen 💬❤, etwas Leckeres geben 🍪 und Kuscheln. Ein Tipp darauf, und das Tierbaby freut sich: Es **hüpft zweimal**, **lacht** mit zugekniffenen Augen, offenem Mund und roten Bäckchen, und **Freudensymbole** steigen auf (Herzen, Sterne, Notenzeichen, Glitzer, je nach Geste). Tierbabys ohne Namen zeigen die Symbole gar nicht an. Die Regel steht im ViewModel (`gestures` im Kartenzustand).
- **Sehnsucht nach Gesten:** Hat ein Tierbaby mit Namen **3 Tage keine Geste** bekommen (gerechnet ab der letzten Geste bzw. ab der Namensvergabe), bittet es in seiner nächsten Push-Nachricht lieb darum, zum Beispiel: „Psst … kraulst du mich mal wieder ein bisschen? Ich wackel schon ganz aufgeregt hin und her! 💕“ (Titel: „Mausi vermisst dich“). Ein Tipp auf die Nachricht oder auf **„Geste schenken“** öffnet die App mit genau diesem Tierbaby oben auf dem Stapel. Danach fragt es frühestens 3 Tage später wieder. Es bleibt bei **höchstens einer Push-Nachricht pro Tag**: Die Bitte ersetzt an diesem Tag die normale Nachricht. Tiere, die mit „Nicht mehr melden“ abgemeldet sind, bitten nicht. Die Dauer steht in `data/model/Longing.kt`.
- **Push-Nachricht antippen:** Die App öffnet sich mit **genau diesem Tierbaby** oben auf dem Stapel. Darunter steht seine Nachricht als kleines Briefchen („💌 Deine Nachricht“), damit du sie in Ruhe nachlesen kannst. Das Briefchen bleibt, bis du die Karte wegwischst. Bei der Namensfrage öffnet sich zusätzlich der Namensdialog. Den Nachrichtentext nimmt nur der nicht exportierte Eingang `NotificationLaunch` an, geprüft und auf 400 Zeichen begrenzt. Das klappt auch vom Sperrbildschirm aus: Baut Android die App beim Entsperren neu auf, bevor das Tierbaby angezeigt wurde, bleibt der Wunsch im gespeicherten Zustand erhalten. Öffnet man die App später über „Zuletzt verwendet“, wiederholt Android den alten Aufruf; die App erkennt das und zeigt den alten Gruß nicht erneut (die aktuelle Push-Nachricht bleibt stehen).
- **Gruß teilen:** Neben „💌 Deine Nachricht“ steht ein Teilen-Symbol (ohne Text). Ein Tipp öffnet das Teilen-Menü von Android; verschickt werden das Bild des Tierbabys und der Grußtext, sonst nichts. Das Bild liegt nur kurz im Cache (höchstens 3 Bilder, keines länger als 1 Stunde; aufgeräumt wird bei jedem Teilen und beim Öffnen der App) und wird über einen nicht exportierten FileProvider nur lesend an die gewählte App freigegeben; es braucht keine zusätzliche Berechtigung.
- **Lange Sprüche und Briefchen ausklappen:** Passt ein Text nicht ganz auf die Karte, steht darunter **„Weiterlesen ▾“**. Ein Tipp auf den Text klappt ihn ganz auf, **„Einklappen ▴“** wieder zu (ein Tipp beim Lesen klappt nichts versehentlich zu). Sehr lange Texte lassen sich aufgeklappt nach oben und unten scrollen, Wischen zur Seite bleibt Wischen. Passt der Text ganz hinein, bleibt ein Tipp auf die Karte wie gewohnt Konfetti. Screenreader lesen immer den ganzen Text vor.
- Süße Tierbabys tragen auf der Karte den Hinweis **„Denkt an dich und schreibt dir bald 💌“**. Bewusst ohne festen Takt: Es gibt höchstens eine Push-Nachricht pro Tag, und die süßen Tierbabys wechseln sich ab.
- **„Nicht mehr melden“** in jeder Push-Nachricht: Ein Tipp meldet genau dieses Tierbaby ab, ohne die App zu öffnen. Das Herz und die Funkelaugen bleiben. Ist danach kein süßes Tier mehr übrig, wird die tägliche Hintergrundarbeit beendet.
- **Alles zurücksetzen** über das Menü oben rechts (⋮), mit Sicherheitsabfrage. Gelöscht werden alle Süß-Bewertungen, Herzen und der Zähler. Geplante und angezeigte Push-Nachrichten werden entfernt, der Stapel neu gemischt. Danach ist die App wie bei der ersten Installation.
- Die Erlaubnis für Benachrichtigungen wird erst abgefragt, wenn das erste Tier als süß bewertet wird. Wer ablehnt, kann die App trotzdem uneingeschränkt nutzen.
Aufgebaut nach Googles [Architektur-Empfehlungen](https://developer.android.com/topic/architecture/recommendations).

## APK bauen und teilen
1. Android Studio installieren und diesen Ordner mit **Open** öffnen. Gradle, Kotlin und das SDK lädt Studio selbst.
2. Für die Signierung eine Datei `keystore.properties` im Projektordner anlegen (wird nicht eingecheckt):
   ```properties
   storeFile=C:/Pfad/zu/tierbaby-release.jks
   storePassword=…
   keyAlias=tierbaby
   keyPassword=…
   ```
   Ohne diese Datei entsteht eine unsignierte APK, die sich nicht installieren lässt. Keystore und Passwörter sicher aufbewahren: Updates lassen sich nur mit demselben Schlüssel über eine bestehende Installation einspielen.
3. **Build → Select Build Variant → app: release** wählen. Nur dieser Build ist mit R8 optimiert und schnell.
4. **Build → Generate App Bundles or APKs → Build APK(s)** wählen. Die APK liegt danach in `app/build/outputs/apk/release/TierbabyGlueck-release.apk`.
5. APK verschicken. Beim Öffnen muss man die Installation aus dieser Quelle einmal erlauben. Voraussetzung ist Android 8.0 oder neuer.

Optional, für den schnellsten Start: Ein Handy (Android 9 oder neuer) oder einen Emulator anschließen und dann **Rechtsklick auf `app` → Generate Baseline Profile** wählen. Erst danach die APK bauen.

## Architektur

```
UI-Schicht                              Datenschicht
┌───────────────────────────────┐      ┌──────────────────────────────────────┐
│ DeckRoute (holt ViewModel)    │      │ TierbabyRepository (Interface)       │
│   └ DeckScreen (zustandslos)  │      │   └ OfflineTierbabyRepository        │
│       ├ SwipeCardState        │      │       ├ Katalog (Animals.kt)         │
│       ├ AnimalCanvas          │      │       └ SentenceLocalDataSource      │
│       └ ParticleLayer         │      │           └ SqliteSentence…  → SQLite│
│ DeckViewModel ── uiState ──▶  │ ◀─── │   Flows: getLinesStream(),           │
│              ◀── onCardSwiped │ ───▶ │          getSeenCountStream()        │
└───────────────────────────────┘      │   suspend: recordSeen()              │
                                       └──────────────────────────────────────┘
          AppContainer (manuelle DI, an die Application gebunden)
```

| Ordner | Inhalt |
|---|---|
| `data/model` | `Animal` (Bauplan), Katalog mit 28 Tieren, Sprüche, `Greetings.kt` (Push-Nachrichten), `Rating` |
| `data/local` | `TierDb` (Schema v2 mit Migration), Datenquellen für Sprüche sowie Bewertungen und Nachrichten, `Validation` |
| `data/repository` | `TierbabyRepository` (Karten, Bewertungen) und `GreetingRepository` (tägliche Auswahl) |
| `di` | `AppContainer`: baut das Repository einmal und lazy |
| `ui/deck` | `DeckViewModel`, `DeckUiState`, `DeckScreen`, `SwipeCardState` |
| `ui/components` | `AnimalCanvas` (Zeichnungen, Funkelaugen, Lachen), `GestureIcons` (Gesten- und Freudensymbole), `renderAnimalBitmap` (Bild für Push), `ParticleLayer` |
| `notification` | `GreetingScheduler` (WorkManager), `DailyGreetingWorker`, `GreetingNotifier`, `StopGreetingsReceiver` (Knopf in der Push-Nachricht), `TierbabyWorkerFactory` |
| `domain` | `StopGreetingsUseCase` (ein Tier abmelden), `ResetAppUseCase` (alles zurücksetzen) |
| `ui/deck/Gesture.kt`, `JoyState.kt` | Die fünf Gesten und der Animationszustand der Freude |
| `ui/deck/NameDialog.kt` | Namensdialog mit Prüfung während der Eingabe; Regeln in `data/model/Nickname.kt` |
| `benchmark` | Macrobenchmark (Startzeit, Wisch-Frames) und Baseline-Profile-Generator |

## Umgesetzte Empfehlungen

| Empfehlung | Umsetzung |
|---|---|
| Klare Daten- und UI-Schicht, Repository auch bei nur einer Quelle | Die UI greift nie direkt auf SQLite zu, nur über `TierbabyRepository`. |
| Coroutines und Flows zwischen den Schichten | Daten kommen als `Flow` ins ViewModel, Aktionen laufen als `suspend` über `viewModelScope`. |
| Unidirectional Data Flow | Das ViewModel gibt einen einzigen `uiState: StateFlow<DeckUiState>` aus (`stateIn` mit `WhileSubscribed(5000)`). Aktionen kommen über `onCardSwiped()`. Es gibt keine Events vom ViewModel an die UI. |
| Lebenszyklus-bewusstes Sammeln | `collectAsStateWithLifecycle()`. Mit `LifecycleStartEffect` werden die Teilchen beim Wechsel in den Hintergrund verworfen. Es gibt keine überschriebenen Activity-Callbacks. |
| ViewModel ohne Android-Abhängigkeiten | Normales `ViewModel`, kein `AndroidViewModel`, kein `Context`. Repository und `Random` kommen per Konstruktor herein. |
| ViewModel nur auf Bildschirmebene, State Holder in wiederverwendbarer UI | `DeckViewModel` gehört zum Bildschirm. Die Wischkarte nutzt die einfache Klasse `SwipeCardState`. |
| Single Activity, Jetpack Compose | Eine `MainActivity`, alles in Compose. |
| Dependency Injection mit Konstruktor-Injektion, gescoped | `AppContainer` mit manueller DI. Laut Empfehlung reicht das bei einfachen Apps. Das Repository ist ein App-weiter Singleton. |
| Tests: ViewModel und Datenschicht, Fakes statt Mocks, StateFlow über `value` | Unit-Tests (`app/src/test`): `DeckViewModelTest`, `OfflineTierbabyRepositoryTest`, `OfflineGreetingRepositoryTest`, `GreetingTimePickerTest` (Zeitfenster, Zufall, Zeitumstellung), `NicknameTest`, Use-Case-Tests, `ValidationTest`, alle mit Fakes. Geräte-Tests (`app/src/androidTest`): beide SQLite-Datenquellen (In-Memory-DB), `DailyGreetingWorkerTest` (work-testing) und ein Compose-UI-Test. |
| R8, Baseline- und Startup-Profile, Macrobenchmark | R8 läuft im Release. Profile kommen aus dem Modul `benchmark` (`BaselineProfileGenerator`), Messungen aus `StartupBenchmark`. |
| Benennung | Verben für Methoden (`recordSeen`, `onCardSwiped`), `get…Stream()` für Flows, sprechende Implementierungsnamen (`OfflineTierbabyRepository`), Fakes mit dem Präfix `Fake`. |

Bewusst nicht umgesetzt:
- **Domain-Schicht:** Es gibt sie nur für die zwei Abläufe, die mehrere Teile koordinieren (Daten, WorkManager, Benachrichtigung): Abmelden und Zurücksetzen. Alles andere läuft direkt über die Repositories.
- **Hilt:** Google empfiehlt Hilt, sobald WorkManager dazukommt. Die App bleibt trotzdem bei manueller DI (`AppContainer` plus eigene `WorkerFactory`). Das ist genauso testbar und braucht keinen Annotation-Prozessor. Ein Wechsel ist jederzeit möglich.
- **Navigation 3:** Die App hat nur einen Bildschirm.

## Android-Richtlinien
| Bereich | Umsetzung |
|---|---|
| [Kotlin-Stil](https://developer.android.com/kotlin/style-guide) | Höchstens 100 Zeichen pro Zeile, 4 Leerzeichen Einrückung, Trailing Commas, sortierte Imports ohne Wildcards, Konstanten in `UPPER_SNAKE_CASE`, `kotlin.math` statt `java.lang.Math`, kein `!!` im App-Code. `.editorconfig` mit `ktlint_code_style = android_studio`, sodass **Code → Reformat Code** den Stil anwendet. |
| [Benachrichtigungen](https://developer.android.com/develop/ui/views/notifications) | Eigener Kanal „Tägliche Grüße“ (Nutzer kann ihn abschalten), einfarbiges Statusleisten-Symbol, `BigPictureStyle`, feste ID, damit sich Nachrichten nicht stapeln, `PendingIntent.FLAG_IMMUTABLE`, Tippen öffnet die App. |
| [Laufzeit-Berechtigungen](https://developer.android.com/training/permissions/requesting) | `POST_NOTIFICATIONS` wird nur im Kontext angefragt (beim ersten „süß“), höchstens einmal pro Sitzung. Vor jedem Senden wird geprüft. Ohne Erlaubnis funktioniert die App weiter. |
| [Hintergrundarbeit](https://developer.android.com/develop/background-work/background-tasks) | `WorkManager` mit einer Kette einzelner Aufträge (eindeutiger Name, `KEEP` bzw. `APPEND_OR_REPLACE`): Jeder Auftrag lost die Zeit für den nächsten Tag aus (`GreetingTimePicker`). Dazu die Bedingung „Akku nicht niedrig“. Der feste 9-Uhr-Plan älterer Versionen wird beim nächsten App-Start automatisch ersetzt. Keine exakten Wecker, kein Dauerdienst. WorkManager startet erst bei Bedarf, nicht beim App-Start. Der Worker macht nichts, wenn er nichts anzeigen darf. |
| Ressourcen | Alle Oberflächen-Texte liegen in `strings.xml`, die Mehrzahl über `plurals`. Inhalte (Tiere, Sprüche, Nachrichten) liegen als Daten im Katalog und in SQLite. |
| Barrierefreiheit | Beschreibungen für alle Knöpfe und Karten (inklusive „süß“ und „Herz“). Die Gesten sind sichtbar nur Symbole, für Screenreader aber beschriftet. Tippflächen ab 48 dp, „Animationen entfernen“ wird beachtet. |
| Datenbank | Versioniertes Schema mit `onUpgrade` (v1 → v2 → v3 → v4; v3 und v4 ergänzen nur Spalten, bei v4 starten schon benannte Tiere ohne sofortige Sehnsucht), damit bestehende Installationen ihre Daten behalten. Nur parametrisierte Abfragen. `CHECK`- und `UNIQUE`-Bedingungen. |
| Android Lint | `abortOnError = true`: `./gradlew lint` bricht bei Fehlern ab. |
| Build | Versionskatalog `gradle/libs.versions.toml`, Plugins per `alias(...)`, `kotlin { compilerOptions }` statt des veralteten `kotlinOptions`. |
| Manifest | Keine feste Bildschirmausrichtung (Großbildschirme, Android 16). Kein Backup und keine Übertragung auf ein neues Gerät (`allowBackup="false"`, `data_extraction_rules.xml`). Receiver nicht exportiert. |
| Fehlerbehandlung | Alle Datenbankzugriffe laufen über `safeIo`: Ein Fehler wird protokolliert, die App nutzt einen sinnvollen Ersatzwert statt abzustürzen. Eine fehlgeschlagene Push-Nachricht beendet die tägliche Kette nicht. |
| Coroutines | Dispatcher werden injiziert (nie fest im ViewModel). Arbeit außerhalb eines Bildschirms läuft im `applicationScope` des Containers, nie in `GlobalScope` oder ad hoc erzeugten Scopes. |
| Compose-API | Wiederverwendbare Composables nehmen einen `modifier` als ersten optionalen Parameter. Wert-liefernde Composables sind klein geschrieben (`deckPalette()`), UI-Composables groß. Zustand wird nur beim Zeichnen gelesen, wo es um Performance geht. |

## KPIs

| KPI | Umsetzung | Prüfung |
|---|---|---|
| Ladezeit < 1 s | Die erste Karte kommt sofort aus dem Speicher, SQLite lädt parallel auf IO. Die Datenbank wird erst beim ersten Zugriff geöffnet. Keine Netzwerkzugriffe. Dazu R8 und Baseline-/Startup-Profile, und der Fensterhintergrund hat die App-Farbe. | `StartupBenchmark.coldStartup_withBaselineProfile`: der Median von `timeToInitialDisplayMs` soll unter 1000 liegen |
| Max. 3 Klicks | Ein einziger Bildschirm, jede Aktion braucht genau einen Wisch oder Tipp: weiter, süß, Herz, Konfetti. Geste geben: 1 Tipp. Ein Tier abmelden: 1 Tipp in der Push-Nachricht. Alles zurücksetzen: Menü, Zurücksetzen, Bestätigen = 3 Klicks. | `DeckScreenTest` |
| 0 kritische Bugs, Validierung | Einziges Formular ist der Namensdialog: Er wird während der Eingabe geprüft, und „Speichern“ ist erst mit gültigem Namen aktiv. ViewModel, Repository, Datenbank (`CHECK`) und das Lesen aus der Datenbank prüfen erneut. Tier-IDs werden gegen den Katalog geprüft, Nachrichten auf 1 bis 200 Zeichen. Alle Texte laufen durch `Validation.line()`, und SQLite erzwingt `CHECK`- und `UNIQUE`-Bedingungen. Doppel-Swipes sind gesperrt. | `ValidationTest`, `SqliteSentenceLocalDataSourceTest`, `DeckViewModelTest` |
| Geringer Akku- und Speicherverbrauch | Die tägliche Nachricht läuft über WorkManager: ein einzelner Auftrag pro Tag, gebündelt, nicht bei niedrigem Akku. Keine exakten Wecker, keine Dauerdienste, kein Internet. Das Bild wird nur gerendert, wenn die Nachricht wirklich angezeigt wird. Animationen laufen nur im Vordergrund und lösen kein Recompose pro Frame aus. Die Teilchen-Schleife läuft nur, solange Teilchen da sind (höchstens 900), und wird im Hintergrund geleert. SQLite läuft im WAL-Modus. | `StartupBenchmark.swipeFrameTiming`, Android Studio Profiler |

## Tests ausführen
- Unit-Tests: `./gradlew :app:testDebugUnitTest`
- Geräte-Tests: `./gradlew :app:connectedDebugAndroidTest`
- Benchmarks: `./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest`

## Anpassen
- **Push sofort testen:** Ein Tier nach rechts wischen. Dann in Android Studio unter **App Inspection → Background Task Inspector** die Arbeit „greeting-random-time“ auswählen. Dort ist auch die ausgeloste Startzeit zu sehen.
- Das Zeitfenster (7 bis 22 Uhr) steht in `GreetingTimePicker` (`WINDOW_START`, `WINDOW_END`).
- Neue Tiere oder Sprüche kommen in `data/model/Animals.kt`, neue Push-Nachrichten in `data/model/Greetings.kt`. Für eine bestehende Installation musst du in `TierDb` die `VERSION` erhöhen und die neuen Sprüche in `onUpgrade` nachtragen.
- Schrift: `fredoka.ttf` nach `res/font/` legen und in `DeckScreen.kt` `fontFamily = FontFamily(Font(R.font.fredoka))` setzen.
