# Stilregeln für Kryn´s Makros

Die Mod lässt in der Mitte Platz für das Spiel. Der Chat bleibt links, die Makros stehen rechts. Bei wenig Platz wechselt die Werkzeuggruppe nach links über den Chat. In allen Ansichten gelten dieselben Regeln für Farbe, Schrift und Bedienung.

## Größen und Abstände

Alle Maße beziehen sich auf Minecraft-GUI-Einheiten. Die GUI-Skalierung bestimmt die Größe auf dem Bildschirm.

| Element | Regel |
|---|---|
| Aktionsbutton, Schalter, Tab, Symbolbutton | 12 Einheiten hoch. Die sichtbare Fläche ist zugleich die Klickfläche. |
| Zusammengehörige Buttons | 2 Einheiten Abstand, auf der großen Seitenleiste 3 |
| Dialog | 8 Einheiten Innenabstand als Grundmaß, eine feine Linie über der Fußzeile |
| Ecken | Radius 2 mit Kantenglättung, ohne Rahmen |
| Schieberegler | Spur 2 Einheiten hoch, Griff 6 × 8, breiterer Bereich zum Ziehen |
| Listen und Chat | Eigene Schriftgrößen. Blocksymbole, Eingabe und Text dürfen die Höhe ihrer Zeile bestimmen. |

## Farben und Zustände

1. **Ein Buttonstil pro Theme.** Alle Aktionen verwenden dieselbe deckende Fläche. Das gilt auch für Speichern, Schließen, Löschen, die Seitenpfeile und die Links. Die Deckkraft der Leisten bleibt separat einstellbar.
2. **Überfahren und Auswählen.** Beim Überfahren wird die Fläche heller. Eine dünne Linie unter einem Reiter oder links an einem Listeneintrag zeigt die Auswahl dauerhaft an. Inaktive Buttons behalten die Fläche, haben gedämpfte Schrift und reagieren optisch nicht auf die Maus.
3. **Schalter.** Das dunkle Statusfeld zeigt „An“, „Aus“ oder einen Strich für einen unbekannten Zustand. Wenn genug Platz ist, steht der Punkt rechts für „An“ und links für „Aus“. So bleibt der Zustand auch in Graustufen lesbar.
4. **Eine Akzentfarbe.** Symbole, Markierungen, Eingabefokus und Regler verwenden die Farbe des Themes. Rot kennzeichnet Warnungen, fehlendes Material und den Spendenhinweis. Die Farbmuster der Theme-Auswahl, die Blocksymbole und die Originalfarben des Chats bleiben erhalten.
5. **Kontrast.** Jeder Buttontext muss in Ruhe, beim Überfahren und im inaktiven Zustand mindestens 4,5 zu 1 Kontrast zur Fläche erreichen.

## Schrift und Anordnung

Überschriften stehen links. Symbole vor der Überschrift zeigen die Funktion des Menüs. Reine Textbuttons sind zentriert. Bei Makros stehen Symbol und Name links, der Schaltzustand rechts. Der Name einer langen Baumischung steht vollständig im Hinweis unter dem Inventar.

Die Schrift folgt der Auswahl in Mod Menu. Die drei Größen für Titel, Beschriftungen und kleine Hinweise sind in `Ui` festgelegt. Die Einstellungen für Listen und Chat bleiben unabhängig davon.

## mcMMO im Spiel

Das HUD sitzt standardmäßig oben rechts unter den Effektsymbolen und Baumix-Hinweisen. Aktive Timer stehen unter der Skill-Liste. Ist die Liste ausgeblendet, rücken die Timer nach oben. Bei freier Positionierung bleiben beide Bereiche zusammen sichtbar. Die Vorschau verwendet die gleichen Abmessungen wie das HUD im Spiel. Namen stehen links, Level und Restzeiten rechtsbündig. Ein schmaler Fortschrittsbalken steht unter dem Skill-Namen. Unter dem Namen jeder abklingenden Fähigkeit schrumpft ein Zeitbalken. Für beide Leisten wird die Höhe einmal pro HUD auf ganze Bildschirmpixel gerundet. Die Zahlenspalte bleibt frei. Die Reihenfolge folgt der gewählten Sortierung. Ein XP-Zuwachs allein ändert sie nicht. Ein kurzer Akzent markiert die geänderte Zeile. Menüs und F1 blenden beide Anzeigen aus.

## Neue Elemente einbauen

- Farben aus `Theme` und Maße aus `Ui` verwenden. Buttons über `Box.control` anlegen oder die Höhe `Ui.BUTTON_H` für das gesamte Raster übernehmen.
- Zeichnen, Maustest und Klick mit derselben `Box` ausführen. Für Schalter, Reiter, Listeneinträge, Eingabefelder und Regler die gemeinsamen Funktionen aus `Ui` benutzen.
- Nutze für klickbare Ziele den Minecraft-Handzeiger und für Eingabefelder den Textcursor. Ein Dialog verdeckt auch die Mausziele der darunterliegenden Ansicht. Deaktivierte Buttons und leere Slots fordern keine Hand an.
- Mit `./gradlew checkMacros` oder `./gradlew.bat checkMacros` die 20 Themes, den Kontrast und die Positionen prüfen. Im Spiel zusätzlich die kleinste GUI, lange Beschriftungen, Graustufen und beide Grenzen der Deckkraft ansehen.
