# T22-E: Speciale aanvallen van de Dodian-bosses

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Zes Dodian-bosses krijgen hun eigen aanval of boost van Dodian, bovenop hun OSRS-stats.

## Hoe het op Dodian werkt

Rijen in `docs/agent-tasks/T22-resultaat.md`, bron `../ub3r-monorepo/game-server/src/main/java/.../Npc.java`
(regels ~1105-1290):

| Boss | Gameval | Dodian-gedrag |
|---|---|---|
| Abyssal Guardian | `npc.abyssal_pyramid` | Magie 1 op 5: maxHit × magic, anim attackEmote+1, gfx 89 |
| Ice Queen | `npc.ice_queen` | Magie 1 op 6, anim 1979, gfx 369 |
| Black Demon | `npc.grandtree_blackdemon` | Magie 1 op 6, anim 69, gfx 381 |
| Ungadulu | `npc.ungadulu_good` | Ranged 1 op 4 met de ranged-maxhit, anim 1978, gfx 180, en een snare van 5 ticks |
| Dagannoth Prime | `npc.dagcave_magic_boss` | Zelfboost 1 op 5 bij magic op/onder de helft ("Rawr!", +60 attack en magic); 1 op 5 een ranged-schot (anim 2854, gfx 406) |
| Nechryael (boss) | `npc.slayer_nechryael` | Zelfboost 1 op 6 bij attack op/onder de helft: "I HAVE AWAKEN!", +40 op 3 stats. **Niet** `npc.slayer_nechryael_spawn` |
| Mithril Dragon | `npc.brut_mithril_dragon` | Vuuradem 1 op 6 (0-50, anim 82, gfx 438) |

Dodian-anim- en gfx-ids horen bij een oude cache: zoek de OSRS-gameval met hetzelfde effect
(`seq.*`, `spotanim.*`), en kies een passende als de id niet overeenkomt. Leg elke keuze uit.
Heeft OSRS voor een boss al hetzelfde gedrag (bijvoorbeeld drakenvuur bij de Mithril Dragon), neem
het dan niet dubbel over en meld het.

## Wat er al is

- Voorbeelden van eigen aanvallen en boosts: `content/bosses/head-mourner`, `content/bosses/dwayne`.
- Sleutel- en slayer-eisen zijn klaar (T37, T17-B); de Jungle Demon zit in T22-D.

## Wat de agent moet doen

1. Per boss het gedrag hierboven, in een nieuwe module `content/bosses/dodian-specials` (of per
   boss een eigen; kies één lijn).
2. Kansen en getallen als constanten of cache-data volgens `AGENTS.md`.
3. Tests voor de eigen logica (boost-voorwaarden, snare-duur, kansen).

## Buiten deze taak

- San Tojalon, Black Knight Titan, Jungle Demon (T22-D), Venenatis/KQ/KK (T22-F), Jad (T22-H), drops.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

enum 64708-64711. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: per boss wat er gebouwd is (en wat niet, met reden), welke anims/gfx gekozen.

## Test in de client (door de hoofdchat)

Per boss een paar minuten vechten: de speciale aanval of boost verschijnt.
