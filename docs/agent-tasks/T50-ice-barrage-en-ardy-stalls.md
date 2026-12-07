# T50: Ice Queen-barrage en de kraampjes in Ardougne

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bugs:** B8, B10

## Doel

- B8: de Ice Barrage van de Ice Queen landt op de speler zoals een echte Ice Barrage: de gfx start
  bij de voeten van de speler en zweeft niet halverwege.
- B10: de thieving-kraampjes in Ardougne werken (stelen, loot, XP, respawn van het kraampje, de
  wachten die je betrappen), zoals Dodian/OSRS.

## Hoe het op Dodian werkt

Kraampjes: zoek in `../ub3r-monorepo/game-server` hoe Dodian de Ardougne-kraampjes doet (grep
"stall", "baker", "silk", "gem stall") en welke level/XP/loot ze geven. Noteer in
`T50-resultaat.md`. De Yanille-kraampjes werken al: vergelijk wat daar anders is.

## Wat er al is

- Ice Queen: zoek haar combat-script (grep "ice_queen" in `content/`). Vergelijk de spotanim/height
  met hoe de speler-spell Ice Barrage het doet (`content/skills/magic` of `api/combat`): de hit-gfx
  hoort op hoogte 0 op de speler, niet als projectiel met een hoogte.
- Kraampjes: `content/skills/thieving` (`ThievingTables.kt` en de stall-code); Yanille-kraampjes
  staan in de roadmap als werkend. Zoek waarom de Ardougne-locs niet reageren (verkeerde loc-namen?
  `gradlew :or-cache:dumpLocs -Plocs=loc.naam` toont waar ze staan).

## Wat de agent moet doen

1. B8 fixen in het Ice Queen-script.
2. B10: onderzoek, oorzaak in `T50-resultaat.md`, dan fixen. Tests als de loot-tabellen of
   item-flow geraakt worden (zie `AGENTS.md`).

## Eigen id's

Geen nodig; als toch: projanim 64615-64619 (controleer vrij).

## Buiten deze taak

Geen andere bosses of spells aanpassen. Geen cache-build, server of commit.

## Klaar als

- [ ] Compileert, tests slagen; `T50-resultaat.md` met de oorzaken.

## Test in de client (door de hoofdchat)

Ice Queen bevechten en de barrage zien landen; in Ardougne van elk kraampje stelen.
