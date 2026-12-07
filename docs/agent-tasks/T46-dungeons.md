# T46: Yanille- en Taverley-dungeon zoals Dodian

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bugs:** B17, B23, B24, B25

## Doel

- B24/B25: de agility-obstakels in de Yanille- en Taverley-dungeon geven geen agility-XP.
- B23: de shiny key werkt op de sleutelplekken in de Yanille-dungeon.
- B17: in de Taverley-dungeon kom je alleen met een crystal key op de hogere delen.

## Hoe het op Dodian werkt

Zoek het op in `../ub3r-monorepo/game-server` (grep op objectnamen, coördinaten en item-ids):
de agility-obstakels in beide dungeons (welke level-eis, welk bericht, geen XP), de deuren/plekken
waar de shiny key op werkt, en welke doorgang in de Taverley-dungeon een crystal key vraagt.
Schrijf in `T46-resultaat.md` per punt wat Dodian doet, met bestand en regel, voordat je bouwt.
Is iets op Dodian anders dan de bug zegt, beschrijf het en bouw het Dodian-gedrag.

## Wat er al is

- `content/areas/city/yanille/src/main/kotlin/.../YanilleDungeonObstacles.kt`,
  `YanilleDungeonDoorScript.kt`, `YanilleAgilityDungeonStairs.kt`.
- Taverley-dungeon: zoek in `content/areas/city/taverley` en `content/skills/agility`
  (shortcuts geven XP via de agility-module; zoek waar die obstakels hun XP krijgen).
- Sleutels: `content/other/dodian-keys` (`KeyedNpcs.kt`, `dodian_keys.toml`), en de sleutelcheck in
  de deuren van de Yanille-dungeon.
- `gradlew :or-cache:dumpLocs -Plocs=loc.naam` toont waar een loc staat.

## Wat de agent moet doen

1. Onderzoek (zie hierboven), resultaat in `T46-resultaat.md`.
2. Haal de XP weg bij precies de obstakels in deze twee dungeons; shortcuts elders houden hun XP.
3. Laat de shiny key werken waar Dodian dat doet, met de bestaande sleutelcheck.
4. Crystal-key-eis voor de Taverley-dungeon zoals Dodian.
5. Tests waar `AGENTS.md` ze vraagt (bijvoorbeeld als een sleutel verbruikt wordt).

## Eigen id's

loc 64944-64949, varbit 64600-64604, varp 64600-64604 (controleer vrij met grep in de
`gamevals.toml`'s).

## Buiten deze taak

Niet aankomen: `YanilleShops.kt`, `yanille_shops.toml`, `WizardDistentor.kt` en
`.data/raw-cache/map/npcs/yanille.toml` (T45 werkt daar). Geen cache-build, server of commit.

## Klaar als

- [ ] Modules compileren, tests slagen.
- [ ] `T46-resultaat.md` met het Dodian-gedrag en wat er veranderd is.

## Test in de client (door de hoofdchat)

Obstakels nemen zonder XP-drop; shiny key op een sleutelplek; Taverley-doorgang zonder en met
crystal key.
