# T22-H: TzTok-Jad zoals op Dodian

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

TzTok-Jad staat als open-wereld-boss op zijn Dodian-plek en vecht zoals op Dodian: hij slaat alle
spelers die hem raken, kiest per aanval een stijl, en geeft vier loot-rolls.

## Hoe het op Dodian werkt

Rij "TzTok-Jad (3127)" in `docs/agent-tasks/T22-resultaat.md` en vondst 6; bron
`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/TztokJad.kt`, `Npc.java`
~460-490 en ~1023, `NpcLifecycle.kt` (`handleJadLoot`):

- Id 3127 op **2396, 5084**; a480 d420 s550 hp2400 rg890 mg620.
- Multi-target: elke aanval raakt alle spelers die schade deden; 1 op 6 per aanval een gekozen stijl
  (magie, ranged of melee). Lees de code voor de exacte keuze.
- Het lijk blijft lang liggen (2400 ticks `TIME_ON_FLOOR`).
- **Vier loot-rolls**, één per speler met schade (`handleJadLoot`). Drops: geen in de SQL; gebruik
  de OSRS Jad-drops (Fire cape-achtig mag niet zomaar: kies wat upstream heeft, en meld het).
- De oude Dodian-id 2745 (`npc.tzhaar_fightcave_swarm_boss`, op 2480, 3428 plane 2 in
  `tree_gnome_stronghold.toml`) is een andere, oudere Jad: beoordeel of die weg moet en meld het,
  niet zelf weghalen.

## Wat er al is

- Geen Fight Cave- of Jad-code in `content/`. OSRS-Jad-npc's in de cache: zoek de gameval
  (`tzhaar_fightcave_*`), met zijn anims en projectielen.
- Voorbeelden: `content/bosses/head-mourner`, `content/bosses/dwayne`; kill-meldingen in
  `content/other/boss-kills`.

## Wat de agent moet doen

1. NPC kiezen (OSRS-Jad, of eigen NPC die hem erft, met Dodian-stats) en spawnen op 2396, 5084
   (controleer met dumpLocs of de tegel beloopbaar is).
2. Het gevecht: multi-target, stijlkeuze, OSRS-Jad-anims en -projectielen.
3. Vier loot-rolls zoals Dodian, en een kill-melding als Dodian hem meldde.
4. Module `content/bosses/jad`.
5. Tests: wie geraakt wordt, wie een loot-roll krijgt (maximaal vier).

## Buiten deze taak

- De Fight Caves zelf; andere bosses.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

npc 64710-64714, enum 64716-64719, varp 64705-64709. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: NPC-keuze, tegel, drops, wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Naar 2396, 5084: Jad staat er; vechten met de drie stijlen; doden geeft loot.
