# T46: resultaat

Bron: `../ub3r-monorepo/game-server/src/main` (hieronder `Dodian`).

## Wat Dodian doet

| Punt | Dodian | Bestand |
|---|---|---|
| Yanille-dungeon obstakels | Pipe (object 23140) vraagt de orange key (1544), meldt "You need a orange key to use this pipe!". Geen Agility-level, geen XP: het is een `transport`. Monkey bars en ledge zitten in `skill/agility/Agility.kt` (regel 603: orange key, regel 661: yellow key), ook zonder XP-eis. | `objects/travel/PassageObjectContent.kt` r.18-31, `skill/agility/Agility.kt` r.603, 661 |
| Yanille-rubble | `15656` en `23564` zijn kale `transport`-aanroepen: geen eis en geen XP. | `PassageObjectContent.kt` r.34-41 |
| Taverley-dungeon pipe en strange floor | Object 16509 (pipe, 2886/2892, 9799) en 16510 (strange floor, 2880/2878, 9813): `checkItem(989)` (crystal key, ook in de bank) en 70 Agility, daarna `transport`. Geen XP. | `PassageObjectContent.kt` r.66-85 |
| Taverley-dungeon poort | Object 2623 op (2924, 9803): zonder crystal key "You need the crystal key to enter" en "The crystal key is made from 2 crystal pieces". Met sleutel gaat de poort open. | `PassageObjectContent.kt` r.130-138 |
| Taverley-deur 2907/2908, 9698 | Crystal key en 120 Slayer (blijft dicht, T37-B). | `PassageObjectContent.kt` r.108-129 |
| Shiny key (item 85) | Werkt alleen als item-op-item op een red/orange key of een kristalhelft (`NoveltyItemCombinations.handleShinyKey`). Nergens wordt de shiny key als sleutel geaccepteerd bij een deur, trap of obstakel: alle checks zijn `checkItem(1543/1544/1545/989)`. | `item/cosmetic/NoveltyItemCombinations.kt` r.32-80 |

## Wat er gebouwd is

- B24 (Yanille-dungeon): de obstakels in `YanilleDungeonObstacles.kt` gaven al geen XP. De enige XP
  zat in de rubble die de Agility-module serveert (`rubbleUp`, 60). Die is weg; de rubble houdt de
  67-Agility-eis van OSRS.
- B25 (Taverley-dungeon): `dbrow.agility_shortcut_taverley_pipe` (100) en
  `dbrow.agility_shortcut_taverley_strange_floor` (125) staan nu op `xp = 0`. De crystal-key-eis
  (`REQUIREMENT_OWNED`) stond er al in. Shortcuts elders houden hun XP.
- B17 (Taverley-dungeon): de poort op (2924, 9803) (`loc.deepdungeondoor`) was een kale
  map-transport die voor iedereen openging. Nieuw: `TaverleyDungeonCrystalGate.kt` eist de crystal
  key (inventaris of bank, via `holdsKey`) met de Dodian-meldingen, en zet je over de poort. Taverley
  kreeg daarvoor een dependency op `dodian-keys`.
- B23 (shiny key): Dodian laat de shiny key nergens als sleutel werken, alleen item-op-item op de
  sleutels. Dat is al zo in `ShinyKeyScript.kt` (en getest in `ShinyKeysTest`), dus er is niets
  veranderd. Zie de open vraag.

## Open vraag

B23 zegt "werkt niet op key-plekken". Op Dodian werkt de shiny key daar ook niet. Wil je dat de shiny
key de red/orange/yellow/crystal key vervangt bij deuren, trappen en obstakels (een master key),
dan wijkt dat af van Dodian: zeg het, dan is het één kleine aanpassing in `DodianKeys.holds`.

## Test in de client

Obstakels in beide dungeons nemen zonder XP-drop; Taverley-poort (2924, 9803) zonder en met crystal
key; shiny key op een red key.
