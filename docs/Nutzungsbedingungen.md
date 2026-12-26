# Nutzungsbedingungen und Datenschutz für Kryn´s Makros

## Was macht der Phoenix?

Mit dem blauen Phoenix erkennt ihr euch in der Tab-Liste auf BlocksTal. **Nur wer mitmacht, sieht die anderen Teilnehmer und ist für sie sichtbar.** Wer die Mod ohne Phoenix verwendet, erscheint ohne Symbol. Das Logo ist kein Identitätsnachweis und sagt nichts über den Rang auf dem Server aus.

| Deine Wahl im Hauptmenü | Was passiert |
| --- | --- |
| **Ja, Phoenix aktivieren** | Du willigst in den unten beschriebenen Abgleich ein. Beim Spielen auf BlocksTal meldet die Mod deine Teilnahme und zeigt die Teilnehmer an. |
| **Nein, danke** | Die Mod speichert deine Ablehnung. Der Phoenix bleibt aus. |
| **Esc** | Das Fenster schließt sich für diesen Spielstart. Beim nächsten Start fragt dich die Mod erneut. |
| **Link zu GitHub** | Du kannst diesen Text lesen, ohne dich zu entscheiden. |

Die Entscheidung wird auf deinem Gerät pro Minecraft-Profil gespeichert. Die anderen Funktionen kannst du auch ohne Phoenix nutzen. Du kannst die Teilnahme jederzeit unter **Inventar → Zahnrad → Phoenix → Speichern** oder direkt unter **Übersicht → Chat & Hinweise** beenden. Deine Einwilligung gilt bis zum Widerruf. Der Widerruf wirkt für die Zukunft.

## Was wird abgeglichen?

Für die freiwillige Erkennung betreibt [Krynlis](https://github.com/Krynlis) den Dienst `server.blame-two.de/kryns-makros/v1`. Ohne Teilnahme sendet die Mod keine Phoenix-Anmeldung. Der Abgleich erfolgt über HTTPS, wenn du auf BlocksTal spielst.

- **Deine öffentliche IP-Adresse** sieht der Phoenix-Dienst von Krynlis beim Verbindungsaufbau, wie auch ein Minecraft-Server, mit dem du dich direkt verbindest. Bei einer Verbindung über einen Proxy kann die sichtbare Adresse abweichen. [PaperMC erklärt die Weiterleitung von Spielerdaten](https://docs.papermc.io/velocity/player-information-forwarding/). Die Phoenix-Teilnehmerliste enthält keine IP-Adressen. Die beiden folgenden Kennungen erzeugt die Mod eigens für den Abgleich.
- **Deine Tageskennung** berechnet die Mod aus deiner Minecraft-UUID und dem UTC-Datum. Wer deine UUID kennt, kann die Kennung nachrechnen. Sie ist daher pseudonym. Der Dienst liefert die aktuellen Tageskennungen an anfragende Clients. Daraus kann jemand auf deine Teilnahme und auf deinen Aufenthalt auf BlocksTal schließen.
- **Eine zufällige Sitzungskennung** dient zum Erneuern und Abmelden deiner Teilnahme. Der Dienst gibt sie nicht an andere Spieler weiter.
- **Der Vergleich mit der Tab-Liste** findet auf deinem Rechner statt. Die Mod übermittelt für den Phoenix weder die Tab-Liste noch Spielernamen, UUIDs im Klartext, Chatnachrichten, Inventarinhalte oder Koordinaten.

Der Dienst hält die Kennungen und die Ablaufzeit im Arbeitsspeicher. Die Mod erneuert die Meldung nach acht Minuten. Beim Öffnen der Tab-Liste aktualisiert sie frühestens nach einer Minute. Beim Ausschalten oder Verlassen versucht sie, den Eintrag sofort abzumelden. Nach spätestens zwölf Minuten ohne Erneuerung ist er ungültig. Der Dienst entfernt abgelaufene Einträge bei der nächsten gültigen Anfrage. Andere Clients können den vorherigen Stand bis zur nächsten Aktualisierung sehen.

## Weitere Verbindungen

- Die [Updateprüfung](Bedienung.md) fragt GitHub nach der aktuellen Version. Du kannst sie in den Einstellungen ausschalten.
- Fehlt die optionale Schrift Archivo Black im lokalen Cache, kann die Mod sie beim Start von Google Fonts laden. Eine Datei namens `kein-font-download` im Ordner `.minecraft/config/inventarmakros` unterbindet diesen Download.
- Beim Öffnen externer Links sieht die jeweilige Website deine Verbindungsdaten. Für GitHub gelten die [Datenschutzhinweise von GitHub](https://docs.github.com/de/site-policy/privacy-policies/github-general-privacy-statement).

## Deine Rechte und Kontakt

Grundlage der freiwilligen Phoenix-Erkennung ist deine Einwilligung nach [Art. 6 Abs. 1 Buchst. a DSGVO](https://eur-lex.europa.eu/legal-content/DE/TXT/?uri=CELEX%3A32016R0679). Du kannst im Rahmen der gesetzlichen Voraussetzungen Auskunft, Berichtigung, Löschung, Einschränkung der Verarbeitung und Datenübertragbarkeit verlangen und dich bei einer Datenschutzaufsichtsbehörde beschweren.

Ansprechpartner für das Projekt ist [Krynlis auf GitHub](https://github.com/Krynlis). Nutze für allgemeine Fragen die [Projektseite](https://github.com/Krynlis/b2_KrynsMakros/issues). Poste keine persönlichen Daten oder Sitzungskennungen in öffentlichen Issues.

## Nutzung auf BlocksTal

Kryn´s Makros ist ein unabhängiges Spielerprojekt. Beachte die [Serverregeln und Hinweise zu einzelnen Funktionen](../README.md#funktionen-und-serverregeln). Nutze die Funktionen nur im erlaubten Umfang. Gib dich nicht als anderer Teilnehmer aus und störe den Dienst nicht durch automatisierte Massenanfragen. Das Ausbleiben eines Symbols kann auch an einer Verbindungsstörung, einer zu schmalen Tab-Liste oder einer verzögerten Aktualisierung liegen.
