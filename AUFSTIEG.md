# Aufstieg zum Olymp

Olympus von Xylonity und mongoose_artist. Ziel sind vier unabhängige Wege mit einem gemeinsamen Finale.

## Abgleich vor der Umsetzung

- Zeus hat bereits Kettenblitz und Betäubung. Das Adlerauge soll Ziele aufdecken, der Donnerkeil einen einzelnen Gegner aus der Distanz treffen. Der Sturm trifft eine Fläche.
- Poseidon hat Wasseratmung, Unterwasserabbau, Schwimmtempo, Meeresboni, Rettung beim Sturz, Auftrieb und Wurfschaden. Der Tsunami läuft in Blickrichtung und stößt Gegner beim Auftreffen nach vorne.
- Hades hat Netherreise, Todesschutz, Unsichtbarkeit, Netherboni, Kerberos und bis zu drei gebundene Kreaturen. Das Finale ruft 20 zeitlich begrenzte Baby-Zombies für 20 Sekunden ohne gespeicherte Seelen.
- Ares hat Ansturm, passive Boni, Schildkonter, Todesschutz, Festnageln, Bodenspeere und Heilung bei Kills. Die aktive Fähigkeit belohnt Treffer und verlängert sich bei Kills.
- Hermes und Ikarus, Minotaurushorn, Pegasus, Medusa, Aigis und andere allgemeine Funde bleiben frei. Die Minotaurus-Tabelle enthielt bereits nur das Horn. Im Parthenon lagen noch vier exklusive Gegenstände. Im Todesschutz fehlten die Armbänder.

## Reihenfolge

- [x] Weltweite Vergabe, Speicherung und Adminverwaltung
- [x] Vier Wege mit je fünf Kapiteln zu je drei Prüfungen, Belohnungen und Fortschrittsanzeige
- [x] Exklusive Beute, Nutzungsprüfung, Todesschutz und Rückruf
- [x] Zwei neue Relikte, vier Startkräfte, Ultimates und Aufstiegseffekte
- [x] Pflichtauswahl mit Bestätigung und Questmenü mit Tastenkürzel
- [x] Unter „Fähigkeiten“ vor der Wahl oder im Journal alle vier Gottheiten vergleichen. Oben die Gottheit wählen, darunter das Kapitel. I zeigt den Segen, II bis IV die Belohnungen und V die ultimative Fähigkeit. Beim Wechsel der Gottheit bleibt das Kapitel ausgewählt.
- [x] Kronos für ein bis vier aufgestiegene Gottheiten mit Warnung in Unterzahl
- [x] Übersetzungen, Anleitung, Server- und Clienttests, Build

## Spielen auf eurem Vierer-Server

Vor dem Update die Welt sichern und auf allen vier Clients sowie dem Server dasselbe Mod-JAR installieren. Beim ersten Beitritt nach dem Update ist auch in alten Welten eine Wahl nötig. Jede Wahl gilt pro Welt für eine Spieler-UUID, über alle Dimensionen hinweg. Sind alle Plätze belegt, können weitere Spieler ohne Götterpfad spielen. Wer die Welt alleine spielt, kann den eigenen Aufstieg abschließen und Kronos rufen.

Unter **Optionen → Steuerung → Tastenbelegung → Olympus** kannst du alle drei Tasten ansehen und ändern. Klicke auf die aktuelle Taste und drücke die gewünschte neue Taste. „Zurücksetzen“ stellt für die jeweilige Aktion den Standard wieder her. Das Questbuch zeigt deine aktuelle Belegung an.

**J** öffnet das Buch, **G** aktiviert den Segen und **V** die ultimative Fähigkeit. Die fünf Kapitel lassen sich durchblättern. Nur die aktive Prüfung zählt. Bei Opfergaben den gesamten Betrag in der Haupthand halten und auf „Aus Haupthand opfern“ klicken. Die Gegenstände werden verbraucht.

| Gottheit | I · Segen mit G | II | III | IV | V · Macht mit V |
| --- | --- | --- | --- | --- | --- |
| Zeus | Sanfter Fall (12 s) | Armbänder | Adlerauge | Donnerkeil | Blitzsturm (10 Blöcke, 5 s) |
| Poseidon | Nachtsicht | Krone | Dreizack | Herz des Meeres | Tsunami mit Rückstoß |
| Hades | Absorption | Amulett | Helm | Bident | 20 Baby-Zombies (20 s) |
| Ares | Resistenz | Speer | Schild | Helm | Schnelle Treffer, mehr Schaden und Lebensraub |

Das Adlerauge des Zeus markiert per Rechtsklick für 10 Sekunden alle Feinde im Umkreis von 100 Blöcken, auch hinter Wänden. Der Donnerkeil hat die Nahkampfwerte eines Dreizacks. Halte die Benutzen-Taste mindestens eine halbe Sekunde und lass los. Am Einschlagort schlägt ein Blitz ein. Der erste getroffene Mob nimmt Blitzschaden, auch wenn es ein Tier ist. Verbündete und gebundene Begleiter bleiben geschützt. Die Waffe bleibt in der Hand. Die Armbänder und die bisherigen Kopfreliquien bleiben Curios. Hades’ 20 Baby-Zombies folgen seinem Angriffsziel und despawnen nach 20 Sekunden. Bei Ares verlängern Kills den Rausch höchstens auf die doppelte Dauer. Die Abklingzeiten betragen standardmäßig 60 Sekunden für den Segen, 3 für den Donnerkeil, 25 für das Adlerauge und 180 für die ultimative Fähigkeit. Die Werte stehen unter `[ascent]` in der synchronisierten Serverkonfiguration.

Alle elf exklusiven Relikte stehen im Todesschutz. Ungesiegelte Altstücke und fremde Kopien bleiben ohne göttliche Funktion. Ist das Inventar bei der Vergabe voll oder ging ein Stück verloren, einen Leitstein in die Haupthand nehmen und `/olympus recall 1`, `/olympus recall 2` oder `/olympus recall 3` eingeben. Die Nummer entspricht der Reihenfolge von Kapitel II bis IV. Poseidon kann nur Krone (1) und Dreizack (2) zurückrufen. Das Herz des Meeres ist eine normale Opfergabe. Ein Ersatz ist ein neues Exemplar ohne alte Verzauberungen. Das vorherige Siegel verfällt.

## Alle Prüfungen in Spielreihenfolge

### Zeus

Der Segen aus Kapitel I („Sanfter Fall“, früher „Feather of the Sky“) verlangsamt das Fallen für zwölf Sekunden und verhindert währenddessen Fallschaden. Die Taste ist standardmäßig **G**. Der Segen hebt dich nicht vom Boden ab.

Nach Kapitel V startet **V** den „Zorn des Himmels“. Fünf Sekunden lang folgen dir Blitze im Umkreis von zehn Blöcken. Sofort und dann alle 0,5 Sekunden schlagen drei Blitze auch auf leerer Fläche ein. Sichtbare feindliche Kreaturen in Reichweite werden einmal pro Sekunde direkt getroffen. Der Sturm entzündet keine Blöcke und verschont Mitspieler. Unter `[ascent]` regeln `zeusStormRadius` und `zeusStormSeconds` den Sturm unabhängig von den anderen Gottheiten. `ultimateDamage` bestimmt den Schaden pro Treffer.

1. Bogen herstellen → 8 Federn opfern → In der Oberwelt auf Y 120 steigen
2. Blitzableiter herstellen → 6 × Skelette besiegen → 8 Goldbarren opfern
3. In der Oberwelt auf Y 190 steigen → 3 × Harpyien besiegen → 12 Amethystscherben opfern
4. 2 × Phantome besiegen → Parthenonschlüssel opfern → Elite-Harpyie besiegen
5. Feuerwerksrakete herstellen → In der Oberwelt auf Y 250 steigen → 3 × Ghasts besiegen

### Poseidon

1. Angel herstellen → 4 rohe Kabeljaue opfern → In der Oberwelt unter Wasser bis Y 40 tauchen
2. 6 × Ertrunkene besiegen → 24 Seetang opfern → 2 × Sirenen besiegen
3. 2 Nautilusschalen opfern → 6 × Wächter besiegen → Großen Wächter besiegen
4. Seelaterne herstellen → Trockenen Schwamm opfern → Hydra besiegen
5. Ein Schiffswrack betreten → Herz des Meeres opfern → Aquisator herstellen

Schiffswracks im Wasser und am Strand zählen. Für den Aquisator brauchst du nach der Opfergabe ein weiteres Herz des Meeres. In alten Welten bleibt die erreichte Prüfung bestehen. Wer Kapitel IV bereits abgeschlossen hat, bekommt die neue Belohnung nicht rückwirkend.

Nach dem Aufstieg schickst du mit der Taste für die ultimative Fähigkeit eine Wasserwelle horizontal in Blickrichtung. Sie läuft standardmäßig 14 Blöcke weit, wird bis zu zehn Blöcke breit und schiebt jedes getroffene Monster einmal nach vorne. Wände in der Mitte stoppen die Welle. Sie setzt keine Wasserblöcke. Reichweite und Schaden folgen `ultimateRadius` und dem doppelten Wert von `ultimateDamage` unter `[ascent]`.

### Hades

1. 8 × Zombies besiegen → 12 Knochen opfern → In der Oberwelt bis Y −20 absteigen
2. Feuerzeug herstellen → 10 × Skelette besiegen → 6 Obsidian opfern
3. Den Nether betreten → Seelenlaterne herstellen → 6 × Lohen besiegen
4. 16 Seelensand opfern → 12 × Witherskelette besiegen → Wither besiegen
5. 12 × Monster mit dem Bident besiegen → 3 Ghast-Tränen opfern → Leuchtfeuer herstellen

Nach dem Aufstieg ruft die ultimative Fähigkeit („Armee der Verdammten“, standardmäßig **V**) immer 20 Baby-Zombies für 20 Sekunden. Sie sind immun gegen Feuerschaden, greifen dein Ziel an und despawnen nach Ablauf der Zeit automatisch. Anzahl und Dauer lassen sich unter `[ascent]` über `hadesArmyCount` und `hadesArmySeconds` anpassen.

### Ares

1. Schild herstellen → 10 × Monster im Nahkampf besiegen → 12 Eisenbarren opfern
2. 6 × Verfluchte Hopliten besiegen → Eisenharnisch herstellen → Hopliten-Hauptmann besiegen
3. 12 × Monster mit dem Speer besiegen → Goldblock opfern → Minotaurus besiegen
4. 8 × Angriffe mit Ares’ Schild blocken → Verwüster besiegen → Medusa besiegen
5. Amboss herstellen → 2 × Hopliten-Hauptmänner besiegen → 30 × Monster mit dem Speer besiegen


## Kronos allein oder in der Gruppe

Wer Kronos ruft, muss alle 15 eigenen Prüfungen abgeschlossen haben. Der Server zählt die aufgestiegenen Gottheiten innerhalb von 16 Blöcken, einschließlich der rufenden Person. Bei einer bis drei Gottheiten erscheint eine Warnung. Bestätige innerhalb von 30 Sekunden, sonst fragt das Spiel erneut. Bei vier Gottheiten beginnt der Kampf direkt. Kronos bleibt gleich stark. Wählt eine freie, ebene Fläche mit mindestens sechs Blöcken Kopffreiheit. Der Rufende schaut auf den Spawnort etwa sechs Blöcke vor sich und klickt im Buch auf „Kronos rufen“. Sieben Spieltage nach jedem Sieg könnt ihr Kronos erneut rufen. Die Frist gilt weltweit und folgt der Uhr der Oberwelt, einschließlich übersprungener Nächte. Im Buch seht ihr die aufgerundete Restzeit in Tagen. Beim Sieg gibt es vier Nethersterne für die Gruppe.

- **Zeitbruch** markiert eure Positionen mit blauen Kreisen mit vier Blöcken Radius. Verlasst sie innerhalb von 1,8 Sekunden, sonst erleidet ihr Schaden und werdet verlangsamt.
- **Seelenschnitt** trifft den Halbkreis neun Blöcke vor Kronos. Lauft hinter ihn oder aus der Reichweite. Die Sichel heilt Kronos um die Hälfte der verlorenen Lebenspunkte, höchstens zehn Punkte pro Schwung über alle Getroffenen hinweg.
- **Titanenstampfer** schickt einen Feuerring in 0,8 Sekunden 24 Blöcke weit über den Boden. Springt kurz bevor er euch erreicht.
- **Zeitstrahl** reicht 40 Blöcke weit. Verlasst den vier Blöcke breiten Streifen zwischen den weißen Linien.
- **Stundenglas** zeichnet ein Zifferblatt auf den Boden. Nach 1,5 Sekunden trifft es alle zwischen dem goldenen Innenkreis und den blauen Stundenmarken. Innerhalb von vier Blöcken oder mehr als 20 Blöcke entfernt seid ihr sicher. Wer getroffen wird, bewegt sich zwei Sekunden lang langsamer und schlägt langsamer zu.
- **Donnerzorn** folgt ab Phase zwei auf das Stundenglas. Verlasst die Funkenkreise. Nach dem ersten Einschlag markiert Kronos noch zweimal eure aktuelle Position. Zwischen den Einschlägen habt ihr jeweils 0,75 Sekunden.

Ab halber Gesundheit färbt sich der Bossbalken rot. Kronos feuert drei Zeitstrahlen gleichzeitig und verursacht 25 % mehr Schaden. Die Pause zwischen Angriffen sinkt von 0,7 auf 0,3 Sekunden. Die Warnzeiten bleiben gleich. Unter `[ascent]` regeln `kronosRecoveryTicks` und `kronosEnragedRecoveryTicks` die Pausen in Spielticks und `kronosEnragedDamageMultiplier` den Schadensfaktor der zweiten Phase. Mit `kronosSoulHealCap`, `kronosStasisTicks` und `kronosStormDamageMultiplier` könnt ihr das Heilungslimit, die Dauer der Verlangsamung und den Blitzschaden anpassen.

### Seelengefängnis ab Phase zwei

Beim Wechsel in Phase zwei und nach Donnerzorn kann Kronos den nächsten Spieler auf dem Boden fesseln. Dazu muss ein zweiter kämpfender Spieler innerhalb von 16 Blöcken Sicht auf das Ziel haben. Allein bleibt ihr verschont.

**Befreiung** – Geht auf höchstens 2,5 Blöcke an den Gefangenen heran und haltet die Schleichen-Taste eine Sekunde ohne Unterbrechung. Haltet dabei Sichtkontakt. Die blauen Gitterstäbe werden grün. Die Aktionsleiste zeigt die verbleibende Zeit und den Fortschritt. Nach acht Sekunden zerbricht das Gefängnis und der Gefangene erleidet 16 Schadenspunkte. Verlässt der letzte Helfer den Kampf, löst sich der Käfig ohne Schaden auf.

### Göttliche Form bei 15 % Leben

Der Bossbalken wird goldgelb und die Rüstung brennt. Kronos behält das Tempo und die Fähigkeiten der zweiten Phase. Selbst wenn ihn der Seelenschnitt heilt, bleibt die göttliche Form aktiv. Der Feuerring zeigt die Reichweite der Aura an. Alle zwei Sekunden verursacht sie acht Schadenspunkte im Umkreis von acht Blöcken. Geht vor dem Puls auf Abstand oder hinter Deckung. Während einer Gefangenschaft pausieren die Aura und die übrigen Angriffe.

Bestehende Konfigurationen behalten ihre Werte. Für das neue Standardtempo und die größere Aura setzt in `[ascent]` die Werte `kronosRecoveryTicks = 14`, `kronosEnragedRecoveryTicks = 6`, `kronosAuraRadius = 8` und `kronosAuraIntervalTicks = 40`.

Unter `[ascent]` steuern `kronosPrisonSeconds` und `kronosPrisonDamage` das Zeitlimit und den Schaden bei einer gescheiterten Rettung. Für die Aura gibt es `kronosAuraRadius` in Blöcken, `kronosAuraDamage` in Schadenspunkten und `kronosAuraIntervalTicks` in Spielticks.

## Verwaltung

Nur Administratoren können die folgenden Befehle benutzen. Als Gottheit sind `zeus`, `hades`, `poseidon` und `ares` gültig.

| Befehl | Wirkung |
| --- | --- |
| `/olympus god list` | Alle vier Plätze und Namen anzeigen |
| `/olympus god assign <Spieler> <Gottheit>` | Freien Platz an einen Online-Spieler ohne Gottheit vergeben |
| `/olympus god release <Gottheit>` | Platz auch bei Abwesenheit des Spielers freigeben, Fortschritt und Siegel verwerfen |
| `/olympus god reset <Spieler>` | Wahl und Fortschritt des Online-Spielers zurücksetzen |
| `/olympus quest reset <Spieler>` | Platz behalten, Prüfungen und Siegel zurücksetzen |
| `/olympus quest complete <Spieler>` | Genau die aktive Prüfung abschließen |
| `/olympus quest completeall [Spieler]` | Alle übrigen Prüfungen des gewählten Pfades samt Belohnungen abschließen. Ohne Ziel für dich selbst, mit `@a` für alle Online-Spieler mit Pfad. |
| `/olympus kronos summon [Spieler]` | Kronos direkt vor dir oder dem Ziel rufen, auch ohne Aufstieg und während der Wartezeit. Ein aktiver Kronos verhindert einen zweiten Ruf. |

## Prüfung

Gradle hat mit Java 25 und den Aufgaben `build :neoforge:verifyMigration` das JAR gebaut. Die Server-GameTests und der Clientlauf prüfen den Aufstieg und den Kampf gegen Kronos. Geprüft wurden unter anderem die Erstauswahl im Client, die Rückgabe von Altstücken, Reservierung, Siegelwechsel, Speicherformat, Todesschutz-Tags, die Beschwörung in allen vier Gruppengrößen sowie Zeus’ Segen, Blitzschaden und Reichweite. Der Vierertest nutzt simulierte Spieler und prüft `quest completeall`, die Sieben-Tage-Frist und den direkten Adminruf. Spielbalance, Dauer der Questwege und der komplette Kampf mit vier echten Spielern bleiben im Spiel zu erproben.
