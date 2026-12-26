# Kryn´s Makros bedienen

[Zurück zur Übersicht und zum Download](../README.md) · [Installation](Installation.md) · [Werkzeuge](Version-2.md) · [Serverregeln](../README.md#funktionen-und-serverregeln)

Die Makros sind auf **BlocksTal.de** in allen 55 [Inventararten](#inventare) voreingestellt. Auf anderen Servern und im Einzelspieler bleiben sie aus.

Links kannst du [im Inventar chatten](#inventarchat). Rechts sendest du per Klick einen Befehl, ohne das Inventar zu schließen. Mit dem [Baumix](#baumix) verteilst du beim Bauen verschiedene Blockarten nach deinen eigenen Prozentangaben.

## Übersicht

Öffne im Inventar oben mittig die **[Übersicht](Version-2.md)**. Dort findest du 16 Werkzeuge in vier Gruppen. Plane zum Beispiel einen Weg, übernimm die fehlenden Blöcke in die Einkaufsliste und suche direkt nach Shops. Mit einem Rechtsklick auf **Übersicht** wechselst du zu den HUD-Profilen.

### Einführung und Wetter

- **Inventar → Übersicht → Einführung** startet die Tour. Mit den Pfeiltasten wechselst du zwischen den Schritten. Mit **Esc** beendest du die Tour. Die markierten Buttons lösen währenddessen keine Befehle aus.
- **Zahnrad → Allgemein → Regen & Schnee** ändert die Größe von Flocken und Tropfen in 5-%-Schritten. Ganz links blendest du sie aus, ganz rechts siehst du die Originalgröße deines Ressourcenpakets. Klicke anschließend auf **Speichern**. Wettergeräusche und Serverwetter bleiben unverändert.

### Update im Hauptmenü

Bei einer neueren stabilen Version mit passender JAR erscheint der Hinweis mittig im Minecraft-Hauptmenü. Unter **Änderungen** liest du ab Version 2.0.1 direkt die Stichpunkte des GitHub-Releases. Bei längeren Listen kannst du das Mausrad nutzen, den Scrollbalken ziehen oder mit **Bild ↑** und **Bild ↓** blättern. **Pos1** und **Ende** springen an den Anfang und ans Ende. Die drei Aktionen bleiben sichtbar.

| Auswahl | Was passiert? |
| --- | --- |
| **Auf GitHub öffnen** | Minecraft fragt dich, ob es die Release-Seite im Browser öffnen darf. Du entscheidest selbst über Download und Installation. |
| **Diese Version überspringen** | Dieses Minecraft-Profil erhält für diese Version keine Erinnerung mehr. Die nächste passende Version wird wieder angezeigt. |
| **Schließen** oder **Esc** | Beim nächsten Minecraft-Start erscheint die Erinnerung erneut, solange das Update verfügbar ist. |

Unter **Mods → Kryn´s Makros → Einstellungen → Updates** kannst du die Prüfung abschalten. Die Mod ruft im Hauptmenü im Hintergrund die [öffentlichen Release-Daten](https://api.github.com/repos/Krynlis/b2_KrynsMakros/releases/latest) ab. Dabei sieht GitHub die IP-Adresse und die Kennung `KrynsMakros-Update`. Der Versionsvergleich findet lokal statt. Spielername, UUID und Spielstände werden dafür nicht übertragen.

## Installation

Noch nie eine Mod installiert? Die **[Windows-Anleitung](Installation.md)** begleitet dich vom ersten Start des Launchers bis zum Test auf BlocksTal.de.

| Download für Minecraft Java 26.3 | Wofür brauche ich das? |
| --- | --- |
| [Minecraft Launcher](https://www.minecraft.net/de-de/download) | Starte die Java Edition in Version **26.3**. |
| [Fabric Installer](https://fabricmc.net/use/installer/) | Installiere **Fabric Loader ab 0.20.1** für Minecraft **26.3** im Reiter **Client**. |
| [Fabric API 0.170.0+26.3](https://modrinth.com/mod/fabric-api/version/0.170.0%2B26.3) | Erforderliche Bibliothek. Lege die JAR in den Ordner `mods`. |
| [Kryn´s Makros herunterladen](../README.md) | Lege `b2_KrynsMakros-<Version>+mc26.3.jar` in `mods`. Ersetze beim Update die bisherige Mod-JAR. Deine Einstellungen bleiben erhalten. |
| [Mod Menu 21.0.3](https://modrinth.com/mod/modmenu/version/21.0.3) | **Optional.** Lege die JAR in `mods`, um die Einstellungen auch über **Mods → Kryn´s Makros → Einstellungen** zu öffnen. Im Inventar genügt das Zahnrad. |

Der [offizielle Launcher bringt Java mit](https://docs.fabricmc.net/players/installing-java/windows). Falls dein Launcher eine eigene Java-Installation verlangt, verwende [Java 25](https://adoptium.net/temurin/releases/?version=25).

Unter Windows liegt der Standardordner bei `%APPDATA%\.minecraft\mods`. Bei einem eigenen Spielverzeichnis verwende den dortigen Ordner `mods`. Starte das Fabric-Profil für 26.3, verbinde dich mit `BlocksTal.de` und öffne das Spielerinventar bei geschlossenem Rezeptbuch. Die Mod lädt die Warps nach dem Beitritt. Mit den Pfeilen neben **Warps** kannst du sie erneut abrufen.

Beim ersten Start wird die optionale Schrift Archivo Black von Google geladen. Hinweise zur lokalen Speicherung und zum Offline-Betrieb stehen unter [Schriften](#schriften).

## Einstellungen im Inventar

Klicke unten rechts auf das **Zahnrad links neben der Farbpalette**. Hier findest du die gleichen Einstellungen wie in Mod Menu, inklusive HUD-Editor. **Speichern** übernimmt die Änderungen direkt im geöffneten Inventar. **Abbrechen** oder **Esc** im Hauptdialog verwirft den Entwurf. Lege vor dem Öffnen einen Gegenstand am Mauszeiger ab.

Das Zahnrad gehört zur Makroleiste. Falls du die Leiste überall deaktivierst, kannst du sie in Mod Menu wieder einschalten.

## Animationen

Unter **Einstellungen → Allgemein → Animationen** schaltest du die Übergänge für Schaltflächen, Listen, Schalter und Fortschrittsbalken ein oder aus. Die Klickflächen bleiben an ihrem Platz. Die Werte und laufende Countdown-Anzeigen aktualisieren sich sofort.

Beim Einblenden füllen sich die Fortschrittsbalken von links nach rechts bis zum aktuellen Wert. Bei weiteren Fortschritten wachsen sie von dort aus weiter. Das gilt auch für den Startabgleich und die Einführungstour. Bei Abklingzeiten schrumpft der Balken anschließend mit der Restzeit.

## Phoenix in der Tab-Liste

Beim ersten Start fragt dich die Mod im Hauptmenü, ob du den blauen Phoenix möchtest. Hast du ihn schon in einer früheren Version aktiviert, bleibt er eingeschaltet. **Ja, Phoenix aktivieren** und **Nein, danke** speichern die Wahl für dein Minecraft-Profil. Mit **Esc** verschiebst du die Entscheidung bis zum nächsten Spielstart. Der [Link zu den Nutzungsbedingungen und zum Datenschutz](Nutzungsbedingungen.md) speichert keine Entscheidung.

Ändere deine Wahl über **Inventar → Zahnrad → Phoenix → Speichern** oder **Mod Menu → Kryn´s Makros → Einstellungen → Phoenix**. Der Schnellschalter unter **Übersicht → Chat & Hinweise** bleibt verfügbar. Nur Teilnehmer sehen ihren eigenen Phoenix und die anderen gemeldeten Teilnehmer auf BlocksTal. Das Logo bleibt bei jedem Theme blau. Bei zu schmalen Spalten entfällt das Symbol, damit die Namen lesbar bleiben.

Die Erkennung nutzt den HTTPS-Dienst unter `server.blame-two.de/kryns-makros/v1`. Der Server sieht deine IP-Adresse. Die Mod überträgt eine täglich wechselnde Kennung aus deiner Minecraft-UUID und eine zufällige Sitzungskennung. Wer deine UUID kennt, kann die Tageskennung zuordnen. Namen, Chat, Inventar und fremde UUIDs bleiben lokal. Die Mod vergleicht die Liste der gemeldeten Kennungen auf deinem Rechner. Das Symbol beruht auf einer freiwilligen Meldung und ist kein Identitätsnachweis.

Beim Verbinden oder Einschalten meldet sich die Mod einmal. Sie erneuert die Meldung nach acht Minuten. Beim Anzeigen der Tab-Liste aktualisiert sie frühestens nach einer Minute. Beim Ausschalten oder Verlassen versucht die Mod, ihre Sitzung sofort zu löschen. Die Kennung verfällt spätestens nach zwölf Minuten ohne Erneuerung. Veraltete Einträge werden beim nächsten Abruf aus dem Arbeitsspeicher entfernt. Bei einem Ausfall funktioniert die restliche Mod weiter.

## Startabgleich und Sidebar

Beim Beitritt zeigt ein Fortschrittsbalken den aktuellen Schritt, die Zahl der erledigten Abfragen und den Fortschritt in Prozent. Du kannst direkt losspielen. Die Mod liest die Sidebar und fragt zeitversetzt Homes, mcMMO-Level, Abklingzeiten und alle Warp-Seiten ab. Das [Questtagebuch](#quest-hud) wartet auf Bewegung. Fehlen Guthaben oder Flugzeit, versucht sie jeweils einmal `/bal` oder `/tempfly bal`. Bei fehlenden Antworten zeigt sie kurz **Offen**.

Die Mod wertet erkannte Serverantworten aus und blendet sie anschließend im Minecraft- und Inventarchat lokal aus. Das gilt auch für passende Bestätigungen nach einem Klick auf einen Button oder Schalter. Spielerchat, Fehler und unbekannte Meldungen bleiben sichtbar.

- Links neben der Hotbar zeigt **Jobs** die Level und XP-Balken von **Miner** und **Woodcutter**, sobald die Sidebar sie liefert. Darüber erscheinen **Geld**, **Job-XP** und **Punkte** der letzten Auszahlung für 3,5 Sekunden. Schaltest du „Jobs“ im HUD-Editor aus, bleiben diese Meldungen über der Hotbar.
- Unten rechts zeigt **Server** die **Ingamezeit** im 24-Stunden-Format. Unter der ersten Trennlinie stehen **Spielzeit** und **Mietdauer Shop**, darunter **Flugzeit** und **Guthaben**. Die Uhr nutzt die Weltzeit aus Minecraft. In Dimensionen ohne eigene Uhr gilt die Zeit der Oberwelt.
- Per Rechtsklick auf **Übersicht** öffnest du den HUD-Editor. Dort kannst du unter **Server** den gesamten Block verschieben, skalieren oder ausblenden. Alle HUD-Elemente starten bei 70 % Größe und 50 % Deckkraft. Quests sitzen oben links, mcMMO oben rechts und die Serverdaten unten rechts. Eigene Einstellungen bleiben beim Update erhalten.
- **Einstellungen → mcMMO → Sidebar lokal ausblenden** ist ab 2.0.6 auch beim Update standardmäßig aktiv. Lass die Sidebar auf dem Server eingeschaltet. Die Mod liest alle regulären Einträge des aktiven Scoreboards, auch außerhalb des sichtbaren Ausschnitts. Bei wechselnden Zeilen wartet sie, bis der Server die Werte überträgt. MultiBreak, Magnet, Filter und AutoTool übernehmen ihren Status direkt aus der Sidebar. Dafür sendet die Mod keine Befehle. Auch die Flugzeit erscheint am Button. Beim Aktivieren von Fliegen fragt die Mod den sekundengenauen Stand ab.
- **Startabgleich** im selben Reiter schaltet die Fortschrittsanzeige und die zusätzlichen Abfragen für Homes, Warps, Flugzeit und Guthaben aus oder ein. Die bisherigen Einstellungen für Homes, Warp-Seiten und mcMMO gelten weiterhin. Das Tagebuch und die laufende Auswertung der Sidebar funktionieren unabhängig davon.

## Quest-HUD

Das Quest-HUD ist ab Version 2.0.2 in allen vier Profilen standardmäßig eingeschaltet. Eine bereits gespeicherte Entscheidung zum Ausblenden bleibt erhalten. Nach dem Beitritt ruft die Mod `/quests tagebuch` erst ab, wenn du dich mit einer Richtungstaste tatsächlich fortbewegst. Das funktioniert auch nach Ende des Startabgleichs. Sie liest alle Seiten des erkannten Questbuchs im Hintergrund und zeigt die aktiven Quests links oben an. Bei leerem Tagebuch bleiben angeheftete Wartezeiten sichtbar.

**Eine Buchseite entspricht einer Quest.** Bei mehreren Zielen siehst du alle Aufgaben in der Reihenfolge des Tagebuchs untereinander. Jede hat einen eigenen Zähler und Fortschrittsbalken. Erledigte Aufgaben behalten ihren vollen Balken, solange sie im Buch stehen. Fehlt ein Zähler, steht dort **Aktiv** und der Balken bleibt leer. Eindeutige Meldungen aus Chat und Aktionsleiste aktualisieren nur das jeweilige Ziel.

Passt die Liste nicht auf den Bildschirm, wechselt das HUD alle zehn Sekunden zur nächsten Seite. Die Aufgaben einer Quest bleiben dabei zusammen.

Die Mod fragt das Tagebuch pro Beitritt höchstens einmal automatisch ab. Öffnest du es vorher selbst, entfällt dieser Abruf. Auch bei einer fehlenden Antwort folgt kein weiterer Befehl.

Sobald der Server die Annahme im Chat bestätigt, erscheint die Quest mit ihren Zielen im HUD. Abgebrochene und abgeschlossene einmalige Quests verschwinden wieder.

Bei wiederholbaren Quests steht die Wartezeit direkt hinter dem Namen, etwa **Der Erzfarmer · 1 Tag**. Nach der Abschlussmeldung ersetzt ein lokaler Countdown die Aufgaben, etwa **Der Erzfarmer · in 03:15:42**. Er läuft auch offline weiter. Bei **Bereit** kannst du die Quest erneut annehmen. Die Zähler starten dann von vorn. Die Mod fragt den Server dafür nicht zusätzlich ab.

Unter **Übersicht → Quests** kannst du den Eintrag lösen oder die Wartezeit in Tagen ändern. Der Wert **0** steht für eine einmalige Quest.

Das HUD übernimmt Fortschritte aus Servermeldungen, auch im Stand. Die Mod blendet eine reine Fortschrittsmeldung nur dann lokal aus, wenn sie den Zähler einer angehefteten Aufgabe im aktivierten Quest-HUD aktualisiert. Bei ausgeblendetem HUD, gelösten Aufgaben oder mehrdeutigen Zielen bleibt die Meldung sichtbar.

Falls eine Aktualisierung fehlt, kannst du das Buch jederzeit selbst aufrufen. Wenn du **Angenommene Quests** anklickst oder `/quests tagebuch` eingibst, öffnet sich das Buch weiterhin zum Durchblättern. Die vollständige [Questliste von BlocksTal](https://www.blockstal.de/plugins-anleitungen/plugin-funktionen-liste-inkl-beschreibungen/quests-liste-und-befehle) enthält auch Aufgaben, die du noch nicht angenommen hast.

- **Übersicht → Quests** blendet einzelne Einträge mit **Lösen** aus. **Anheften** macht sie wieder sichtbar.
- **Übersicht → HUD & Profile → HUD bearbeiten → Quests** ändert Position, Größe, Deckkraft und Sichtbarkeit des gesamten Quest-HUDs.

## mcMMO beim Spielen

Die mcMMO-Liste zeigt unter jedem Skill mit eigenem XP-Fortschritt dauerhaft die zuletzt gemeldeten XP und den Prozentwert. Nur die Hervorhebung wechselt, wenn du eine andere Fertigkeit nutzt. Die Zahlen bleiben auch nach einem Neustart erhalten. Fehlen für das aktuelle Level noch Werte, hält **— XP** den Platz frei. **XP-Balken** schaltet Balken und Zahlen gemeinsam ein oder aus. Oben bleiben Wither, Enderdrache und andere Bossleisten im Minecraft-Design sichtbar.

Standardmäßig siehst du oben rechts deine Skill-Level und darunter alle laufenden Abklingzeiten. Bei einem Aufstieg leuchtet die passende Zeile kurz auf. Das HUD verschwindet im Inventar, in Menüs und bei F1. Die Zeit läuft währenddessen weiter.

Öffne **Mod Menu → Kryn´s Makros → Einstellungen → mcMMO**. Dort kannst du Level und Timer einzeln ein- oder ausschalten. Mit **Sidebar lokal ausblenden** blendest du das komplette Scoreboard lokal aus. Die Mod kann die empfangenen Werte weiterhin lesen.

Mit **HUD-Größe** stellst du die gesamte Anzeige auf 50 bis 150 % ein. **HUD-Deckkraft** regelt den Hintergrund von 20 bis 100 %. Beide Regler haben 5-%-Schritte und eine gemeinsame Vorschau. Die Standardwerte sind 70 % Größe und 50 % Deckkraft. Schrift und Symbole bleiben deckend. Auf kleinen Bildschirmen passt die Mod die Anordnung und bei Bedarf die Größe an, damit alle Werte sichtbar bleiben. Die Einstellungen für Inventar und Chat bleiben unverändert.

**Position ändern** öffnet die Vollbildvorschau. Ziehe Timer und Skill-Liste gemeinsam mit der linken Maustaste an die gewünschte Stelle. Du kannst auch direkt an der kleinen Vorschau ziehen. Die Pfeiltasten verschieben die Anzeige in kleinen Schritten. Klicke auf **Übernehmen** und dann auf **Speichern**. Mit **Abbrechen** oder **Esc** verwirfst du die Positionsänderung.

Die Position bleibt relativ zum verfügbaren Platz gespeichert. Die Vorschau zeigt bei fehlenden Werten Beispiele. Mit **Zurücksetzen → Übernehmen → Speichern** sitzt die Anzeige wieder direkt in der oberen rechten Ecke.

- **XP-Balken** zeigen direkt unter jedem Skill-Namen den Fortschritt zum nächsten Level. Die Mod liest die XP aus der Erfahrungsleiste des Servers, aus `/mcstats` und aus der einzelnen Skill-Sidebar. Sie merkt sich den letzten bekannten Wert für das jeweilige Level. Fehlen XP-Daten, bleibt der Balken ausgeblendet. In Mod Menu kannst du alle Balken gemeinsam ausschalten.
- **Sortierung** lässt sich im selben Reiter wählen. **Level ↑** zeigt kleine Level zuerst, **Level ↓** die höchsten. Bei gleichem Level entscheidet der Name. **Name A–Z** und **Name Z–A** sortieren alphabetisch. Voreingestellt ist **Level ↓**. Mit **Server** wählst du die ursprüngliche Reihenfolge.
- **Level** kommen aus `/mcstats`, der eigenen mcMMO-Statistik und Aufstiegsmeldungen. Die Mod speichert die zuletzt empfangenen Werte je Minecraft-Profil. Der Wert neben **Σ** ist das Gesamtlevel. Job-Level bleiben getrennt.
- **Timer** übernehmen die Zeit aus `/mccooldown` oder der Meldung über der Hotbar. Bei 152 Sekunden erscheint **Baumfäller 2:32**. Unter dem Namen schrumpft ein Balken mit der Restzeit. Wenn du während einer Abklingzeit einloggst, gilt die erste bekannte Restzeit als voller Balken. Solange nur **Aktiv** angezeigt wird, bleibt der Balken verborgen. Timer und Balken verschwinden bei null oder einer Bereitmeldung. **~** kennzeichnet eine Schätzung, wenn der Server nach dem Ende einer Fähigkeit keine Restzeit nennt.
- **Automatische Abfragen** sind voreingestellt. Beim Verbinden fragt die Mod die eingeschalteten Bereiche einmal ab, beim Aktivieren einer Fähigkeit die Abklingzeiten erneut. Du kannst die Automatik abschalten und die beiden Befehle selbst eingeben. Manuelle Antworten bleiben sichtbar, sofern die Sidebar eingeblendet ist.

## Themes und Schrift

Bei der ersten Installation ist **Kontrast** ausgewählt.

Alle Buttons sind gleich hoch und haben im jeweiligen Theme dieselbe Grundfarbe. Eine feine Linie markiert den gewählten Reiter oder Listeneintrag. Die [Stilregeln](Stilregeln.md) beschreiben die Gestaltung der Menüs und des Inventars.

Klicke unten rechts auf die **Palette links neben dem GitHub-Logo**. Wähle eine der **20 Varianten** und sieh dir die Farben direkt am Inventar an. **Übernehmen** speichert deine Wahl für dieses Minecraft-Profil. **Schließen** oder **Esc** stellt die bisherigen Farben wieder her. Auch in **Mod Menu → Kryn´s Makros → Einstellungen** findest du die Palette. Dort klickst du anschließend auf **Speichern**.

Die Symbole übernehmen schon in der Vorschau die Akzentfarbe des gewählten Themes. Wenn du mit der Maus über einen Button fährst, wird sein Symbol heller. **Klassisch** verwendet Mint, **IcePhoenix** Eisblau und **Kontrast** Gelb. In **Graustufen** erkennst du **An** und **Aus** an der Beschriftung und der Stellung des Schalters. Die eingestellte Deckkraft bleibt beim Wechsel erhalten.

Unter **Allgemein → Schriftart** wählst du die Schrift für die gesamte Mod. Inventarchat, Befehlsvorschläge, Eingabefelder, Listen und Menüs verwenden geglättete Buchstaben in Bildschirmauflösung. Der Inventarchat behält Farben und Hervorhebungen bei und bricht die Zeilen passend zur Schrift um. Mit **Rework Chat** gilt die gewählte Schrift auf BlocksTal auch im Spielchat.

## Schalter und Menüs

Rechts oben stehen in der großen Ansicht die fünf Schalter **Magnet**, **Autotool**, **Filter**, **Baumix** und **Fliegen**. Daneben findest du die Reiseziele. Unter der scrollbaren Filterliste stehen **Rucksack und Enderchest** als Paar, **Angenommene Quests** in einer eigenen Zeile zwischen zwei Trennlinien und die drei **Werkstationen** als Gruppe. Auf schmalen Bildschirmen stehen Rucksack und Enderchest oben mittig. Die Schalter, Filter, Quests und Werkstationen wechseln dann nach links über den Chat.

Bei **Magnet**, **Autotool**, **Filter** und **MultiBreak** kommt **An** oder **Aus** ausschließlich aus der Sidebar. Die vier Zustände erscheinen nur im Inventar. Bei **Fliegen** zählt die Bestätigung des Flugmodus, da Restzeit und Flugmodus unterschiedliche Angaben sind. Das funktioniert auch bei selbst eingegebenen Befehlen und bei geschlossenem Inventar. Ein Strich bedeutet, dass der Server seit dem Verbinden noch keinen Status für diese Funktion gemeldet hat. Ein Klick allein ändert die Anzeige nicht. Der **Baumix** zeigt seinen lokalen Zustand und die gewählte Mischung direkt an.

### Fliegen und Flugzeit

Mit **Fliegen** schaltest du den Flugmodus über `/fly` um. Sobald der Server das Einschalten bestätigt, fragt die Mod einmal mit `/tempfly bal` dein Guthaben ab. Das funktioniert auch, wenn du `/fly` selbst im Chat eingibst.

Auf **Flugzeit** siehst du die verbleibenden Stunden, Minuten und Sekunden. Die Mod zählt lokal herunter, solange der Flugmodus eingeschaltet ist, auch bei geschlossenem Inventar. Beim Ausschalten pausiert die Anzeige. Bei `0:00:00` bleibt sie stehen. Der Server entscheidet, wann der Flugmodus endet.

Ein Klick auf **Flugzeit** gleicht die Anzeige jederzeit mit dem Server ab. Beim nächsten Einschalten passiert das automatisch. Beim Verlassen des Servers werden Restzeit und Schalterstatus zurückgesetzt.

### Magnetradius

Ein **Rechtsklick auf Magnet** öffnet den Regler und fragt jedes Mal die Tab-Vorschläge für `/invmag Radius ` ab. Der Regler bietet nur die Zahlen an, die der Server dir vorschlägt. Ist der zuletzt gewählte Radius dabei, ist er vorausgewählt.

Ziehe den Regler, klicke auf eine Zahl oder nutze Mausrad und Pfeiltasten. Erst **Übernehmen** oder **Enter** sendet `/invmagnet radius <Zahl>`. Mit **Schließen** oder **Esc** kannst du abbrechen. Wenn keine Zahlen ankommen, klicke auf **Erneut laden**. Ein Linksklick auf **Magnet** schaltet die Funktion wie gewohnt um.

## Baumix

Baumix ist eine lokale Alternative zu `/hotbarrandomizer`. BlocksTal führt den [HotbarRandomizer im Sideboard](https://www.blockstal.de/plugins-anleitungen/plugin-funktionen-liste-inkl-beschreibungen/sideboard). Mit Baumix legst du die Anteile selbst fest und platzierst jeden Block von Hand.

Für einen Weg mit zufällig gemischten Blöcken brauchst du im Survival-Modus nur einen Hotbar-Slot. Du platzierst jeden Block selbst. Der Baumix legt das nächste Material in denselben Slot.

1. Lege die Baublöcke ins **Hauptinventar**. Öffne dein Spielerinventar und klicke mit der **mittleren Maustaste** auf einen leeren Hotbar-Slot oder auf einen Slot mit einem der Mixblöcke. Der Strich markiert deine Wahl. Dieser Klick ändert nur die Markierung.
2. Öffne mit **Rechtsklick auf Baumix** die Einstellungen. Wähle unter **Vorrat** die Materialien durch Anklicken aus. **Alle** enthält den durchsuchbaren Blockkatalog. Unter **Auswahl** siehst du deine Mischung. Nutze das Mausrad oder die Pfeile zum Blättern.
3. Ziehe den **Schieberegler** eines Blocks oder klicke auf die Leiste. Mit **←** und **→** änderst du den Wert anschließend um je einen Prozentpunkt. Andere feste Anteile bleiben erhalten. Alle Blöcke mit **Rest** teilen den freien Anteil gleichmäßig untereinander auf. Du siehst die neuen Werte sofort.
4. Klicke auf **Speichern** und gib einer neuen Mischung einen Namen, etwa **Wege**. Klicke anschließend mit links auf **Baumix**. Sobald rechts **An** steht, schließe das Inventar und scrolle zum markierten Slot. Baue wie gewohnt. In einem anderen Slot pausiert der Materialwechsel.

### Mischungen speichern und wechseln

Auf dem Schalter steht zum Beispiel **Baumix · Wege**. Das Feld rechts zeigt **An** oder **Aus**. Auch bei ausgeschaltetem Baumix bleibt der Name sichtbar. Lange Namen stehen in der zweiten Zeile. Ist ein Name gekürzt, siehst du ihn mit aktivierten Hinweisen vollständig, wenn du den Mauszeiger über den Schalter bewegst.

**Umschalt + Rechtsklick auf Baumix** öffnet die Schnellauswahl im Inventar. Du kannst auch in den Baumix-Einstellungen oben auf **Mischungen** klicken. Klicke auf **Wege** oder **Mauern**, um die gespeicherten Blöcke und Anteile zu übernehmen. Der Hotbar-Slot bleibt markiert. Schalte den Baumix für die neue Mischung mit Linksklick wieder ein. Liegt dort noch ein Block aus der alten Mischung, der in der neuen fehlt, leere den Slot vorher.

| Aktion | Im Baumix-Menü |
| --- | --- |
| Neue Mischung anlegen | Oben **Mischungen** und dann **+ Neu** anklicken. Blöcke wählen, Anteile einstellen und **Speichern** anklicken. |
| Variante erstellen | Eine Mischung bearbeiten und **Speichern als** anklicken. Einen neuen Namen eingeben. Das Original bleibt erhalten. |
| Mischung bearbeiten | Über **Mischungen** einen Namen auswählen, Anteile ändern und mit **Speichern** übernehmen. |
| Umbenennen oder löschen | In der Liste die Aktion neben dem Namen anklicken. Zum Löschen ist eine Bestätigung nötig. |

Die Mod speichert die Mischungen und die letzte Auswahl lokal pro Minecraft-Profil. Beim ersten Start nach dem Update heißt deine bisherige Mischung **Standard**. Ein Stern markiert ungespeicherte Änderungen. Beim Wechseln oder Schließen kannst du sie speichern oder verwerfen.

### Anteile und Blocksuche

**Feineinstellung** · Klicke für Dezimalwerte auf die Prozentzahl. Komma und Punkt funktionieren beide. Klicke auf **Rest** oder leere das Feld, um den Anteil wieder automatisch berechnen zu lassen. Bei wenig Platz findest du den Regler unter dem Blocknamen.

**Block suchen (DE/EN)** findet in allen drei Tabs deutsche und englische Blocknamen, unabhängig von deiner Spielsprache. `Kies` und `gravel` führen zum selben Block. Du kannst auch `weisse Wolle`, den Namen in deiner Spielsprache oder eine Block-ID wie `minecraft:white_wool` eingeben.

| Beispiel für einen Weg | Eingabe | Chance pro Platzierung |
| --- | --- | --- |
| Kies | 59 | 59 % |
| Stein | 20 | 20 % |
| Bruchstein | Rest | 10,5 % |
| Andesit | Rest | 10,5 % |

Die Prozentwerte sind Wahrscheinlichkeiten. Bei einem kurzen Weg können die tatsächlichen Anzahlen abweichen. Ohne Restblöcke müssen deine Eingaben zusammen 100 % ergeben.

**Vorrat und Schutz der Hotbar**

Die Materialliste hat keine feste Obergrenze. Zum Bauen müssen alle gewählten Sorten gleichzeitig in den 27 Hauptinventarplätzen und dem markierten Slot verfügbar sein. Die anderen acht Hotbar-Slots, Nebenhand, Rüstung und Kisten bleiben unberührt. Besondere Stapel mit eigenen Daten wie umbenannte Blöcke werden übersprungen.

Fehlt eine Sorte, schaltet der Baumix auf **aus** und meldet das fehlende Material oben rechts. Fülle nach und klicke zum Fortsetzen wieder auf den Schalter. Mischung und Markierung bleiben gespeichert. Nach einem Verbindungswechsel oder einer Änderung der Mischung ist der Baumix aus.

## MyPet

Oben links im Inventar rufst du dein Pet mit **Rufen** (`/petcall`) und schickst es mit **Wegschicken** (`/petsa`) zurück. **Status** (`/petinfo`) zeigt seine Daten, **Inventar** (`/petinventory`) öffnet seinen Rucksack. Die dritte Reihe öffnet **Lager** (`/psw`) und **Skilltree** (`/pcst`). Über **Petshop** (`/petshop`) rechts neben der Überschrift öffnest du den Shop direkt. Ein Rechtsklick auf eine Pet-Aktion öffnet das MyPet-Menü. Auf schmalen Bildschirmen findest du den Shop unter **MyPet → Petshop**.

## Rework Chat

Auf BlocksTal steht vor jeder Nachricht die lokale Empfangszeit im 24-Stunden-Format, etwa `[08:04:09]`. Das gilt für den normalen Spielchat, den Inventarchat und den Rework Chat. Bei mehrzeiligen Nachrichten erscheint die Uhrzeit nur in der ersten Zeile.

**Zeitstempel** ist standardmäßig an. Du kannst die Uhrzeit unter **Einstellungen → Allgemein** oder **Inventar → Übersicht → Chat & Hinweise** ausblenden und wieder einblenden. Die Änderung gilt auch für den vorhandenen Verlauf.

Unter **Inventar → Übersicht → Chat & Hinweise → Rework Chat** kannst du den Inventarstil für den Spielchat auf BlocksTal einschalten. Die Option ist standardmäßig aus. Der Inventarchat funktioniert unabhängig davon.

Neue Nachrichten erscheinen unten links für zehn Sekunden. Mit der Chattaste oder **/** öffnest du den Verlauf und die Eingabe. Minecraft steuert weiterhin die Vorschläge für Befehle, Argumente und Spielernamen. Was zur Auswahl steht, hängt von den Serverfreigaben und deinen Rechten ab. Mit **Tab** übernimmst du einen Vorschlag, mit **Enter** oder **Senden** sendest du die Eingabe.

Beide Ansichten teilen sich Schriftart, Chatschriftgröße, Zeilenzahl, Deckkraft und die lokalen Nachrichtenfilter. Mit dem Mausrad scrollst du durch den geöffneten Chat. Halte **Umschalt** für einzelne Zeilen gedrückt.

### Verlauf und Suche

Drücke im geöffneten Chat **Strg + F**, um nach Namen, Text oder eingeblendeten Uhrzeiten zu suchen. Das funktioniert auch im fokussierten Inventarchat. **Enter** springt zum nächsten älteren Treffer, **Umschalt + Enter** zurück. **Esc** schließt die Suche und behält deinen Entwurf.

Beim Verlassen speichert die Mod bis zu 1.024 empfangene Nachrichten einschließlich privater Nachrichten als Klartext mit Uhrzeit. Der Verlauf liegt pro Minecraft-Konto lokal in `config/inventarmakros/<UUID>-blockstal-chat.json`. Zum Löschen kannst du die Datei bei geschlossenem Spiel entfernen. Andere Chatmods können eigene Kopien führen. Alte Links und Klickbefehle bleiben im Archiv inaktiv.

Öffentliche Nachrichten bis 2.048 Zeichen teilt die Mod in Abschnitte von höchstens 256 Zeichen. Sie trennt am letzten passenden Leerzeichen, bei langen Zeichenfolgen an einer Zeichengrenze. Die Teile folgen im Abstand von 300 ms. Befehle einschließlich privater Nachrichten per `/msg` bleiben ungeteilt. Beim Verlassen verwirft die Mod noch ausstehende Teile.

## Inventarchat
Der Chat bleibt unten links lesbar, auch wenn die Mod Hotbar und Herzen ausblendet. Scrolle mit dem Mausrad über den Nachrichten oder nutze bei aktiver Eingabe **Bild ↑** und **Bild ↓**, um ältere Zeilen zu lesen.

*Tippe `/home` und ein Leerzeichen. Wähle mit **↑** oder **↓** ein Ziel und übernimm es mit **Tab**. Erst **Enter** oder **Senden** führt den Befehl aus.*

| Aktion | Bedienung |
| --- | --- |
| Schreiben | Klicke ins Eingabefeld oder drücke **Tab** oder deine eingestellte Chattaste, normalerweise **T**. |
| Gesendete Nachrichten und Befehle | **↑** holt den letzten Eintrag. Mit **↓** gehst du wieder vorwärts bis zu deinem Entwurf. Das funktioniert, solange keine Vorschlagsliste offen ist. |
| Vervollständigen | Beim Schreiben öffnet **Tab** die Vorschläge oder übernimmt die markierte Zeile. Mit **Tab** und **Umschalt + Tab** wechselst du danach vor und zurück. |
| Vorschlag wählen | Bei geöffneter Liste wählst du mit **↑** und **↓** aus. Du kannst einen Eintrag auch direkt anklicken. |
| Senden | Drücke **Enter** oder klicke auf **Senden**. Befehle beginnen mit `/`. |
| Schreiben unterbrechen | **Esc** oder ein Klick außerhalb beendet die Eingabe. Dein Entwurf bleibt in diesem Inventar und wird beim Schließen verworfen. |
| Inventar schließen | Beim Schreiben bleibt die Inventartaste frei für Text. Drücke **Esc** einmal zum Verlassen des Chats und ein zweites Mal zum Schließen des Inventars. |
| Im Amboss schreiben | Klicke ausdrücklich ins Chatfeld. Tab und die Chattaste bleiben dem Amboss überlassen. Nach dem Chatten kannst du den Gegenstand weiter umbenennen. |

Die Mod nutzt den Chatverlauf und die Vervollständigung von Minecraft. Welche Befehle, Argumente und Spielernamen zur Auswahl stehen, hängt vom Server und deinen Berechtigungen ab. Auch wenn automatische Befehlsvorschläge deaktiviert sind, kannst du sie mit **Tab** aufrufen. Deine Chat-Sichtbarkeit und manuelles Ausblenden über F1 gelten weiterhin.

## Effekte, Shulkerkisten und Ladebildschirm

- Aktive Effekte haben im Spiel und im Inventar einen eigenen Bereich mit Symbol, Stufe und Restzeit. Der Balken leert sich von rechts nach links. Beim Beitritt gilt die zuerst gemeldete Restdauer als volle Länge. **∞** steht für einen dauerhaften Effekt.
- Fahre mit der Maus über eine Shulkerkiste, um die 27 Plätze, Stapelgrößen und Gesamtzahl zu sehen. Die Vorschau verwendet die vom Server freigegebenen Inhalte.
- Beim Spielstart und beim Neuladen von Ressourcen siehst du einen dunklen Hintergrund mit gelbem Fortschrittsbalken. Diese Anzeige erscheint schon vor der Serverwahl.

## Inventare

Öffne **Mods → Kryn´s Makros → Einstellungen → Inventare**. Du kannst 55 Optionen einzeln umschalten. Mit dem Mausrad, den Pfeiltasten oder den Pfeilen unten wechselst du zwischen fünf Seiten. **Alle an** und **Alle aus** gelten für alle Seiten. Klicke abschließend auf **Speichern**.

Bei Neuinstallationen ist das Overlay in **allen 55 Inventararten** aktiv. Beim Update bleibt deine gespeicherte Auswahl erhalten. Mit **Alle an → Speichern** aktivierst du das Overlay überall auf BlocksTal.

| Seite | Auswahl |
| --- | --- |
| 1 | Spieler- und Kreativinventar, Truhen, Kupfertruhen und Redstone-Truhen jeweils einzeln oder groß, Fass, Endertruhe, Shulkerkiste, Werkbank |
| 2 | Öfen, Räucherofen, Werker, Schmiedetisch, Steinsäge, Amboss, Schleifstein, Zaubertisch, Braustand, Webstuhl und Kartentisch |
| 3 | Trichter, Werfer, Spender, Leuchtfeuer, Lesepult, Handel, Loren, Truhenboot, Truhenfloß und Rucksack |
| 4 | Reittiere und Questtagebuch |
| 5 | Servermenüs mit einer bis sechs Reihen sowie sonstige Inventare |

**Spiel-HUD ausblenden (F1)** blendet in den ausgewählten Inventaren die normalen Minecraft-Anzeigen wie Hotbar und Herzen aus. Inventarchat und Makros bleiben sichtbar. Stelle den Schalter auf **Aus**, um die Spielanzeigen zu behalten. Dein eigener F1-Zustand bleibt unverändert. Bei geöffnetem Rezeptbuch pausiert die Makroleiste, bis du es wieder schließt.

Die Auswahl gilt pro Inventartyp. Alle Oxidationsstufen der Kupfertruhe teilen sich einen Schalter je Größe. Für die Erkennung nutzt die Mod den angeklickten Block, das angeklickte Wesen oder den letzten passenden Befehl. So gehören `/pv` zum Rucksack und `/ec` zur Endertruhe. Wenn der Server ein allgemeines Truhenfenster ohne erkennbare Herkunft öffnet, kannst du es auf Seite 5 nach der Anzahl der Reihen aktivieren. Mehrere solche Fenster mit derselben Zeilenzahl teilen sich diesen Schalter.

## Bedienung

Über klickbaren Mod-Buttons, Listeneinträgen und Baumix-Materialien erscheint der Minecraft-Handzeiger. Auf BlocksTal.de gilt das auch für belegte Inventarplätze, selbst wenn du die Makroleiste in einer Kiste ausgeblendet hast. Leere Slots behalten den normalen Zeiger, Textfelder den Schreibcursor.

Homes und Warps erscheinen mit großem Anfangsbuchstaben. Das Home `bed` heißt bei deutscher Minecraft-Sprache **Bett**, sonst **Bed**. Die Mod zeigt also zum Beispiel **Bett** und **Bahnhof** an, sendet aber weiterhin exakt `/home bed` und `/warp bahnhof`. Eigene Warp-Anzeigenamen werden ebenfalls am Anfang großgeschrieben. Filter behalten deine Schreibweise.

Ein **Linksklick** sendet den Befehl sofort und trägt ihn in den Chatverlauf ein. Die Mod lässt das Inventar offen und öffnet keinen Chat. Wenn der Server ein eigenes Menü öffnet, etwa bei `/ec` oder `/pv`, ersetzt dieses das Inventar. **Rechtsklick** öffnet die Bearbeitung oder Löschbestätigung.

| Element | Linksklick | Weitere Funktionen |
| --- | --- | --- |
| Spawn | `/spawn` | |
| Farmwelt | `/warp farm` | Funktioniert auch bei leerer Warp-Liste. |
| Nether | `/warp nether` | Funktioniert auch bei leerer Warp-Liste. |
| Zurück | `/back` | Rechtsklick sendet `/bt`. |
| MultiBreak | `/mb Toggle` | Rechtsklick öffnet die Einstellungen. |
| Homes | `/home Name` | **+** setzt ein Home am Standort mit `/sethome Name`. Rechtsklick und Bestätigung senden `/delhome Name`. |
| Warps | `/warp Name` | Rechtsklick ändert den lokalen Anzeigenamen. Die Ziele `spawn`, `farm` und `nether` erscheinen nur als eigene Buttons. |
| Magnet | `/invmag toggle` | Rechtsklick öffnet den [Radiusregler](#magnetradius). |
| Autotool | `/autotool` | |
| Filter | `/invfilter toggle` | |
| Fliegen | `/fly` | Zeigt den vom Server bestätigten Flugmodus. |
| Flugzeit | `/tempfly bal` | Zeigt die Restzeit und fragt beim Einschalten von **Fliegen** automatisch das Guthaben ab. |
| Baumix | Schaltet den [Baumix](#baumix) um | Rechtsklick öffnet die Einstellungen. Umschalt + Rechtsklick öffnet die [Schnellauswahl](#mischungen-speichern-und-wechseln). |
| Inventarfilter | `/invfilter Select-Slot 1` bis `9` | Rechtsklick ändert den lokalen Anzeigenamen. Filterregeln werden über die Serverbefehle verwaltet. |
| Rucksack | `/pv` | |
| Enderchest | `/ec` | Beim Öffnen aus dem Inventar bleibt der Mauszeiger an seiner letzten Position. |
| Angenommene Quests | `/quests tagebuch` | Rechtsklick öffnet die lokale Questliste. |
| Werkbank | `/wb` | |
| Stonecutter | `/sc` | Steinsäge |
| Smithingtable | `/st` | Schmiedetisch |
| Fehler melden | [Neues GitHub-Ticket](https://github.com/Krynlis/b2_KrynsMakros/issues/new) | Du entscheidest, welche Angaben du abschickst. |
| Zahnrad | [Einstellungen öffnen](#einstellungen-im-inventar) | Direkt im aktuellen Inventar |
| Palette | [Themes öffnen](#themes-und-schrift) | Mit den Pfeiltasten zur gewünschten Farbe wechseln und mit Enter übernehmen. |
| GitHub-Logo | [Repository](https://github.com/Krynlis/b2_KrynsMakros) | Quellcode, Anleitung und Downloads |
| 💵 | [GitHub Sponsors](https://github.com/sponsors/Krynlis) | Der rote Hinweis erklärt, dass die Spende an den Mod-Ersteller Krynlis geht. BlocksTal erhält keine Spende über diesen Button. |

Fahre über **Fehler melden**, das **GitHub-Logo** oder den **Geldschein**, um die vollständige Zieladresse vor dem Klick zu sehen. Die Vorschau erscheint unten mittig im Inventar oder direkt über der Knopfleiste in Mod Menu. Die Linkvorschau bleibt auch bei ausgeschalteten Befehlshinweisen sichtbar.

Scrolle mit dem Mausrad über der jeweiligen Liste oder ziehe den Scrollbalken. Beim Bearbeiten übernimmt **Enter** die Eingabe. Mit **Schließen** oder der Esc-Taste brichst du ab. Ein leerer Anzeigename stellt den Standard wieder her. Löschen und Überschreiben bereits bekannter Homes brauchen eine Bestätigung per Klick. Lege einen Gegenstand am Mauszeiger vor dem Benutzen der Makros ab.

## Sortierung

Halte auf einem Home, Warp oder Filter die **mittlere Maustaste** gedrückt. Ziehe den Eintrag in derselben Liste bis zur gewünschten Position und lasse ihn an der Markierung los. Am Listenrand scrollt die Ansicht weiter. **Esc** oder Loslassen außerhalb der Liste bricht ab.

Die Mod speichert die Reihenfolge direkt. Neue Ziele erscheinen am Ende. Verschobene Filter behalten ihre Slotnummer. Auch nach einer Aktualisierung wird der ursprüngliche Befehl gesendet.

Unter **Mods → Kryn´s Makros → Einstellungen → Sortierung** kannst du jede Liste einzeln **zurücksetzen**. Bestätige mit **Speichern**. Homes und Warps nutzen dann die zuletzt eingelesene Serverreihenfolge, die Filter wieder die Slots 1 bis 9. Die Anzeigenamen bleiben erhalten.

## Aktualisierung und Einstellungen

- **Homes** werden beim Öffnen über die Tab-Vervollständigung von `/home ` abgefragt. Für eine manuelle Aktualisierung kannst du `/homes` oder die Pfeile neben **Homes** verwenden. Der Chat-Import erkennt unter anderem Listen wie `Homes: Basis, Mine` und anklickbare Home-Befehle.
- **Warps** werden nach `/warps` aus der deutschen Serverausgabe gelesen. Die Mod liest die Anzahl der Seiten und ruft fehlende Seiten nacheinander ab. Stimmen die Anzahl der Namen und die angekündigte Gesamtzahl nicht überein, bleibt die letzte vollständige Liste erhalten. Warps werden mit ihren ursprünglichen Namen gesendet.
- Unter **Mods → Kryn´s Makros → Einstellungen** kannst du die Mod, Tab-Abfrage, automatische Folgeseiten und Hinweise umschalten. Unter **Filter** und **Warps** änderst du die Anzeigenamen. Mit **Speichern** übernimmst du die Änderungen.
- Namen, Einstellungen und die zuletzt geladenen Listen liegen pro Minecraft-Profil lokal unter `config/inventarmakros/<UUID>.json`. Der Server ist fest auf `BlocksTal.de` mit Standardport beschränkt.

### Schriften

Klicke unter **Allgemein** auf **Schriftart**, um die verfügbaren Schriften durchzuschalten. Die beiden Regler für die Schriftgröße lassen sich unabhängig voneinander in 5-Prozent-Schritten von 50 bis 150 % einstellen. Ziehe den Regler mit der Maus, nutze das Mausrad oder klicke den Regler an und drücke die Pfeiltasten.

- **Listenschrift** ändert die Schrift und Zeilenhöhe für Homes, Warps und Inventarfilter.
- **Chatschrift** ändert die Größe der Nachrichten, deiner Eingabe und der Tab-Vorschläge im Inventarchat. Bei 100 % bleibt die bisherige Größe erhalten.
- **Chatzeilen** legt fest, wie viele Zeilen der Inventarchat anzeigt. Du kannst 1 bis 50 Zeilen wählen. Der Standard ist 11. Die Zeilenzahl bleibt beim Ändern der Schriftgröße gespeichert. Reicht der Platz im aktuellen Inventar nicht aus, zeigt die Mod vorübergehend weniger Zeilen an. Die Vorschau zeigt dir, wie viele im Spielerinventar Platz haben.

Die **Deckkraft** der Inventarleisten lässt sich in 5-Prozent-Schritten von 20 bis 100 % einstellen. Voreingestellt sind 50 %. Beim Update bleibt eine bereits gespeicherte Deckkraft erhalten. Eine Linie in der Akzentfarbe markiert den zuletzt gewählten Filterslot. Meldet der Server beim Einschalten eine Slotnummer, übernimmt die Markierung diese Nummer. Ob der Filter läuft, siehst du am [Schalter](#schalter-und-menüs).

- **Arial** ist die Standardschrift für alle Makros und Einstellungen. Eine frühere Auswahl von „Texturpaket“ wechselt automatisch zu Arial. Die Mod nutzt die lokal installierte Schrift oder eine eigene Datei unter `config/inventarmakros/arial.ttf`.
- **Arial Black** wird bei lokaler Verfügbarkeit angeboten. Die Mod liest die installierte Datei unter Windows aus dem Schriftordner. Alternativ kann eine eigene Kopie unter `config/inventarmakros/ariblk.ttf` liegen.
- **[Archivo Black](https://fonts.google.com/specimen/Archivo+Black)** wird einmalig per HTTPS von `fonts.gstatic.com` abgerufen. Dabei sieht Google die IP-Adresse. Die Mod sendet keine Minecraft- oder Serverdaten mit. Nach Prüfung von Dateigröße und SHA-256 verwendet die Mod die lokale Kopie `config/inventarmakros/ArchivoBlack-Regular.ttf`. Ohne gültige Kopie wird der Download beim nächsten Start erneut versucht. Für den Offline-Betrieb lege vor dem Start eine leere Datei namens `config/inventarmakros/kein-font-download` an. [Schriftlizenz](../src/main/resources/OFL-ArchivoBlack.txt)

Die Schriftwahl betrifft nur die Mod. Fehlt Arial, greift die Mod auf eine verfügbare Alternative zurück. Fehlen alle drei Schriften oder einzelne Zeichen, verwendet sie die Unicode-Ersatzschrift. Die JAR enthält keine Arial-Dateien.

Das [Geldschein-Emoji von Twemoji](https://github.com/jdecked/twemoji/blob/main/assets/72x72/1f4b5.png) stammt von Twitter und weiteren Mitwirkenden. Die Mod verwendet die unveränderte PNG-Datei unter [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/).

## Selbst bauen

Mit JDK 25 im Projektordner unter Windows `./gradlew.bat build`, unter Linux oder macOS `./gradlew build` ausführen. Der Build prüft unter anderem Maustasten, Befehle, Zeilenhöhen, Sortierung, Listenausgaben, Serverabgrenzung und Speicherung. Die spielbare Datei liegt danach in `build/libs/b2_KrynsMakros-<Version>+mc26.3.jar`.

## Veröffentlichungen

Der Downloadbutton zeigt die [aktuelle stabile Version](https://github.com/Krynlis/b2_KrynsMakros/releases/latest). Im Dateinamen der JAR stehen die Mod-Version und die passende Minecraft-Version.

Die Release-Beschreibung enthält nur die Änderungen der jeweiligen Version, je ein kurzer Stichpunkt pro Zeile. [GitHub Actions](../.github/workflows/keep-latest-release.yml) prüft den Download und entfernt danach ältere Releases samt Downloads. Git-Tags und Entwürfe bleiben erhalten.
