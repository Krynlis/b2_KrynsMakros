# Kryn´s Makros zum ersten Mal installieren

**Windows · Offizieller Minecraft Launcher · Minecraft Java Edition 26.3**

Am Ende öffnest du auf **BlocksTal.de** mit **E** dein Inventar und siehst links den Chat und rechts deine Homes und Warps. Du brauchst keine Erfahrung mit Mods. Je nach Sprache und Launcher-Version können die Bezeichnungen leicht abweichen.

**Du hast Kryn´s Makros schon installiert?** Dann reicht das [Update](#update). Wer bereits mit Fabric für 26.3 spielt, kann direkt [die Mods herunterladen](#3-die-mods-herunterladen).

## 1. Minecraft 26.3 einmal starten

1. Installiere bei Bedarf den [Minecraft Launcher für Windows](https://www.minecraft.net/de-de/download) und melde dich mit dem Microsoft-Konto an, mit dem du Minecraft spielst.
2. Wähle links **Minecraft: Java Edition**. Die Mod funktioniert nur mit der Java Edition. Wenn du bereits Version **26.3** gestartet hast, beende Minecraft und den Launcher und gehe zu Schritt 2.
3. Klicke oben auf **Installationen** und dann auf **Neue Installation**. Eine Installation ist ein Startprofil für eine bestimmte Spielversion.
4. Gib dem Profil einen Namen, etwa `Minecraft 26.3`. Öffne **Version**, wähle **release 26.3** und klicke auf **Erstellen**.
5. Wechsle zu **Spielen**. Wähle unten links dein eben erstelltes Profil und klicke auf **Spielen**. Warte, bis das Hauptmenü erscheint. Du brauchst keine Welt zu öffnen.
6. Beende Minecraft und schließe auch den Launcher vollständig.

## 2. Fabric installieren

**Fabric Loader** lädt deine Mods beim Spielstart. Der Installer legt dafür ein zweites Startprofil an. Deine normale Installation kannst du weiter benutzen.

1. Öffne den [offiziellen Fabric-Installer](https://fabricmc.net/use/installer/) und klicke auf **Download for Windows**. Du erhältst eine Datei mit der Endung `.exe`. Mit dem offiziellen Launcher ist normalerweise keine separate Java-Installation nötig. [Hinweise von Fabric zu Java](https://docs.fabricmc.net/players/installing-java/windows)
2. Öffne im Windows-Explorer den Ordner **Downloads**. Starte die heruntergeladene Datei `fabric-installer-….exe` per Doppelklick.
3. Bleibe im Reiter **Client**. Wähle bei **Minecraft Version** genau **26.3**. Bei **Loader Version** brauchst du mindestens **0.20.1**.
4. Behalte das voreingestellte Verzeichnis bei, wenn du Minecraft bisher ganz normal über den Launcher startest. Setze den Haken bei **Create Profile** bzw. **Profil erstellen**.
5. Klicke auf **Install** bzw. **Installieren**. Warte auf die Erfolgsmeldung, bestätige mit **OK** und schließe den Installer.

[Zur offiziellen Installationsanleitung von Fabric.](https://docs.fabricmc.net/players/installing-fabric/windows)

## 3. Die Mods herunterladen

Die **Fabric API** ist eine Bibliothek, die Kryn´s Makros zum Starten braucht. Sie wird zusätzlich zum Loader installiert. Mit **Mod Menu** erreichst du die Einstellungen auch im Hauptmenü. Direkt im Inventar kannst du sie über das Zahnrad öffnen. Für den ersten Start empfehlen wir alle drei Dateien.

| Was du anklickst | Welche Datei in Downloads liegen sollte |
| --- | --- |
| [Fabric API für 26.3](https://modrinth.com/mod/fabric-api/version/0.170.0%2B26.3) → **Download** | `fabric-api-0.170.0+26.3.jar` |
| [Kryn´s Makros direkt herunterladen](https://github.com/Krynlis/b2_KrynsMakros/releases/download/v2.1.2/b2_KrynsMakros-2.1.2%2Bmc26.3.jar) | `b2_KrynsMakros-2.1.2+mc26.3.jar` |
| [Mod Menu 21.0.3](https://modrinth.com/mod/modmenu/version/21.0.3) → **Download** | `modmenu-21.0.3.jar` (optional) |

Wähle auf Modrinth den Download der einzelnen **JAR-Datei**. Falls du über die [GitHub-Veröffentlichung](https://github.com/Krynlis/b2_KrynsMakros/releases/latest) kommst, lade unter **Assets** nur `b2_KrynsMakros-2.1.2+mc26.3.jar` herunter. Die **Source code**-Archive enthalten den Quellcode für Entwickler.

**Die JAR-Dateien bleiben geschlossen.** Auch wenn Windows ein Archivsymbol anzeigt, kannst du sie unverändert kopieren.

## 4. Den Ordner mods öffnen und die Dateien hineinkopieren

1. Drücke die **Windows-Taste und R** gleichzeitig. Das kleine Fenster **Ausführen** öffnet sich.
2. Kopiere `%APPDATA%\.minecraft` einschließlich der beiden Prozentzeichen in das Feld und drücke **Enter**.
3. Öffne den Ordner `mods`. Fehlt er, klicke mit der rechten Maustaste auf eine freie Stelle und wähle **Neu → Ordner**. Nenne ihn `mods` und öffne ihn.
4. Öffne mit **Windows-Taste + E** ein weiteres Explorer-Fenster und gehe zu **Downloads**. Halte **Strg** gedrückt und klicke nacheinander auf die JAR-Dateien aus Schritt 3.
5. Drücke **Strg + C**. Wechsle zurück in den geöffneten Ordner `mods` und drücke **Strg + V**. Die Dateien liegen direkt in diesem Ordner. Der Fabric-Installer bleibt in **Downloads**.

**Eigenes Spielverzeichnis?** Öffne im Launcher **Installationen** und klicke neben deinem Fabric-Profil auf das Ordnersymbol. Verwende den Ordner `mods` in diesem Spielverzeichnis. [So erklärt Fabric den Mods-Ordner.](https://docs.fabricmc.net/players/installing-mods)

**Hinweis zum ersten Start** — Die Mod verwendet lokal installiertes Arial und lädt zusätzlich die optionale Schrift Archivo Black von Google. Wenn du diesen Abruf vermeiden möchtest, findest du [hier die Offline-Option](../README.md#schriften).

## 5. Mit Fabric starten

1. Öffne den Launcher erneut. Wähle **Minecraft: Java Edition → Spielen**.
2. Öffne unten links neben dem großen grünen Spielen-Knopf die Liste. Wähle das Profil, dessen Name **fabric-loader** und **26.3** enthält. Die Loader-Version dazwischen kann höher als 0.20.1 sein.
3. Klicke auf **Spielen**. Beim ersten Start kann der Launcher einen Hinweis zu einer modifizierten Installation anzeigen. Prüfe, ob du das richtige Profil gewählt hast.
4. Wenn du Mod Menu mitinstalliert hast, öffne im Hauptmenü **Mods**. Suche nach **Kryn**. Am blauen IcePhoenix-Logo erkennst du **Kryn´s Makros**.

## 6. Die Makros auf BlocksTal.de ausprobieren

1. Gehe im Hauptmenü auf **Mehrspieler → Server hinzufügen**. Gib als Namen etwa `BlocksTal` und als Serveradresse genau `BlocksTal.de` ein. Klicke auf **Fertig**. Falls du den Server schon gespeichert hast, kannst du ihn direkt auswählen.
2. Verbinde dich mit dem Server. Beim [Startabgleich](../README.md#startabgleich-und-sidebar) lädt die Mod Homes und Warps automatisch. Du kannst die Liste jederzeit mit den Pfeilen neben **Warps** aktualisieren.
3. Öffne mit **E** dein Spielerinventar. Falls das Rezeptbuch offen ist, schließe es über sein Buchsymbol. Deine Homes lädt die Mod über die Tab-Vervollständigung. Fehlt ein Home, probiere im Chat `/homes`.
4. Fahre zum Testen mit der Maus über **Farmwelt**. Bei aktivierten Hinweisen siehst du unten `/warp farm`. **Linksklick führt den Befehl sofort aus.** Du kannst die Anzeige so auch prüfen, ohne dich zu teleportieren.
5. Drücke im Inventar **Tab** oder **T** und tippe ein paar Wörter. Auch beim Tippen von **E** bleibt das Inventar offen. **Enter** oder **Senden** schickt die Nachricht ab. Zum Ausprobieren ohne Senden drückst du einmal **Esc** und danach noch einmal **Esc**, um das Inventar zu schließen.

Die [Inventarvorschau](Blockstal-Inventar-Baumix-e9a85808.png) zeigt den markierten fünften Hotbar-Slot. Seit Version 1.9.0 findest du **Baumix** direkt unter **Magnet**, **Autotool** und **Filter**. Diese drei Schalter und MultiBreak zeigen **An** oder **Aus**, sobald die Sidebar den Zustand übermittelt hat. Bis dahin steht dort ein Strich.

**Rucksack** und **Enderchest** stehen zusammen. **Angenommene Quests** hat eine eigene Zeile zwischen zwei Trennlinien. Darunter stehen **Werkbank** (`/wb`), **Stonecutter** (`/sc`) und **Smithingtable** (`/st`). Bei wenig Platz stehen die Schalter und Werkstationen links über dem Chat, Rucksack und Enderchest oben mittig.

**Das Aussehen ändern**

Die **Palette** findest du unten rechts direkt links vom GitHub-Logo. Klicke darauf. Wähle ein Theme, etwa **IcePhoenix** oder **Graustufen**. Klicke auf **Übernehmen**, wenn dir die Vorschau gefällt. Mit **Esc** kannst du abbrechen.

**Den Baumix ausprobieren**

Klicke im Spielerinventar mit der mittleren Maustaste auf einen freien Hotbar-Slot. Öffne mit **Rechtsklick auf Baumix** die Einstellungen. Du kannst die Blöcke immer auf Deutsch und Englisch suchen, zum Beispiel mit `Bruchstein` oder `cobblestone`. Wähle deine Blöcke und ziehe die Schieberegler auf die gewünschten Anteile. Mit **Rest** verteilst du die übrigen Prozente automatisch. Klicke auf **Speichern** und gib deiner ersten Mischung einen Namen. Klicke dann mit links auf **Baumix**, um ihn einzuschalten.

Über **Mischungen → + Neu** legst du weitere Mischungen an. Mit **Umschalt + Rechtsklick auf Baumix** wechselst du zwischen ihnen. Die [Anleitung mit Beispiel](../README.md#baumix) zeigt, wie du einen Weg aus Kies, Stein, Bruchstein und Andesit baust.

**Den Inventarchat ausprobieren**

1. Öffne dein Inventar und klicke unten links ins Chatfeld. Tippe ein paar Wörter. Mit **↑** holst du die letzte gesendete Nachricht oder den letzten Befehl. Mit **↓** kommst du zurück zu deinem Entwurf.
2. Leere die Eingabe, tippe `/home` und danach ein Leerzeichen. Falls sich keine Liste öffnet, drücke **Tab**. Die Vorschläge kommen vom Server.
3. Wähle ein Home mit **↑** oder **↓** und übernimm es mit **Tab**. Weiteres Drücken von **Tab** wechselt zum nächsten Vorschlag, **Umschalt + Tab** zum vorherigen. Mit **Esc** kannst du den Test ohne Teleport beenden.

**Im Amboss** klickst du zum Chatten unten links in das Eingabefeld. So kannst du beim Umbenennen alle Tasten wie gewohnt nutzen. [Mehr zur Bedienung des Chats](../README.md#inventarchat)

## 7. Inventare und Spielanzeigen auswählen

1. Öffne **Mods → Kryn´s Makros** und klicke auf das Zahnrad. Wechsle zu **Inventare**.
2. Klicke die gewünschten Einträge an. Für eine Kupfertruhe und eine Doppelkupfertruhe gibt es zwei Schalter. **Fass (Barrel)** und **Werkbank** findest du ebenfalls auf der ersten Seite. Bei der ersten Installation ist nur **Spielerinventar** an.
3. Blättere mit dem Mausrad oder den Pfeilen zu weiteren Inventaren. **Alle an** und **Alle aus** ändern die Auswahl auf allen fünf Seiten.
4. Möchtest du Hotbar und Herzen im Inventar weiterhin sehen, stelle **Spiel-HUD ausblenden (F1)** auf **Aus**. Die Mod merkt sich die Einstellung, ohne deine F1-Taste umzuschalten.
5. Klicke **Speichern**. Öffne auf BlocksTal.de eine der ausgewählten Kisten. In der Werkbank und im Spielerinventar muss das Rezeptbuch geschlossen sein, damit die Makros angezeigt werden.

[Welche Inventare stehen auf welcher Seite?](../README.md#inventare)

## 8. Schrift und Listen einrichten

Klicke im Inventar unten rechts auf das **Zahnrad links neben der Farbpalette**. Alternativ findest du die Einstellungen über **Mods → Kryn´s Makros**. Unter **Allgemein** kannst du mit einem Klick auf **Schriftart** die verfügbare Schrift wechseln. Mit **Listenschrift** stellst du die Größe für Homes, Warps und Filter ein. **Chatschrift** ändert die Textgröße im Inventarchat. Mit **Chatzeilen** stellst du die Höhe unabhängig davon auf 1 bis 50 Zeilen ein. Mit **Deckkraft** stellst du die Transparenz des Hintergrunds ein. Klicke auf **Speichern**.

- **Umbenennen** — Klicke im Inventar mit rechts auf einen Warp oder Filter. Gib deinen Anzeigenamen ein und bestätige mit **Enter**. Ein Rechtsklick auf ein Home öffnet die Löschbestätigung.
- **Sortieren** — Drücke auf einem Listeneintrag das Mausrad herunter und halte es gedrückt. Ziehe den Eintrag an die neue Position in derselben Liste und lasse los. Die Linie zeigt die Zielposition. Am oberen und unteren Rand scrollt die Liste beim Ziehen weiter. Mit **Esc** brichst du ab.
- **mcMMO** — Im Reiter **mcMMO** schaltest du Level, Abklingzeiten und automatische Abfragen einzeln ein oder aus. Unter **XP-Balken** blendest du den Fortschritt zum nächsten Level ein. Wähle die Reihenfolge nach Level oder Name, jeweils auf- oder absteigend. Stelle **HUD-Größe** und **HUD-Deckkraft** mit den beiden Reglern ein. Klicke auf **Position ändern**, ziehe das HUD mit der linken Maustaste an die gewünschte Stelle und wähle **Übernehmen**. Deaktiviere **Sidebar lokal ausblenden**, wenn du auch die originale Serveranzeige sehen möchtest. Klicke auf **Speichern** und schließe das Inventar. Mit `/mcstats` und `/mccooldown` kannst du die Anzeige manuell aktualisieren.
- **Zurücksetzen** — Öffne in den Einstellungen **Sortierung**, wähle bei der gewünschten Liste **Zurücksetzen** und klicke auf **Speichern**. Deine Anzeigenamen und die anderen Listen bleiben erhalten.

In Version 2.0 öffnest du oben im Inventar die [Übersicht mit 16 Werkzeugen](Version-2.md). Unter **Anpassen → HUD & Profile** kannst du deine Spielanzeigen einrichten.

## Update

Ab 2.0 erscheint bei einem passenden Update ein Fenster in der Mitte des Hauptmenüs. Ab 2.0.1 siehst du dort auch die Änderungen von GitHub und kannst sie mit dem Mausrad durchgehen. **Auf GitHub öffnen** führt nach Bestätigung zum Download. **Diese Version überspringen** blendet diese eine Version dauerhaft aus. **Schließen** verschiebt die Erinnerung bis zum nächsten Spielstart. Über **Mods → Kryn´s Makros → Einstellungen → Updates** kannst du die Prüfung ausschalten.

1. Beende Minecraft und öffne den Ordner `mods` wie in Schritt 4.
2. Verschiebe die bisherige JAR von Kryn´s Makros aus diesem Ordner, beispielsweise in einen Sicherungsordner. Es darf nur eine Version dieser Mod in `mods` sein.
3. Lege die [neue JAR](https://github.com/Krynlis/b2_KrynsMakros/releases/download/v2.1.2/b2_KrynsMakros-2.1.2%2Bmc26.3.jar) hinein. **Behalte den Ordner `config/inventarmakros`**. Er enthält deine Einstellungen und Anzeigenamen.
4. Starte mit dem Fabric-Profil für 26.3. Bereits passende Versionen von Fabric API und Mod Menu kannst du weiterverwenden.

## Wenn etwas nicht klappt

| Problem | Das kannst du prüfen |
| --- | --- |
| Das Fabric-Profil fehlt. | Sieh unter **Installationen** nach, ob modifizierte Profile eingeblendet sind. Schließe den Launcher ganz und wiederhole Schritt 2 mit **Create Profile**. |
| Minecraft meldet „Incompatible mods“. | Vergleiche die Versionen mit Schritt 3. Prüfe besonders, ob die Fabric API fehlt, doppelte Dateien vorliegen oder eine Mod für eine andere Minecraft-Version dabei ist. |
| Der Knopf **Mods** fehlt. | Prüfe, ob du das Fabric-Profil gestartet hast und die Mod-Menu-JAR im richtigen Spielverzeichnis liegt. Starte Minecraft nach jeder Änderung neu. |
| Das Inventar zeigt keine Makros. | Verbinde dich über `BlocksTal.de` und schließe das Rezeptbuch. Prüfe unter **Allgemein**, ob die Mod aktiv ist, und unter **Inventare**, ob der passende Typ auf **An** steht. Für allgemeine Servermenüs findest du auf Seite 5 Schalter nach Zeilenzahl. |
| Die Listen überdecken das Inventar. | Verkleinere in den Grafikeinstellungen die GUI-Skalierung von Minecraft. |
| Ich sehe keinen Chat. | Prüfe die Chat-Sichtbarkeit in Minecraft und ob du das HUD selbst mit **F1** ausgeblendet hast. |
| Warps oder Homes fehlen. | Gib `/warps` bzw. `/homes` ein. Warte auf die Antwort und prüfe unter **Allgemein**, ob das Abrufen aller Warp-Seiten aktiviert ist. |

Falls du weiter Hilfe brauchst, [melde den Fehler auf GitHub](https://github.com/Krynlis/b2_KrynsMakros/issues/new). Nenne die verwendeten Versionen, was du angeklickt hast und was passiert ist. Entferne persönliche Daten aus Screenshots und Logauszügen.

[Zurück zur Übersicht und zu allen Befehlen](../README.md#bedienung)
