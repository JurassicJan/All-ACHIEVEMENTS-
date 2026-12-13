# All Advancements – feste Reihenfolge

Fabric-Mod für Minecraft 26.4. Die Leiste oben zeigt, welches Advancement als nächstes dran ist. Die Reihenfolge wird bei jedem Start zufällig gemischt.

## Befehle

- `/start` startet die Challenge (geht auch ohne Cheats). Ab dann läuft oben rechts in der Leiste ein Timer (Stunden:Minuten:Sekunden). Er pausiert mit dem Spiel und bleibt stehen, wenn alles geschafft ist.
- `/skip` überspringt die aktuelle Aufgabe. Sie kommt am Ende wieder, der Zähler bleibt gleich.

## Regeln

- Nur das angezeigte Advancement kann abgeschlossen werden. Alle anderen sind gesperrt, bis sie dran sind, und zählen nicht.
- Bei mehrteiligen Advancements (z. B. alle Biome) sammelt sich der Teilfortschritt trotzdem. Nur der letzte Schritt muss gemacht werden, wenn es dran ist.
- „We Need to Go Deeper“ und „Nether“ sowie „The End?“ und „The End“ werden mit derselben Aktion zusammen gezählt.
- Vor `/start` verhält sich das Spiel wie gewohnt.

## Installation

Fabric Loader, Fabric API (26.4) und die Jar aus diesem Projekt in den `mods`-Ordner legen. Die Jar gibt es unter **Actions → letzter Lauf → Artifacts → advancement-order**.

## Auswahl ändern

Nach dem ersten Start liegt `config/advancement_order.json` im Spielordner. Mit `"zufaellig": false` gilt die feste Liste aus [REIHENFOLGE.md](REIHENFOLGE.md); deren Zeilen kann man umsortieren oder löschen. Gelöschte Advancements fallen auch bei zufälliger Reihenfolge weg. Änderungen vor `/start` machen.
