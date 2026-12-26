# Die Übersicht in Kryn´s Makros 2.0

Öffne auf BlocksTal.de dein Inventar und klicke oben auf **Übersicht**. Ein Rechtsklick führt direkt zur HUD-Anpassung. Über [Mod Menu](Bedienung.md#inventare) kannst du die Leiste für jedes Inventar einzeln ein- oder ausschalten.

## Einen Weg planen und einkaufen

1. Stelle mit **Rechtsklick auf Baumix** deine Mischung ein und speichere sie. Markiere mit der mittleren Maustaste den gewünschten Hotbar-Slot.
2. Öffne **Übersicht → Bauplan** und gib die Maße ein. Für einen 50 Blöcke langen und 5 Blöcke breiten Weg genügt `50x5`. Für ein Volumen kannst du eine dritte Zahl ergänzen.
3. Der Bauplan verteilt die 250 Blöcke auf die Mischung und zieht die nutzbaren Vorräte im Hauptinventar und im markierten Slot ab. Übernimm die fehlenden Mengen in eine benannte Einkaufsliste. Plane bei knappen Vorräten etwas Reserve ein, da der Baumix bei jeder Platzierung zufällig wählt.
4. Öffne **Einkaufslisten**, suche nach den fehlenden Artikeln und hake gekaufte Mengen ab. **Umschalt + Rechtsklick** auf einen Inventargegenstand startet direkt die Shopsuche mit dessen Standardnamen.

## Bauen

- **Bauplan** berechnet den Bedarf für die gewählte Baumix-Mischung.
- **MultiBreak** öffnest du auch per Rechtsklick auf den gleichnamigen Schalter. Wähle eine Größe, einen Slot oder einen Abbaufilter. Die Auswahl nutzt Servervorschläge und ersatzweise Beispiele. Die Skizze zeigt schematisch die vorderste Ebene. Die tatsächlich abgebauten Blöcke und Rechte bestimmt der Server. [Anleitung zu MultiBreak](https://www.blockstal.de/plugins-anleitungen/plugin-funktionen-liste-inkl-beschreibungen/multibreak-abbauradius)
- **Lager** merkt sich die zuletzt gesehenen Inhalte geöffneter Kisten, Fässer und Shulkerkisten lokal. Suche nach Gegenständen oder Koordinaten. Öffne ein Lager erneut, um Änderungen anderer Spieler zu sehen. Bei identischer Dimension und Position können sich Einträge verschiedener Welten überschreiben. Du kannst die Erfassung ausschalten und die Einträge löschen.
- **Rezepte** zeigt Hinweise zu Spezialrezepten und verlinkt die Serveranleitung.

## Handeln

- **Shopsuche** findet deutsche und englische Artikelnamen. Gib für den Preisvergleich Preis, Menge und Stapelgröße ein. [Anleitung zur Shopsuche](https://www.blockstal.de/plugins-anleitungen/plugin-funktionen-liste-inkl-beschreibungen/chestshop-shopsuche)
- **Einkaufslisten** verwaltet Mengen, Suchanfragen und abgehakte Einträge pro Liste.
- **Server** zeigt unten rechts die Ingamezeit, Spielzeit, Mietdauer Shop, Flugzeit und Guthaben. Das separate **Jobs-HUD** links neben der Hotbar zeigt die Fortschritte von Miner und Woodcutter sowie die letzte Auszahlung. Beide lassen sich im [HUD-Editor](Bedienung.md#startabgleich-und-sidebar) unabhängig verschieben und starten bei 70 % Größe und 50 % Deckkraft.
- **Finanzen** berechnet Änderungen zwischen erkannten Kontoständen aus `/bal` und der Sidebar. Die Auswertung reicht bis zu 35 Tage zurück. Mehrere Zahlungen zwischen zwei Messungen erscheinen zusammen als Differenz.
- **Jobs** bündelt Berufsauswahl, Statistiken und Jobcenter. Die Mod übernimmt Job-Level und XP aus den wechselnden Sidebar-Zeilen. Die Angaben bleiben von mcMMO getrennt.

## Spielen

- **Quests** übernimmt bei Bewegung nach dem Beitritt die offenen Aufgaben aus allen Seiten des Tagebuchs ins [Quest-HUD](Bedienung.md#quest-hud). Bei mehreren Zielen hat jede Aufgabe unter dem Questnamen einen eigenen Fortschrittsbalken. Ohne Zahlen steht dort **Aktiv**. Eindeutige Meldungen aktualisieren den passenden Balken sofort. Nach dem ersten Abruf liest die Mod nur noch Servermeldungen. Bei Annahme erscheint die Quest automatisch im HUD. Bei Abschluss oder Abbruch verschwindet sie wieder. Du kannst das Tagebuch jederzeit selbst öffnen, um alle Ziele abzugleichen. Du kannst weiterhin eigene Einträge ergänzen und als erledigt markieren. Mit `3/10/1` hinterlegst du drei erledigte Schritte von zehn und einen Tag Wartezeit nach Abschluss. Verwende als letzten Wert `0` für einmalige Aufgaben.
- **mcMMO** zeigt Fortschritte der aktuellen Sitzung und Rekorde. XP pro Stunde benötigen genaue XP-Messwerte.
- **MyPet** bündelt Aktionen für deinen Begleiter, darunter Rufen und Inventar.
- **Grundstück** öffnet die Grundstücksinfos und hilft beim Verwalten von Rechten. Prüfe Spielernamen und Befehle vor dem Absenden.

## Anpassen

- **HUD & Profile** speichert Sichtbarkeit, Position, Größe und Deckkraft für mcMMO, Quests, Finanzen, Flugzeit, Werkzeug und Votes. Ziehe die Anzeigen im Editor an ihren Platz und wechsle beim Spielen zwischen den Profilen.
- **Tasten** belegt auf Wunsch Kombinationen mit Alt für Aktionen in der Spielwelt. Anfangs ist keine Taste belegt.
- **Chat & Hinweise** enthält den optionalen **Rework Chat** für den Spielchat. Die Filter für Werbung, Abwesenheitsmeldungen und Wiederholungen gelten für beide Mod-Ansichten. Hier stellst du auch Warnungen für Flugzeit und Werkzeughaltbarkeit ein.
- **Karte & Votes** öffnet Links und verwaltet den täglichen Vote-Stand. Du kannst Einträge selbst abhaken und die tägliche Erinnerung einschalten.

Die Erkennung hängt von den Texten und Menüs ab, die der Server an deinen Client sendet. Welche Befehle verfügbar sind, hängt von deinen Serverrechten ab. Die [Update-Erinnerung im Hauptmenü](Bedienung.md#update-im-hauptmenü) funktioniert auch vor dem Verbinden.
