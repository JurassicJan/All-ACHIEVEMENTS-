# All Advancements – feste Reihenfolge

Fabric-Mod für Minecraft 26.4. Die Leiste oben zeigt, welches Advancement als nächstes dran ist. Die Reihenfolge ist zufällig: Jede Welt bekommt ihre eigene (aus dem Welt-Seed) und behält sie.

## Regeln

- Nur das angezeigte Advancement kann abgeschlossen werden. Alle anderen sind gesperrt, bis sie dran sind, und zählen nicht.
- Bei mehrteiligen Advancements (z. B. alle Biome) sammelt sich der Teilfortschritt trotzdem. Nur der letzte Schritt muss gemacht werden, wenn es dran ist.
- „We Need to Go Deeper“ und „Nether“ sowie „The End?“ und „The End“ werden mit derselben Aktion zusammen gezählt.
- Am besten eine neue Welt benutzen.

## Installation

Fabric Loader, Fabric API (26.4) und die Jar aus diesem Projekt in den `mods`-Ordner legen. Die Jar gibt es unter **Actions → letzter Lauf → Artifacts → advancement-order**.

## Feste oder eigene Reihenfolge

Nach dem ersten Start liegt `config/advancement_order.json` im Spielordner. Mit `"zufaellig": false` gilt die feste Liste aus [REIHENFOLGE.md](REIHENFOLGE.md); deren Zeilen kann man umsortieren oder löschen. Am besten vor dem Start einer neuen Welt ändern.
