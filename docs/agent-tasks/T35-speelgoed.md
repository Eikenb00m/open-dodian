# T35: Speelgoed en novelty-combinaties van Dodian

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De grappige items van Dodian doen wat ze op Dodian deden: speelgoed met een actie, de
partyhat-combinaties en het verven van capes.

## Hoe het op Dodian werkt

Bronnen in `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/item/cosmetic/`:

- `ToyItemContent.kt`, optie 2 van het item:
  - 13203: een willekeurige van 9 zinnen als chatbericht ("You are easily the spunkiest warrior
    alive!" enz.; neem de lijst letterlijk over);
  - 4566 (rubber chicken): speelt animatie 1835 af.
- `NoveltyItemCombinations.kt`:
  - `handlePartyhatCombos`: combinaties met items 962, 11862 en 11863 (met en zonder knife);
    lees de exacte regels, slots en meldingen in het bestand.
  - `handleCapeDyes`: een kleurstof op een cape geeft de cape in die kleur; de paren staan in het
    bestand.
  - `handleShinyKey`: **niet** doen, dat zit al in T37 (`content/other/dodian-keys`).

## Wat er al is

- Item-op-item: `onOpHeldU` of `onItemOnItem` (zie `content/skills/smithing/.../rockshell/RockShellArmourScript.kt`).
- Optie 2 van een item: `onOpHeld2`.
- Item-gamevals: zoek de namen bij de id's in `.data/gamevals-binary/gamevals.dat` (`naam=id`).
- Bestaand gedrag upstream: kijk of 4566 (rubber chicken) of de capes al een handler hebben
  (`grep -rn` op de gameval); dan niet dubbel binden en melden.

## Wat de agent moet doen

1. Nieuwe module `content/other/novelty-items/` (zelfde `build.gradle.kts` als `content/other/yell`).
2. De twee speelgoed-acties. Zet de 9 zinnen niet als Kotlin-lijst maar als cache-data (een enum
   int → string in een pack), volgens `AGENTS.md`.
3. De partyhat-combinaties en de cape-kleuren zoals op Dodian, met de paren als cache-data.
4. Tests (verplicht, want items verplaatsen): elke combinatie haalt precies de juiste items weg en
   geeft het juiste terug; met een vol inventaris of zonder knife verandert er niets; totalen vóór
   en na kloppen.

## Buiten deze taak

- Shiny keys (T37), Party Room (T28, later).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Gebruik alleen: enum 64455-64459. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke items, welke combinaties, wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Met `::item`: optie 2 op 13203 (een zin in de chat) en op de rubber chicken (dans); een partyhat-
combinatie; een cape verven.
