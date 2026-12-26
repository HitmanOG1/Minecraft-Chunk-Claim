# ChunkClaim

Ein Chunk-Claim-Plugin für **Paper 1.21 und neuer**, gebaut mit Java 21. Es nutzt nur die Bukkit/Paper-API und keine versionsabhängigen NMS-Klassen. Eine Garantie für alle zukünftigen Minecraft-Versionen gibt es nicht; neue Serverversionen sollten jeweils getestet werden. Spigot/Paper-Forks sind nicht alle identisch, getestet ist die Paper-API.

## Installation

1. `mvn package` mit JDK 21 oder neuer ausführen.
2. `target/ChunkClaim-1.0.0.jar` in den `plugins`-Ordner des Paper-Servers legen.
3. Server starten. Einstellungen liegen danach in `plugins/ChunkClaim/config.yml`, Claims in `plugins/ChunkClaim/claims.yml`.

## Funktionen

- `/chunkclaim` öffnet ein gestaltetes 27-Slot-Inventar mit Chunk-Status, Claim-Aktion, Verwaltung und Schutzoptionen. `/chunk` und `/claim` sind Aliase.
- Claims werden pro Welt und Chunk gespeichert und bleiben nach Neustarts erhalten.
- Standardpreis: **10 Diamanten**. Standardmäßig müssen sie vollständig in der Haupthand liegen; die Einstellung ist in `config.yml` änderbar. Preis `0` macht Claims kostenlos.
- Standardlimit: 10 Claims pro Spieler. `chunkclaim.limit.unlimited` umgeht das Limit; `max-claims-per-player: 0` schaltet das Limit serverweit aus.
- `/chunkclaim trust <Spieler>` und `/chunkclaim untrust <Spieler>` verwalten Zugriff im Chunk, in dem man gerade steht. Der Spieler muss online sein.
- `/chunkclaim settings` öffnet die Schutzoptionen: Bauen, Interaktionen, Container, Türen, PvP und Explosionen für nicht vertraute Besucher.
- `/chunkclaim unclaim confirm` gibt den aktuellen Chunk frei; `/chunkclaim list` zeigt eigene Claims.
- Admins mit `chunkclaim.admin` umgehen den Schutz und können `/chunkclaim admin claim [Spieler]`, `unclaim`, `info` und `reload` nutzen.
- LuckPerms ist optional und wird nicht als Laufzeit-Abhängigkeit benötigt. LuckPerms verwaltet die Bukkit-Berechtigungen und Gruppen-Vererbung; die Rechte sind dadurch direkt nutzbar.

## LuckPerms-Rechte

Beispiele: `chunkclaim.use` für Standardspieler, `chunkclaim.admin` für Admins und `chunkclaim.limit.unlimited` für unbegrenzte Claims. Passe Gruppen-Zuweisungen nach den Regeln deines Servers an.
