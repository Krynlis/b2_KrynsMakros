# Inventarmakros

Client-Mod für Minecraft Java 26.3 mit Fabric. Die Makros erscheinen im normalen Spielerinventar auf **BlocksTal.de**. Im Einzelspieler und auf anderen Servern bleiben sie aus.

[Mod herunterladen](https://github.com/Krynlis/Inventarmakros/releases/latest) · [Fehler melden](https://github.com/Krynlis/Inventarmakros/issues) · [GitHub Sponsors](https://github.com/sponsors/Krynlis)

![Vorschau der Makros am Bildschirmrand](docs/Vorschau.png)

*Layoutvorschau mit Beispielnamen, Ersatzschrift und schematischem Inventar. Im Spiel bleibt das bestehende Inventar erhalten.*

## Installation

1. Verwende Minecraft 26.3 mit Fabric Loader ab 0.20.1 und Fabric API für 26.3. Getestet wurde mit Fabric API 0.170.0+26.3.
2. Lege die JAR aus den Releases in den Ordner `mods` deines Minecraft-Profils. Für die Einstellungen kannst du zusätzlich Mod Menu 21.0.3 installieren.
3. Starte das Spiel, verbinde dich über `BlocksTal.de` und öffne das Spielerinventar bei geschlossenem Rezeptbuch. Gib einmal `/warps` ein oder klicke auf die beiden Pfeile neben **Warps**.

Die Spalten sind fest am Bildschirmrand verankert. Bei weniger als 480 GUI-Pixeln Breite können sie ins Inventar ragen. Verkleinere in diesem Fall die GUI-Skalierung. Die beiden linken Listen nutzen die verfügbare Höhe.

## Bedienung

| Element | Linksklick | Weitere Funktionen |
| --- | --- | --- |
| Spawn | `/spawn` | |
| Homes | `/home Name` | **+** setzt ein Home am Standort mit `/sethome Name`. Rechtsklick und Bestätigung senden `/delhome Name`. |
| Warps | `/warp Name` | Rechtsklick ändert den lokalen Anzeigenamen. |
| Rucksack | `/pv` | |
| Enderchest | `/ec` | |
| Filter an/aus | `/invfilter toggle` | Das Inventar bleibt offen. |
| Inventarfilter | `/invfilter Select-Slot 1` bis `9` | Rechtsklick ändert den lokalen Anzeigenamen. Filterregeln werden über die Serverbefehle verwaltet. |
| Angenomme Quests | `/quests tagebuch` | |
| Autotool | `/autotool` | Das Inventar bleibt offen. |
| Spenden | GitHub Sponsors | Minecraft fragt vor dem Öffnen nach. |

Scrolle mit dem Mausrad über der jeweiligen Liste oder ziehe den Scrollbalken. Beim Bearbeiten übernimmt **Enter** die Eingabe, **Esc** bricht ab. Ein leerer Anzeigename stellt den Standard wieder her. Löschen und Überschreiben bereits bekannter Homes brauchen eine Bestätigung per Klick. Lege einen Gegenstand am Mauszeiger vor dem Benutzen der Makros ab.

## Aktualisierung und Einstellungen

- **Homes** werden beim Öffnen über die Tab-Vervollständigung von `/home ` abgefragt. Für eine manuelle Aktualisierung kannst du `/homes` oder die Pfeile neben **Homes** verwenden. Der Chat-Import erkennt unter anderem Listen wie `Homes: Basis, Mine` und anklickbare Home-Befehle.
- **Warps** werden nach `/warps` aus der deutschen Serverausgabe gelesen. Die Mod liest die Anzahl der Seiten und ruft fehlende Seiten nacheinander ab. Stimmen die Anzahl der Namen und die angekündigte Gesamtzahl nicht überein, bleibt die letzte vollständige Liste erhalten. Warps werden mit ihren ursprünglichen Namen gesendet.
- Unter **Mod Menu → Inventarmakros → Einstellungen** kannst du die Mod, Tab-Abfrage, automatische Folgeseiten und Hinweise umschalten. Unter **Filter** und **Warps** änderst du die Anzeigenamen. Mit **Speichern** übernimmst du die Änderungen.
- Namen, Einstellungen und die zuletzt geladenen Listen liegen pro Minecraft-Profil lokal unter `config/inventarmakros/<UUID>.json`. Der Server ist fest auf `BlocksTal.de` mit Standardport beschränkt.

## Selbst bauen

Mit JDK 25 im Projektordner unter Windows `./gradlew.bat build`, unter Linux oder macOS `./gradlew build` ausführen. Der Build führt auch die Tests zu Befehlen, Listenausgaben, Serverabgrenzung und Speicherung aus. Die spielbare Datei liegt danach in `build/libs/Inventarmakros-1.0.0+mc26.3.jar`.
