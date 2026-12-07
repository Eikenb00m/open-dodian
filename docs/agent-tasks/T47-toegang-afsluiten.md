# T47: plekken afsluiten en kleine wereld-fixes

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bugs:** B6, B7, B15, B18

## Doel

- B6: de teleports boven in de Magic Tower (Wizards' Tower) doen voorlopig niets; de objecten heten
  "Portal" en zeggen bij klikken iets als "The portal doesn't seem to be working right now."
- B7: de rockslide op Ice Mountain is te mijnen of te passeren met Mining 40, alleen voor de speler die
  het doet (de steen verdwijnt niet voor anderen).
- B15: de banker in de Legends' Guild weg (er is een bank boven).
- B18: Cerberus' lair is dicht met "It looks scary in there, you better stay out for now."

## Hoe het op Dodian werkt

Kijk in `../ub3r-monorepo/game-server` of Dodian iets met deze plekken doet (Ice Mountain-rockslide,
Legends' Guild-spawns). Waar Dodian niets heeft, geldt de beschrijving hierboven.

## Wat er al is

- Wizards' Tower: `content/areas/` (zoek "wizards_tower"/"magic tower"); disabled teleports elders
  heten "Unknown Teleport" (zie `content/skills/magic/spell-teleports` en `dodian_teleports.toml`).
- Rockslides: zoek bestaande rockslide-code (`grep -rni rockslide content`); OSRS heeft rockslides
  die je met een pickaxe opruimt. Per-speler-zicht: kijk hoe andere content een loc alleen voor één
  speler verandert, en anders gewoon: Mining 40 + pickaxe → speler loopt erdoor (forceMove/teleport
  naar de andere kant), de steen blijft staan.
- Legends' Guild-banker: spawn in `.data/raw-cache/map/npcs/ardougne.toml` (zoek een banker rond
  2720-2740, 3370-3385). Weghalen uit de spawnlijst.
- Cerberus: zoek de ingang (`grep -rni cerberus content`, of de loc bij Taverley-dungeon).
- `gradlew :or-cache:dumpLocs -Plocs=loc.naam` toont waar een loc staat.

## Wat de agent moet doen

Per bug: zoek de loc/npc, bouw de fix in de module waar die plek hoort, noteer in
`T47-resultaat.md` wat je deed (bestanden, gamevals, spawns).

## Eigen id's

loc 64955-64959, npc 64976-64980 (controleer vrij).

## Buiten deze taak

Niet aankomen: `content/areas/city/yanille`, `content/skills/runecrafting`, de shops van T45.
Geen cache-build, server of commit.

## Klaar als

- [ ] Modules compileren; `T47-resultaat.md` klaar.

## Test in de client (door de hoofdchat)

Klik op een tower-portal; rockslide met en zonder 40 Mining; geen banker in de guild; Cerberus-ingang
geeft de melding.
