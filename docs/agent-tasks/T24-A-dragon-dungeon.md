# T24-A: Dragon Dungeon (in de Smoke Dungeon)

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De "Dragon Dungeon Teleport" werkt en brengt je naar een dungeon vol draken, met achter een poort
de King Black Dragon. De poort kost 5 dragon bones.

## Besloten door de gebruiker (3 december)

- De dungeon is de **Smoke Dungeon**, map-vakken **12946** (x 3200-3263, z 9344-9407) en **13202**
  (x 3264-3327, z 9344-9407). Beide vakken worden draken-gebied.
- Vak **12690** (x 3136-3199, het lava-deel in het westen) en de route erheen blijven **leeg**: geen
  spawns.
- In 13202 staat achter de poort de **KBD**. De poort (`Gate`, locs 6451 en 6452 op 3305, 9375 en
  3305, 9376, op Open) kost **5 dragon bones**: noted of los, maar wel in de inventaris. Ze worden
  weggehaald bij het doorlopen. Zonder 5 bones: een melding en de poort blijft dicht.

## Wat er al is

- `.data/raw-cache/map/npcs/smoke_dungeon.toml`: 34 draken uit de Dodian-import in 12946 (7 black,
  10 blue, 8 green, 9 red) en `npc.king_dragon` op `0_51_146_51_32` (3315, 9376, achter de poort).
  In 13202 staan voor de poort nog geen draken.
- De locs: `gradlew :or-cache:dumpLocs -Plocs=3200:9344:3327:9407` (mag, start de server niet). De
  ingang uit de Smoke Dungeon: ladder/touw op 3205, 9379 (Climb-up).
- Teleport: `content/skills/magic/spell-teleports/`. In `pack/.../dodian_teleports.toml` staat de
  Dragon Dungeon Teleport (`obj.cert_deadman_level99_lamp`) met "Coming soon"; in de Kotlin
  (`SpellTeleport`) heeft hij `comingSoon`. Kijk hoe de andere Dodian-teleports hun bestemming en
  beschrijving krijgen en doe het hetzelfde.
- KBD-module: `content/bosses/kbd/` (`KingBlackDragon.kt`, `KingBlackDragonInstance.kt`). Controleer
  of het upstream-gevecht ook werkt voor een gewone spawn buiten de KBD-lair (geen instance nodig).
  Zo niet: meld wat er mist, en zorg dat hij hier op zijn minst normaal vecht.
- Poort-voorbeeld: `content/areas/misc/warriors-guild/.../GuildDoors.kt` (poort even open, speler
  stapt erdoor).

## Wat de agent moet doen

1. De teleport: bestemming bij de ingang van 12946 (een vrije tegel bij 3206, 9379; check met
   dumpLocs of hij beloopbaar is), beschrijving zoals de andere teleports, `comingSoon` eraf.
2. Draken in 13202 vóór de poort: verdeel extra spawns over de gangen van 13202 (zwaardere draken,
   red en black, dieper richting de poort). Leg aantallen en tegels uit in het verslag.
3. Geen spawns in 12690 en in de gang erheen; haal ze weg als ze er staan.
4. De poort met de 5 dragon bones (`obj.dragon_bones` en de noted vorm). Van binnen naar buiten
   (terug) is gratis. Teksten in Dodian-stijl.
5. Tests (verplicht, items verplaatsen): 5 losse, 5 noted, gemengd (3 los + 2 noted), te weinig →
   niets weg; meer dan 5 → precies 5 weg; totalen vóór en na.

## Buiten deze taak

- Het KBD-gevecht zelf (blijft upstream), de andere coming-soon-teleports.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

loc 64700-64701, enum 64700-64703. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: teleport-tegel, nieuwe spawns, de poort, wat een cache-build of freshCache nodig heeft.

## Test in de client (door de hoofdchat)

Dragon Dungeon Teleport → in de dungeon. Draken in beide vakken, niets in 12690. Poort zonder bones:
melding; met 5 noted bones: erdoor, bones weg; KBD vechten.
