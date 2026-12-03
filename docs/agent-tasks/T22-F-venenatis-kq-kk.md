# T22-F: Venenatis, Kalphite Queen en Kalphite King

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De drie "nieuwe" Dodian-bosses staan in de wereld en vechten zoals op Dodian: elk maar met één
aanvalsstijl te raken, slayer 88, aanval op twee doelen, en drops die rollen op schade.

## Hoe het op Dodian werkt

Rijen in `docs/agent-tasks/T22-resultaat.md`, bron `../ub3r-monorepo/game-server` (`Npc.java` ~490-560,
`PlayerAttackCombat.kt`, `NpcLifecycle.kt` `handleNewBossLoot`):

| Boss | Dodian | Stijl | Gedrag |
|---|---|---|---|
| Venenatis | 6610 op 3220, 9933; a160 d250 s170 hp900 mg666 | alleen magie | 2 doelen; 1 op 6 melee (anim 5327), anders aarde-magie (gfx 164/165) |
| Kalphite Queen | 4303 op 3483, 9492; a180 d250 s290 hp900 rg240 | alleen melee | 2 doelen; 1 op 6 magie/ranged-straal (gfx 288/6240) |
| Kalphite King | 4304 op 1711, 9845; a1 d250 s66 hp900 rg290 mg1666 | alleen ranged | 2 doelen; 1 op 6 magie (gfx 279-281) |

- Melding als je met de verkeerde stijl aanvalt: lees de Dodian-tekst ("can only be harmed by melee"
  enz.).
- Loot: `handleNewBossLoot`: elke speler met schade krijgt een kans `0.1 + schade/maxHp`, minstens
  15%, op een roll. Lees de functie voor de exacte regels.
- Drops: geen in de Dodian-SQL. Gebruik de upstream OSRS-droptabel als die er is (Venenatis, KQ);
  voor de KK een redelijke tabel op basis van de KQ. Meld wat je koos.
- Slayer 88 staat al in `enum.dodian_slayer_attack_levels` voor Venenatis en de KQ (T17-B). Voeg de
  Kalphite King toe zodra hij een gameval heeft.

## Wat er al is

- Upstream `npc.venenatis` (met killcount en HP-balk). `npc.swan_kalphite_1`/`_2` zijn de KQ-vormen
  (T17-B gebruikte ze). Een Kalphite King bestaat niet in de cache-configs: maak een eigen NPC die
  een passend model erft (bijvoorbeeld de KQ), met naam "Kalphite King".
- Kill-meldingen: `content/other/boss-kills` (`enum.dodian_bosses`); voeg de drie toe als Dodian ze
  meldde (zie `BossKillBroadcast` en T22-C).
- Voorbeelden: `content/bosses/head-mourner`, `content/bosses/dwayne`.
- Spawns: `.data/raw-cache/map/npcs/*.toml` (kies het bestand van het gebied).

## Wat de agent moet doen

1. Gamevals kiezen, de KK als eigen NPC; spawns op de Dodian-tegels (controleer met dumpLocs of de
   tegel in OSRS beloopbaar is; zo niet een tegel ernaast, en meld het).
2. Stijl-beperking, twee-doelen-aanval met de speciale aanval, loot-roll op schade.
3. Module `content/bosses/dodian-kalphites-venenatis` (of per boss).
4. Tests: stijl-check, de loot-kans per speler, wie een roll krijgt.

## Buiten deze taak

- Andere bosses; het KQ-gevecht van OSRS (twee fases) hoeft niet.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

npc 64700-64709, enum 64712-64715, varp 64700-64704. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: NPC-keuzes, tegels, drops, wat een cache-build of freshCache nodig heeft.

## Test in de client (door de hoofdchat)

Elke boss: met de verkeerde stijl de melding; met de goede stijl vechten; doden geeft drops.
