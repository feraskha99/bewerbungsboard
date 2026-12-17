# Jobspur

Ein lokales Bewerbungsboard mit **Java 21**, **Spring Boot**, **Spring JDBC** und **H2**. Speichere interessante Stellen, verfolge deine Bewerbungen und exportiere Gesprächstermine in deinen Kalender. Die deutsche Oberfläche läuft ohne Node.js oder externe Dienste.

![Demo: Bewerbungen nach Status mit dem nächsten Gespräch](docs/board.png)

## In zwei Minuten ausprobieren

Voraussetzung: JDK 21. Beim ersten Build lädt der Maven Wrapper Maven und die Abhängigkeiten herunter.

**Windows · PowerShell**

```powershell
.\mvnw.cmd clean verify
java -jar target/bewerbungsboard-1.0.0.jar --spring.profiles.active=demo
```

**Linux / macOS**

```sh
./mvnw clean verify
java -jar target/bewerbungsboard-1.0.0.jar --spring.profiles.active=demo
```

Öffne **[127.0.0.1:8080](http://127.0.0.1:8080)**. Zum Beenden im Terminal `Strg+C` drücken.

- **Demo:** Enthält erfundene Unternehmen und relative Termine. Änderungen liegen nur im Arbeitsspeicher.
- **Eigene Bewerbungen:** Starte das gebaute Programm ohne Demo-Parameter: `java -jar target/bewerbungsboard-1.0.0.jar`. Beim ersten Start ist das Board leer. Die Daten bleiben unter `~/.jobspur/` außerhalb des Projekts auf deinem Rechner. Das Programm bindet an die lokale Adresse und hat keine Benutzeranmeldung.

## Was lässt sich testen?

1. Speichere eine Stelle mit Link und Notizen. Öffne die Karte und ändere den Status auf **Beworben**.
2. Wähle **Gespräch**, trage Datum und Uhrzeit ein und lade unter **Termine** die Kalenderdatei herunter.
3. Trage bei einer zweiten Bewerbung denselben Termin ein. Die API weist den Konflikt zurück. Der ursprüngliche Eintrag bleibt erhalten.
4. Lege eine Bewerbung über den Status **Archiv** ab. Sie bleibt bearbeitbar, der Gesprächstermin wird freigegeben.

Es gibt pro Bewerbung einen aktuellen Gesprächstermin. Ein Wechsel zu einem anderen Status entfernt ihn. Die Kalenderdatei ist eine Momentaufnahme, keine automatische Synchronisierung.

## Technische Entscheidungen

- **Gleichzeitige Änderungen:** Ein Update prüft die Versionsnummer direkt in der SQL-Anweisung. Ein veralteter Tab kann weder überschreiben noch löschen. Der Server antwortet mit HTTP 409.
- **Zeit und Konflikte:** Die Oberfläche verwendet die Ortszeit des Browsers. Der Server normalisiert den Zeitpunkt auf eine UTC-Minute. Eine UNIQUE-Bedingung in H2 verhindert doppelte Startzeiten auch bei parallelen Anfragen. Unterschiedliche Startzeiten mit überlappender Dauer werden nicht geprüft.
- **Datenschutz:** Die Kalenderdatei enthält Firma, Stelle und Startzeit, aber keine persönlichen Notizen. Die Weboberfläche verwendet lokale Skripte und Grafiken.

## HTTP-API

| Methode | Pfad | Ergebnis |
| --- | --- | --- |
| GET | `/api/applications` | Alle Einträge, zuletzt geänderte zuerst |
| POST | `/api/applications` | Neuer Eintrag, 201 mit Location |
| GET | `/api/applications/{id}` | Einzelner Eintrag |
| PUT | `/api/applications/{id}?version=0` | Vollständige Aktualisierung |
| DELETE | `/api/applications/{id}?version=0` | Löschen, 204 |

Für PUT und DELETE gilt die **aktuelle** Version aus der letzten Antwort. Die Werte für `stage` sind `SAVED`, `APPLIED`, `INTERVIEW`, `OFFER` und `CLOSED`.

```json
{
  "company": "Nordbogen",
  "title": "Java Developer",
  "location": "Würzburg",
  "stage": "INTERVIEW",
  "appliedOn": "2026-12-10",
  "interviewAt": "2026-12-22T13:30:00Z",
  "url": "https://example.org/jobs/java",
  "notes": "Fragen zur Einarbeitung vorbereiten."
}
```

## Tests

`./mvnw test` startet Spring Boot auf einem freien Port mit einer isolierten In-Memory-Datenbank. Die [Integrationstests](src/test/java/io/github/feraskha99/jobspur/ApplicationApiTest.java) verwenden echte HTTP-Anfragen, auch für konkurrierende Buchungen, ungültige Eingaben und veraltete Änderungen.
