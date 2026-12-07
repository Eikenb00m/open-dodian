# T49 resultaat: slayer-monsters alleen met taak

## Hoe het op Dodian werkt

Bron: `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/combat/CombatPlayerExtensions.kt`,
`checkSlayerTask` (regel 53-72), met de lijst in `skill/slayer/SlayerData.kt` (`SlayerTaskDefinition`,
vlag `slayerOnly`).

- Bericht: `You need a slayer task to kill this monster.`
- Aanval geweigerd als het monster `slayerOnly` is en de speler niet precies die taak heeft
  (`taskOrdinal`) of er geen kills meer over zijn (`remainingAmount <= 0`).
- Uitzondering: mummies (npc 950) in de Key dungeon (x 2559-2622, z 9475-9534) mogen zonder taak.
- Een slayer-level telt daar apart mee (`slayerLevelRequired`, regel 27-50: 86, 88, 65, 45, 25); dat
  deed T17-B al, deze taak raakt dat niet.
- Alleen-met-taak: Crawling Hands, Pyrefiends, Death Spawns, Jellies, Head Mourners, Chaos Dwarves,
  Lesser Demons, Mummies, Greater Demons, Berserk Barbarian Spirits, Mithril Dragons, Bloodveld,
  Gargoyles, Aberrant Spectres, Skeleton Hellhounds, TzHaar-Ket, Abyssal Demons, Black Demons (npc 1432).
  Niet: Hill/Fire/Ice Giants, Druids, Green/Blue Dragons en de boss-taken.

## Wat er gebouwd is

- Enum `enum.dodian_slayer_only_npcs` (NPC naar taak-id uit `dbtable.slayer_dodian_tasks`) in
  `content/skills/slayer/pack/.../dodian_slayer.toml`. Het zijn de NPC's die Dodian spawnt, onder hun
  OSRS-naam (dezelfde namen als de drop-overrides in `drops/tables/overrides/dodian`).
- `requirements/SlayerTaskOnlyGate.kt`: hook die weigert met het Dodian-bericht als
  `varp.slayer_target` niet de taak van dat monster is of `varp.slayer_count` 0 is. Mummies in de Key
  dungeon (`KeyedNpcs.inKeyDungeon`) zijn vrij. Aangemeld in `SlayerModule`.
- Test: `SlayerTaskOnlyGateTest` (zonder taak, juiste taak, andere taak, afgeronde taak, mummy in de
  Key dungeon, en de enum in de cache).

## Id's

enum 64610 (`dodian_slayer_only_npcs`) in `content/skills/slayer/src/main/resources/gamevals.toml`.

## Let op

- Cache-build nodig (`buildCache`), daarna `:api:generated:clean :api:generated:compileKotlin`: de
  enum-accessor `DodianSlayerEnums.dodian_slayer_only_npcs` bestaat pas daarna.
- De taken 200-213 (Death Spawns, Head Mourners, Mummies, BBS enz.) hebben geen NPC-param
  `slayer_task_id`, dus `SlayerTaskCredit.counts` telt hun kills niet. Dat bestond al; deze check
  kijkt alleen naar `varp.slayer_target` en laat die taken dus wel toe. Telt een kill op zo'n taak niet
  af, dan is dat een aparte bug.
