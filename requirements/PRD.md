# Product Requirement Document (PRD)

## 1. Vision & Kontext
- **Produktname:** Tierbaby-Glück
- **Ziel:** Süße, handgezeichnete Tierbabys zum Wischen, die einem den Tag versüßen. Tierbabys, die man süß findet, melden sich ab und zu mit einem lieben Gruß per Push-Nachricht, bekommen einen Namen und freuen sich über liebe Gesten. Alles läuft lokal auf dem eigenen Android-Smartphone, ohne Konto und ohne Internet.
- **Zielgruppe:** Freunde und Familie, die sich über kleine, niedliche Glücksmomente im Alltag freuen. Die App wird als APK direkt weitergegeben.

### Mini-Projektbeschreibung
Tierbaby-Glück begann als Web-Seite mit zufälligen Tierbaby-Bildern zum Wischen und Konfetti beim Antippen. Daraus wurde eine native Android-App (Kotlin, Jetpack Compose, SQLite), die als APK an Freunde und Familie geht. Kern der App ist ein Kartenstapel mit 28 gezeichneten Tierbabys: Wischen nach links zeigt das nächste Tier, Wischen nach rechts bewertet es als „süß“. Süße Tierbabys schicken danach Grüße per Push-Nachricht, höchstens einen pro Tag, damit jeder Gruß etwas Besonderes bleibt. Aus Grüßen werden Beziehungen: Tierbabys fragen nach einem Namen, freuen sich über Gesten, vermissen einen, wenn man sich länger nicht meldet, und ihre Grüße lassen sich mit Freunden teilen.

---

## 2. Erfolgsmetriken & KPIs
| KPI | Zielwert | Prüfmethode / Akzeptanzkriterium |
| :--- | :--- | :--- |
| **Performance** | Ladezeit < 1.0s | Erste Interaktion (FCP) unter 1s; Daten lokal gecacht. Unterstützt durch ein Baseline-Profil für Start und Wischen. |
| **UX / Usability** | Max. 3 Klicks | Jede Hauptaktion ist in maximal 3 Klicks erreichbar, z. B. Push antippen → Teilen-Symbol → Ziel-App, oder Menü → Zurücksetzen → Bestätigen. |
| **Fehlerquote** | 0 kritische Bugs | Validierung aller Eingaben vor dem Speichern (z. B. Namen: 1–20 Zeichen, erlaubte Zeichen; Nachrichtentext aus Push-Nachrichten geprüft und auf 400 Zeichen begrenzt). |
| **Battery & Resource Consumption** | geringer Verbrauch | Energie- und Speicherverbrauch im Hintergrund für Alarm- und Benachrichtigungsservices: genau eine geplante Hintergrundarbeit (WorkManager), höchstens eine Push-Nachricht pro Tag, keine Arbeit ohne süße Tierbabys. |

---

## 3. Technischer Rahmen (Tech Stack & Reglement)
- **Frontend:** [Kotlin, Jetpack Compose]
- **Backend / Datenbank:** [SQLite]
- **Hintergrund & Benachrichtigungen:** [WorkManager, Android Notifications]
- **Paket-ID:** de.lazyjoe.tierbaby (seit Version 11.0; davor de.tierbaby.app)
- **Reglement:** Android Architektur-Empfehlungen (Unidirektionaler Datenfluss, ViewModel mit StateFlow, Repositories, manuelle Dependency Injection) und Android Kotlin Coding Guidelines (ktlint, Stil android_studio, max. 100 Zeichen pro Zeile).
- **Build:** Android Gradle Plugin 9.4.0 (vorübergehend, da Android Studio Rabbit 1 maximal 9.4 unterstützt; nach einem Android Studio Update wieder 9.5.3), Release-APK signiert mit eigenem Keystore, Name TierbabyGlueck-<buildType>.apk.

---

## 4. Anforderungskatalog (Versioniert)

> Die Ausbaustufen 1–7 entstanden vor dem 08.12.2026 und sind in Version 10.0 enthalten. Welche App-Version (versionCode) zu welcher Ausbaustufe gehörte, wurde nicht festgehalten. Ab Version 10.0 sind die Versionen mit Datum dokumentiert.

### Vorläufer: Web-Seite
> **Status:** Abgeschlossen

#### Feature 0.1: [Tierbabys zum Wischen im Browser]
- **Beschreibung:** Eine Web-Seite zeigt zufällig Bilder von süßen Tierbabys. Durch Wischen erscheint das nächste Tierbaby. Ein Tipp auf das Bild lässt Konfetti regnen. Die Seite ist richtig niedlich gestaltet.
- **User Story:** Als User möchte ich süße Tierbabys durchwischen können, um mich kurz an etwas Niedlichem zu erfreuen.
- **Akzeptanzkriterien:**
- Kriterium 1: Die Tierbabys erscheinen in zufälliger Reihenfolge.
- Kriterium 2: Wischen zeigt das nächste Tierbaby.
- Kriterium 3: Ein Tipp auf das Bild lässt Konfetti regnen.

---

### Ausbaustufe 1 (MVP) – Android-App
> **Status:** Abgeschlossen

#### Feature 1.1: [Android-App zum Teilen]
- **Beschreibung:** Die Web-Seite wird zu einer nativen Android-App, die als APK mit Freunden geteilt werden kann. Es gibt 28 handgezeichnete Tierbabys. Die süßen Sprüche bei den Tierbabys variieren.
- **User Story:** Als User möchte ich die Tierbabys als App auf meinem Handy haben, um sie jederzeit anschauen und mit Freunden teilen zu können.
- **Akzeptanzkriterien:**
- Kriterium 1: Die App ist eine native Android-App (Kotlin, Jetpack Compose, SQLite).
- Kriterium 2: Es gibt mindestens 28 verschiedene Tierbabys.
- Kriterium 3: Jedes Tierbaby hat mehrere süße Sprüche, die zufällig wechseln.
- Kriterium 4: Die App lässt sich als APK an Freunde weitergeben.

#### Feature 1.2: [Konfetti und Herzchenregen]
- **Beschreibung:** Ein Tipp auf den Bildschirm lässt Konfetti regnen. Ein Tipp auf das Herz-Symbol lässt super viele Herzchen regnen.
- **User Story:** Als User möchte ich mit einem Tipp Konfetti oder Herzchen regnen lassen, um meine Freude über ein Tierbaby zu zeigen.
- **Akzeptanzkriterien:**
- Kriterium 1: Ein Tipp auf den Bildschirm lässt Konfetti regnen.
- Kriterium 2: Ein Tipp auf das Herz-Symbol lässt super viele Herzchen regnen.

#### Feature 1.3: [Qualität und Architektur]
- **Beschreibung:** Die App wird nach den KPIs (Abschnitt 2), den Android Architektur-Empfehlungen und den Android Coding Guidelines umgesetzt bzw. refaktoriert.
- **User Story:** Als Entwickler möchte ich eine schnelle, stabile und wartbare App, um sie sicher weiterentwickeln zu können.
- **Akzeptanzkriterien:**
- Kriterium 1: Die KPIs aus Abschnitt 2 werden eingehalten.
- Kriterium 2: Die Architektur folgt den Android Architektur-Empfehlungen.
- Kriterium 3: Der Code hält die Android Coding Guidelines ein.

---

### Ausbaustufe 2 – Süß bewerten und Grüße
> **Status:** Abgeschlossen

#### Feature 2.1: [Süß bewerten]
- **Beschreibung:** Wischen nach rechts bewertet ein Tierbaby als „süß“. Wischen nach links zeigt einfach das nächste Tierbaby.
- **User Story:** Als User möchte ich Tierbabys als süß bewerten können, um meine Lieblinge auszuwählen.
- **Akzeptanzkriterien:**
- Kriterium 1: Wischen nach rechts bewertet das Tierbaby als süß und speichert die Bewertung.
- Kriterium 2: Wischen nach links zeigt das nächste Tierbaby.

#### Feature 2.2: [Grüße per Push-Nachricht]
- **Beschreibung:** Ein als süß bewertetes Tierbaby sendet super süße Push-Nachrichten. Jedes Tierbaby hat mehrere eigene Nachrichten, die zufällig gewählt werden. Das Bild des Tierbabys erscheint in der Push-Nachricht.
- **User Story:** Als User möchte ich von meinen süßen Tierbabys Grüße bekommen, um mich täglich über sie zu freuen.
- **Akzeptanzkriterien:**
- Kriterium 1: Süß bewertete Tierbabys senden Push-Nachrichten.
- Kriterium 2: Jedes Tierbaby hat mehrere Nachrichten, zufällig gewählt, nie zweimal hintereinander dieselbe.
- Kriterium 3: Die Push-Nachricht zeigt das Bild des Tierbabys.
- Kriterium 4: Die Erlaubnis für Benachrichtigungen wird erst im passenden Moment erfragt.

#### Feature 2.3: [Funkelnde Augen]
- **Beschreibung:** Bekommt ein Tierbaby ein Herz, funkeln danach seine Augen, in der App und im Bild der Push-Nachricht.
- **User Story:** Als User möchte ich sehen, welchen Tierbabys ich ein Herz geschenkt habe, um meine Zuneigung sichtbar zu machen.
- **Akzeptanzkriterien:**
- Kriterium 1: Nach einem Herz funkeln die Augen des Tierbabys.
- Kriterium 2: Die Funkelaugen erscheinen in der App und im Bild der Push-Nachricht.

---

### Ausbaustufe 3 – Abmelden und Zurücksetzen
> **Status:** Abgeschlossen

#### Feature 3.1: [Nicht mehr melden]
- **Beschreibung:** Ein einzelnes Tierbaby kann abgemeldet werden, sodass es keine Push-Nachrichten mehr schickt. Das ist nur in der Push-Nachricht möglich, nicht zusätzlich in der App.
- **User Story:** Als User möchte ich einzelne Tierbabys abmelden können, um nur noch Grüße von den Tierbabys zu bekommen, die ich möchte.
- **Akzeptanzkriterien:**
- Kriterium 1: Jede Push-Nachricht hat die Aktion „Nicht mehr melden“.
- Kriterium 2: Die Aktion meldet genau dieses Tierbaby ab, ohne die App zu öffnen.
- Kriterium 3: In der App gibt es kein Abmelden einzelner Tierbabys.
- Kriterium 4: Ist kein süßes Tierbaby mehr übrig, wird die Hintergrundarbeit beendet.

#### Feature 3.2: [Alles zurücksetzen]
- **Beschreibung:** Der User kann die App in den Ursprungszustand zurücksetzen. Dabei wird alles gelöscht und es gibt keine Push-Nachrichten mehr.
- **User Story:** Als User möchte ich die App komplett zurücksetzen können, um wieder neu anzufangen.
- **Akzeptanzkriterien:**
- Kriterium 1: Das Zurücksetzen ist über das Menü erreichbar und erfordert eine Sicherheitsabfrage.
- Kriterium 2: Alle Süß-Bewertungen, Herzen und der Zähler werden gelöscht.
- Kriterium 3: Geplante und angezeigte Push-Nachrichten werden entfernt.
- Kriterium 4: Danach ist die App wie bei der ersten Installation.

---

### Ausbaustufe 4 – Zufällige Uhrzeit
> **Status:** Abgeschlossen

#### Feature 4.1: [Push-Nachrichten zu zufälliger Uhrzeit]
- **Beschreibung:** Die Push-Nachrichten kommen nicht immer fest um 9 Uhr. Die Uhrzeit variiert zwischen 7 Uhr morgens und 22 Uhr abends.
- **User Story:** Als User möchte ich Grüße zu wechselnden Uhrzeiten bekommen, um jedes Mal überrascht zu werden.
- **Akzeptanzkriterien:**
- Kriterium 1: Die Uhrzeit wird jeden Tag zufällig zwischen 07:00 und 22:00 Uhr gewählt.
- Kriterium 2: Nachts wird nie gesendet. Verschiebt Android einen Auftrag über 22 Uhr hinaus, wird neu ausgelost.

---

### Ausbaustufe 5 – Namen geben
> **Status:** Abgeschlossen

#### Feature 5.1: [Namen geben]
- **Beschreibung:** Hat ein Tierbaby 3 Push-Nachrichten geschickt, fragt es, ob der User ihm einen Namen geben möchte. Der Name wird gespeichert. Lehnt der User ab, kann er wählen, nicht mehr gefragt zu werden; ansonsten wird er danach alle 5 Push-Nachrichten erneut gefragt.
- **User Story:** Als User möchte ich meinen Tierbabys Namen geben, um eine persönlichere Beziehung zu ihnen zu haben.
- **Akzeptanzkriterien:**
- Kriterium 1: Mit seiner 3. Push-Nachricht fragt ein Tierbaby nach einem Namen.
- Kriterium 2: Der Name wird gespeichert und erscheint auf der Karte und im Titel der Push-Nachrichten.
- Kriterium 3: Bei Ablehnung kann der User „Nicht mehr fragen“ wählen.
- Kriterium 4: Ohne „Nicht mehr fragen“ wird der User alle 5 Push-Nachrichten erneut gefragt.
- Kriterium 5: Der Name wird vor dem Speichern geprüft (1–20 Zeichen, erlaubte Zeichen).

---

### Ausbaustufe 6 – Liebe Gesten
> **Status:** Abgeschlossen

#### Feature 6.1: [Liebe Gesten]
- **Beschreibung:** Tierbabys mit Namen können mit Gesten belohnt werden: Streicheln, Kraulen, ganz lieb zusprechen, etwas Leckeres geben und Kuscheln. Die Gesten werden ausschließlich über Symbole dargestellt. Das Tierbaby freut sich sichtbar.
- **User Story:** Als User möchte ich meinen Tierbabys liebe Gesten schenken, um ihnen meine Zuneigung zu zeigen.
- **Akzeptanzkriterien:**
- Kriterium 1: Gesten sind nur für Tierbabys mit Namen möglich.
- Kriterium 2: Die Gesten sind in der App auswählbar und werden nur als Symbole dargestellt, ohne Text.
- Kriterium 3: Tierbabys ohne Namen zeigen die Gesten-Symbole gar nicht an.
- Kriterium 4: Nach einer Geste freut sich das Tierbaby: Es hüpft, lacht, und Freudensymbole steigen auf.
- Kriterium 5: Jede Geste hat ein eigenes, unterscheidbares Symbol (Kraulen: Pfote).

---

### Ausbaustufe 7 – Sehnsucht
> **Status:** Abgeschlossen

#### Feature 7.1: [Sehnsucht nach Gesten]
- **Beschreibung:** Hat ein Tierbaby mit Namen längere Zeit keine Geste bekommen, bittet es per Push-Nachricht lieb um eine Geste.
- **User Story:** Als User möchte ich erinnert werden, wenn ich mich länger nicht um ein Tierbaby gekümmert habe, um die Beziehung lebendig zu halten.
- **Akzeptanzkriterien:**
- Kriterium 1: Nach 3 Tagen ohne Geste (ab der letzten Geste bzw. Namensvergabe) bittet das Tierbaby in seiner nächsten Push-Nachricht um eine Geste.
- Kriterium 2: Ein Tipp auf die Nachricht öffnet die App mit genau diesem Tierbaby.
- Kriterium 3: Frühestens 3 Tage später bittet es erneut.
- Kriterium 4: Abgemeldete Tierbabys bitten nicht.
- Kriterium 5 (Nachtrag 09.12.2026): Es bleibt bei höchstens einer Push-Nachricht pro Tag. Die Bitte ersetzt an diesem Tag die normale Nachricht.

---

### Version 10.0 – [08.12.2026]
> **Status:** Abgeschlossen

#### Feature 10.1: [APK-Name]
- **Beschreibung:** Die gebauten APKs heißen TierbabyGlueck-<buildType>.apk, damit sie beim Weitergeben eindeutig erkennbar sind.
- **User Story:** Als Entwickler möchte ich erkennbare APK-Dateinamen, um die richtige Datei an Freunde zu schicken.
- **Akzeptanzkriterien:**
- Kriterium 1: Die Release-APK heißt TierbabyGlueck-release.apk.

---

### Version 11.0 – [12.12.2026]
> **Status:** Abgeschlossen

#### Feature 11.1: [Neuer Kartenhinweis]
- **Beschreibung:** Gesüßte Tierbabys zeigen auf der Karte statt „Meldet sich täglich“ den Hinweis „Denkt an dich und schreibt dir bald 💌“, da sich mehrere süße Tierbabys abwechseln. Der Süß-Knopf heißt „Süß! Dieses Baby schreibt dir ab und zu“.
- **User Story:** Als User möchte ich einen zutreffenden, netten Hinweis sehen, um nicht jeden Tag eine Nachricht von jedem Tierbaby zu erwarten.
- **Akzeptanzkriterien:**
- Kriterium 1: Der Kartenhinweis lautet „Denkt an dich und schreibt dir bald 💌“.
- Kriterium 2: Der Hinweis bleibt bewusst ohne festen Takt.

#### Feature 11.2: [Push-Nachricht antippen]
- **Beschreibung:** Wird eine Push-Nachricht angeklickt, öffnet sich die App mit dem Tierbaby aus der Push-Nachricht. Der Text der Push-Nachricht wird angezeigt, damit der User ihn in Ruhe lesen kann.
- **User Story:** Als App User möchte ich Push-Nachrichten anklicken können und dann in Ruhe die Nachricht lesen und das Tierchen angucken können, damit ich den schönen Moment voll auskosten kann.
- **Akzeptanzkriterien:**
- Kriterium 1: Ein Tipp auf die Push-Nachricht öffnet die App mit genau diesem Tierbaby oben auf dem Stapel.
- Kriterium 2: Der Text der Push-Nachricht steht als Briefchen („💌 Deine Nachricht“) auf der Karte, bis sie weggewischt wird.
- Kriterium 3: Bei der Namensfrage öffnet sich zusätzlich der Namensdialog.
- Kriterium 4: Der Nachrichtentext wird nur über den nicht exportierten Eingang der App angenommen, geprüft und auf 400 Zeichen begrenzt.
- Kriterium 5: Das Briefchen bleibt auch erhalten, wenn Android die App im Hintergrund beendet.

#### Feature 11.3: [Lange Texte ausklappen]
- **Beschreibung:** Sprüche und Briefchen, die zu lang für die Karte sind, lassen sich ganz lesen bzw. ausklappen. Die Usability steht dabei im Vordergrund.
- **User Story:** Als User möchte ich lange Sprüche ganz lesen können, um keinen Gruß zu verpassen.
- **Akzeptanzkriterien:**
- Kriterium 1: Passt ein Text nicht ganz auf die Karte, steht darunter „Weiterlesen ▾“.
- Kriterium 2: Ein Tipp klappt den Text auf, „Einklappen ▴“ wieder zu.
- Kriterium 3: Sehr lange Texte lassen sich aufgeklappt scrollen; Wischen zur Seite bleibt Wischen.
- Kriterium 4: Ein Tipp auf den Text löst kein Konfetti aus. Passt der Text ganz hinein, bleibt ein Tipp auf die Karte Konfetti.
- Kriterium 5: Screenreader lesen immer den ganzen Text vor.

#### Feature 11.4: [Open-Source-Lizenzen]
- **Beschreibung:** Im Menü gibt es einen Dialog mit den Open-Source-Lizenzen aller verwendeten Bibliotheken.
- **User Story:** Als User möchte ich sehen, welche Open-Source-Bibliotheken die App nutzt, um die Lizenzbedingungen nachvollziehen zu können.
- **Akzeptanzkriterien:**
- Kriterium 1: Der Lizenzdialog ist über das Menü erreichbar und zeigt den Text der Apache-Lizenz 2.0.
- Kriterium 2: Ein Test stellt sicher, dass die Liste alle Bibliotheken des Release-Builds enthält.

#### Feature 11.5: [Schnellerer Start]
- **Beschreibung:** Ein Baseline-Profil sorgt dafür, dass die App schneller startet und beim ersten Wischen weniger ruckelt.
- **User Story:** Als User möchte ich, dass die App sofort startet, um ohne Wartezeit loslegen zu können.
- **Akzeptanzkriterien:**
- Kriterium 1: Ein Baseline- und ein Startup-Profil sind im Release-Build enthalten.

---

### Version 12.0 – [15.12.2026]
> **Status:** Abgeschlossen

#### Feature 12.1: [Tierbaby-Grüße mit Freunden teilen]
- **Beschreibung:** Eine Nachricht von einem Tierbaby, die der User erhält, lässt sich verschicken. Öffnet der User einen Gruß per Klick auf die Push-Nachricht, erscheint beim Briefchen ein Teilen-Symbol, ohne zusätzlichen Text. Ein Klick auf das Symbol bietet die üblichen Dienste zum Verschicken und Teilen an.
- **User Story:** Als App User möchte ich meine niedlichen Grüße von meinem Baby Tierchen mit meinen Freunden teilen können, weil es so süß ist und damit sie wissen, dass ich an sie denke.
- **Akzeptanzkriterien:**
- Kriterium 1: Der User kann per Teilen-Symbol erhaltene Tierchen-Grüße an Freunde verschicken.
- Kriterium 2: Das Teilen-Symbol erscheint in der App bei der Grußkarte (nur beim Briefchen, nicht bei normalen Sprüchen und nicht auf der Karte darunter).
- Kriterium 3: Es wird kein zusätzlicher Text erzeugt: verschickt werden nur das Bild des Tierbabys und der Grußtext.
- Kriterium 4: Die Tippfläche ist mindestens 48 dp groß; Screenreader sagen „Gruß teilen, Schaltfläche“.
- Kriterium 5: Für das Teilen wird nichts lange gespeichert: höchstens 3 Bilder, keines länger als 1 Stunde; aufgeräumt wird bei jedem Teilen und beim Öffnen der App.
- Kriterium 6: Ein Doppeltipp öffnet das Teilen-Menü nur einmal. Klappt das Bild nicht, wird wenigstens der Text geteilt.
- Kriterium 7: Wird die App beim Teilen neu aufgebaut (z. B. durch Drehen), öffnet sich das Teilen-Menü trotzdem genau einmal; es öffnet sich erst, wenn die App sichtbar ist.

#### Feature 12.2: [Fix: Push-Nachricht vom Sperrbildschirm]
- **Beschreibung:** Wurde eine Push-Nachricht auf dem Sperrbildschirm angetippt, öffnete sich nach dem Entsperren ein anderes Tierbaby als das aus der Nachricht. Ursache: Android baute die App beim Entsperren neu auf, bevor der Wunsch angezeigt wurde.
- **User Story:** Als App User möchte ich auch vom Sperrbildschirm aus genau das Tierbaby aus der Push-Nachricht sehen, um den Gruß nicht zu verpassen.
- **Akzeptanzkriterien:**
- Kriterium 1: Nach dem Entsperren erscheint das Tierbaby aus der Push-Nachricht mit seiner Nachricht, auch wenn die App dabei neu aufgebaut wird.
- Kriterium 2: Ein bereits angezeigter Gruß wird nach Drehen oder Neuaufbau nicht erneut abgespielt.
- Kriterium 3: Wird die App über „Zuletzt verwendet“ wiedergeöffnet, erscheint kein alter Gruß und die aktuelle, ungelesene Push-Nachricht bleibt stehen.

---

### Version 13.0 – [17.12.2026]
> **Status:** Abgeschlossen

#### Feature 13.1: [Eindeutiger Süß-Knopf]
- **Beschreibung:** Der Süß-Knopf unter der Karte zeigte einen Pfeil nach rechts („›“), der leicht als „weiter“ verstanden wurde. So wurden Tierbabys versehentlich gesüßt. Der Knopf bekommt ein eindeutiges Süß-Symbol.
- **User Story:** Als App User möchte ich auf den ersten Blick erkennen, welcher Knopf ein Tierbaby süßt, um nicht versehentlich Tierbabys zu süßen.
- **Akzeptanzkriterien:**
- Kriterium 1: Der Süß-Knopf zeigt ein strahlendes Gesicht mit fröhlich zugekniffenen Augen und roten Bäckchen statt eines Pfeils.
- Kriterium 2: Der Knopf wirkt weiterhin wie Wischen nach rechts; Screenreader sagen „Süß! Dieses Baby schreibt dir ab und zu“.

#### Feature 13.2: [Süßen rückgängig machen]
- **Beschreibung:** Nach dem Süßen erscheint unten für einige Sekunden die Leiste „Süß gemerkt 💌 · Rückgängig“. Ein Tipp auf „Rückgängig“ nimmt das Süßen zurück.
- **User Story:** Als App User möchte ich ein versehentliches Süßen sofort zurücknehmen können, um nur Grüße von Tierbabys zu bekommen, die ich wirklich süß finde.
- **Akzeptanzkriterien:**
- Kriterium 1: Nach jedem neuen Süßen (Wischen nach rechts oder Süß-Knopf) erscheint die Leiste „Süß gemerkt 💌 · Rückgängig“ für einige Sekunden.
- Kriterium 2: Ein Tipp auf „Rückgängig“ macht das Tierbaby wieder nicht süß; es meldet sich nicht per Push-Nachricht. Seine Karte kommt wieder nach oben.
- Kriterium 3: Herz und Name des Tierbabys bleiben erhalten.
- Kriterium 4: Ist danach kein Tierbaby mehr süß, endet die tägliche Hintergrundarbeit.
- Kriterium 5: War das Tierbaby schon vorher süß, erscheint keine Leiste.
- Kriterium 6: Nur das zuletzt gesüßte Tierbaby lässt sich zurücknehmen; ein neues Süßen ersetzt die Leiste.

#### Feature 13.3: [Namensfrage ohne lange Wartezeit]
- **Beschreibung:** Tierbabys melden sich reihum, höchstens eine Push-Nachricht pro Tag. Bei vielen süßen Tierbabys kam die 3. Nachricht und damit die Namensfrage erst nach Wochen. Die erste Namensfrage bekommt deshalb eine Frist; ist sie abgelaufen, darf das Tierbaby vor der Reihe fragen. Sonst bleibt alles wie bisher.
- **User Story:** Als App User möchte ich, dass meine Tierchen, die ich gesüßt habe, sich schon nach einiger Zeit melden und um einen Namen bitten, damit ich einen persönlichen Bezug zu ihnen habe.
- **Akzeptanzkriterien:**
- Kriterium 1: Eine Woche nach seiner ersten Push-Nachricht ist die erste Namensfrage eines Tierbabys fällig, auch wenn es reihum noch nicht seine 3. Nachricht wäre.
- Kriterium 2: Ein Tierbaby mit fälliger Namensfrage darf vor der Reihe dran sein; bei mehreren fragt zuerst das mit der ältesten Frist.
- Kriterium 3: Höchstens jede zweite Push-Nachricht ist so vorgezogen; dazwischen kommen die anderen Tierbabys wie gewohnt dran. Es bleibt bei höchstens einer Push-Nachricht pro Tag.
- Kriterium 4: Bei wenigen Tierbabys bleibt es bei der 3. Push-Nachricht. Wiederholungen nach „Nein danke“ kommen wie bisher alle 5 Nachrichten, „Nicht mehr fragen“ und ein vergebener Name beenden die Frage.
- Kriterium 5: Bestehende Daten bleiben beim Update erhalten; Tierbabys, die sich schon gemeldet haben, bekommen die Frist ab ihrer letzten Nachricht.

---

## 5. Change Log
- **Vorläufer (Web-Seite):** Hinzufügen von Feature 0.1. Zufällige Tierbaby-Bilder zum Wischen, Konfetti beim Antippen.
- **Ausbaustufe 1 (MVP):** Hinzufügen von Feature 1.1, Feature 1.2 und Feature 1.3. Native Android-App mit 28 Tierbabys und wechselnden Sprüchen, Konfetti und Herzchenregen. Umsetzung nach KPIs, Architektur-Empfehlungen und Coding Guidelines.
- **Ausbaustufe 2:** Hinzufügen von Feature 2.1, Feature 2.2 und Feature 2.3. Süß bewerten per Wischen nach rechts. Grüße per Push-Nachricht mit Bild. Funkelnde Augen nach einem Herz.
- **Ausbaustufe 3:** Hinzufügen von Feature 3.1 und Feature 3.2. „Nicht mehr melden“ pro Tierbaby, nur in der Push-Nachricht. Alles zurücksetzen mit Sicherheitsabfrage.
- **Ausbaustufe 4:** Hinzufügen von Feature 4.1. Push-Nachrichten zu zufälliger Uhrzeit zwischen 7 und 22 Uhr.
- **Ausbaustufe 5:** Hinzufügen von Feature 5.1. Namensfrage ab der 3. Push-Nachricht, erneut alle 5 Nachrichten oder „Nicht mehr fragen“.
- **Ausbaustufe 6:** Hinzufügen von Feature 6.1. Liebe Gesten nur für Tierbabys mit Namen, nur als Symbole, mit sichtbarer Freude.
- **Ausbaustufe 7:** Hinzufügen von Feature 7.1. Sehnsucht nach 3 Tagen ohne Geste.
- **v10.0 (08.12.2026):** Erste dokumentierte Version, enthält die Ausbaustufen 1–7. Hinzufügen von Feature 10.1. APK-Name TierbabyGlueck-<buildType>.apk.
- **Nachtrag (09.12.2026):** Feature 7.1 um Kriterium 5 ergänzt. Entscheidung: insgesamt höchstens eine Push-Nachricht pro Tag, die süßen Tierbabys wechseln sich ab, damit die Grüße etwas Besonderes bleiben. Die Idee eines Tageskontingents (2–3 Nachrichten pro Tag) wurde verworfen.
- **v11.0 (12.12.2026):** Hinzufügen von Feature 11.1, Feature 11.2, Feature 11.3, Feature 11.4 und Feature 11.5. Neuer Kartenhinweis „Denkt an dich und schreibt dir bald 💌“. Push-Nachricht antippen öffnet das Tierbaby mit seinem Briefchen. Lange Texte ausklappen. Open-Source-Lizenzen. Baseline-Profil. Paket-ID geändert auf de.lazyjoe.tierbaby (Achtung: Installationen mit der alten Paket-ID de.tierbaby.app werden nicht überschrieben; die alte App muss nach dem Übertragen der Daten deinstalliert werden). Android Gradle Plugin vorübergehend auf 9.4.0.
- **v12.0 (15.12.2026):** Hinzufügen von Feature 12.1 und Feature 12.2. Tierbaby-Grüße mit Bild und Text teilen, ohne zusätzlichen Text. Fix: Push-Nachricht vom Sperrbildschirm zeigt das richtige Tierbaby; alter Gruß wird beim Wiedereröffnen aus „Zuletzt verwendet“ nicht erneut gezeigt. Stil-Korrekturen und zahlreiche neue Tests.
- **v13.0 (17.12.2026):** Hinzufügen von Feature 13.1, Feature 13.2 und Feature 13.3. Eindeutiges Süß-Symbol statt Pfeil. „Rückgängig“ nach dem Süßen. Erste Namensfrage eine Woche nach der ersten Push-Nachricht fällig und dann vorgezogen, sodass Tierbabys auch bei vielen süßen Tierbabys in der Regel innerhalb von rund 2 Wochen nach ihrem Namen fragen (Datenbank-Version 5). Stil-Korrekturen (Import-Reihenfolge, Zeilenlänge). Tests für das Datenbank-Update; Gerätetests unabhängig vom Gerätetempo.

---

## 6. Offene Punkte
- Nach einem Android Studio Update: Android Gradle Plugin wieder auf 9.5.3 stellen.
