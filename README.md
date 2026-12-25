# b2_Inventarmakros

Client-Mod für Minecraft Java 26.3 mit Fabric. Die Makros erscheinen im normalen Spielerinventar auf **BlocksTal.de**. Im Einzelspieler und auf anderen Servern bleiben sie aus.

[Mod herunterladen](https://github.com/Krynlis/Inventarmakros/releases/latest) · [Alle benötigten Downloads](#installation) · [Fehler melden](https://github.com/Krynlis/Inventarmakros/issues/new) · [GitHub Sponsors](https://github.com/sponsors/Krynlis)

## Installation

| Download für Minecraft Java 26.3 | Wofür brauche ich das? |
| --- | --- |
| [Minecraft Launcher](https://www.minecraft.net/de-de/download) | Starte die Java Edition in Version **26.3**. |
| [Fabric Installer](https://fabricmc.net/use/installer/) | Installiere **Fabric Loader ab 0.20.1** für Minecraft **26.3** im Reiter **Client**. |
| [Fabric API 0.170.0+26.3](https://modrinth.com/mod/fabric-api/version/0.170.0%2B26.3) | Erforderliche Bibliothek. Lege die JAR in den Ordner `mods`. |
| [b2_Inventarmakros 1.1.0 herunterladen](https://github.com/Krynlis/Inventarmakros/releases/download/v1.1.0/b2_Inventarmakros-1.1.0%2Bmc26.3.jar) | Lege die Mod-JAR ebenfalls in `mods`. Ersetze eine frühere Version. Deine Einstellungen bleiben erhalten. |
| [Mod Menu 21.0.3](https://modrinth.com/mod/modmenu/version/21.0.3) | **Optional, für die Einstellungen im Spiel.** Lege die JAR in `mods`. Öffne dann **Mods → b2_Inventarmakros → Einstellungen**. |

Der [offizielle Launcher bringt Java mit](https://docs.fabricmc.net/players/installing-java/windows). Falls dein Launcher eine eigene Java-Installation verlangt, verwende [Java 25](https://adoptium.net/temurin/releases/?version=25).

Unter Windows liegt der Standardordner bei `%APPDATA%\.minecraft\mods`. Bei einem eigenen Spielverzeichnis verwende den dortigen Ordner `mods`. Starte das Fabric-Profil für 26.3, verbinde dich mit `BlocksTal.de` und öffne das Spielerinventar bei geschlossenem Rezeptbuch. Gib einmal `/warps` ein oder klicke auf die beiden Pfeile neben **Warps**.

Beim ersten Start wird die optionale Schrift Archivo Black von Google geladen. Hinweise zur lokalen Speicherung und zum Offline-Betrieb stehen unter [Schriften](#schriften).

## Vorschau

![Vorschau der Makros am Bildschirmrand](docs/Vorschau.png)

*Layoutvorschau mit Archivo Black bei 85 %, Beispielnamen und schematischem Inventar. Die Seitenleisten haben einen schwarzen Hintergrund mit 80 % Deckkraft.*

Die Spalten sind fest am Bildschirmrand verankert. Bei weniger als 442 GUI-Pixeln Breite können sie ins Inventar ragen. Verkleinere in diesem Fall die GUI-Skalierung. Die beiden linken Listen nutzen die verfügbare Höhe.

## Bedienung

Ein Linksklick auf ein Befehlsmakro schließt das Inventar, öffnet den Chat mit dem Befehl und bestätigt ihn mit Enter. Der Befehl steht danach im Chatverlauf. Ein Rechtsklick auf einen Listeneintrag öffnet die Bearbeitung oder Löschbestätigung.

| Element | Linksklick | Weitere Funktionen |
| --- | --- | --- |
| Spawn | `/spawn` | |
| Homes | `/home Name` | **+** setzt ein Home am Standort mit `/sethome Name`. Rechtsklick und Bestätigung senden `/delhome Name`. |
| Warps | `/warp Name` | Rechtsklick ändert den lokalen Anzeigenamen. |
| Rucksack | `/pv` | |
| Enderchest | `/ec` | |
| Filter an/aus | `/invfilter toggle` | |
| Inventarfilter | `/invfilter Select-Slot 1` bis `9` | Rechtsklick ändert den lokalen Anzeigenamen. Filterregeln werden über die Serverbefehle verwaltet. |
| Angenomme Quests | `/quests tagebuch` | |
| Autotool | `/autotool` | |
| Fehler melden | Neues GitHub-Ticket | Du entscheidest, welche Angaben du abschickst. |
| GitHub-Logo | GitHub Sponsors | Spenden gehen an den Mod-Ersteller Krynlis. BlocksTal erhält keine Spende über diesen Button. |

Scrolle mit dem Mausrad über der jeweiligen Liste oder ziehe den Scrollbalken. Beim Bearbeiten übernimmt **Enter** die Eingabe, **Esc** bricht ab. Ein leerer Anzeigename stellt den Standard wieder her. Löschen und Überschreiben bereits bekannter Homes brauchen eine Bestätigung per Klick. Lege einen Gegenstand am Mauszeiger vor dem Benutzen der Makros ab.

## Aktualisierung und Einstellungen

- **Homes** werden beim Öffnen über die Tab-Vervollständigung von `/home ` abgefragt. Für eine manuelle Aktualisierung kannst du `/homes` oder die Pfeile neben **Homes** verwenden. Der Chat-Import erkennt unter anderem Listen wie `Homes: Basis, Mine` und anklickbare Home-Befehle.
- **Warps** werden nach `/warps` aus der deutschen Serverausgabe gelesen. Die Mod liest die Anzahl der Seiten und ruft fehlende Seiten nacheinander ab. Stimmen die Anzahl der Namen und die angekündigte Gesamtzahl nicht überein, bleibt die letzte vollständige Liste erhalten. Warps werden mit ihren ursprünglichen Namen gesendet.
- Unter **Mod Menu → b2_Inventarmakros → Einstellungen** kannst du die Mod, Tab-Abfrage, automatische Folgeseiten und Hinweise umschalten. Unter **Filter** und **Warps** änderst du die Anzeigenamen. Mit **Speichern** übernimmst du die Änderungen.
- Namen, Einstellungen und die zuletzt geladenen Listen liegen pro Minecraft-Profil lokal unter `config/inventarmakros/<UUID>.json`. Der Server ist fest auf `BlocksTal.de` mit Standardport beschränkt.

### Schriften

![Einstellungen mit Schriftwahl und Größenregler](docs/Einstellungen.png)

Klicke unter **Allgemein** auf **Schriftart**, um die verfügbaren Schriften durchzuschalten. Der Regler **Textgröße** ändert Schrift und Zeilenhöhe der drei Listen von 50 bis 150 %. Bei 50 % passen etwa doppelt so viele Homes und Warps in dieselbe Fläche. Ziehe am Regler oder verwende das Mausrad. Nach dem Anklicken funktionieren auch die Pfeiltasten.

- **Texturpaket** verwendet die aktive Minecraft-Schrift und ist voreingestellt.
- **Arial Black** wird bei lokaler Verfügbarkeit angeboten. Die Mod liest die installierte Datei unter Windows aus dem Schriftordner. Alternativ kann eine eigene Kopie unter `config/inventarmakros/ariblk.ttf` liegen.
- **[Archivo Black](https://fonts.google.com/specimen/Archivo+Black)** wird einmalig per HTTPS von `fonts.gstatic.com` abgerufen. Dabei sieht Google die IP-Adresse. Die Mod sendet keine Minecraft- oder Serverdaten mit. Nach Prüfung von Dateigröße und SHA-256 verwendet die Mod die lokale Kopie `config/inventarmakros/ArchivoBlack-Regular.ttf`. Ohne gültige Kopie wird der Download beim nächsten Start erneut versucht. Für den Offline-Betrieb lege vor dem Start eine leere Datei namens `config/inventarmakros/kein-font-download` an. [Schriftlizenz](src/main/resources/OFL-ArchivoBlack.txt)

Die Schriftwahl ist auf die Mod beschränkt. Das [GitHub-Symbol](https://brand.github.com/foundations/logo) öffnet nach Bestätigung das Sponsorenprofil von Krynlis.

## Selbst bauen

Mit JDK 25 im Projektordner unter Windows `./gradlew.bat build`, unter Linux oder macOS `./gradlew build` ausführen. Der Build prüft Maustasten, Befehle, Zeilenhöhen, Listenausgaben, Serverabgrenzung und Speicherung. Die spielbare Datei liegt danach in `build/libs/b2_Inventarmakros-1.1.0+mc26.3.jar`.
