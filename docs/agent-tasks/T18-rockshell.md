# T18: Rock-shell armour smeden

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Net als op Dodian kun je met 60 Smithing en een hammer rock-shell armour maken van de rock-shell
stukken.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/skill/smithing/rockshell/`:

- Twee rock-shell stukken op elkaar gebruiken (items 6157, 6159, 6161) opent een keuzemenu
  "What would you like to make?": Head, Body, Legs, Boots, Gloves.
- Eisen: Smithing 60 en een hammer (2347). Anders: "You need level 60 smithing to do this." of
  "You need a hammer to handle this material."
- Recepten (elk 1 stuk):

  | Keuze | Kost | Geeft |
  |---|---|---|
  | Head | 6161 + 6159 | 6128 (rock-shell helm) |
  | Body | 6157 + 6159 + 6161 | 6129 (rock-shell plate) |
  | Legs | 6159 + 6157 | 6130 (rock-shell legs) |
  | Boots | 6161 + 6159 | 6145 (rock-shell boots) |
  | Gloves | 6161 + 6161 | 6151 (rock-shell gloves) |

- Na het maken: speler zegt "I just made Rock-shell head." (enz.); ontbreekt iets: "I need the
  following items: ...". Geen XP.

## Wat er al is

- Upstream Smithing in `content/skills/smithing/`; voorbeeld van item-op-item met een keuze:
  zoek een `onOpHeldU`/`onItemOnItem` met een `choice`-dialoog in `content/skills/crafting`.
- De gamevals van de items (namen opzoeken via de id's hierboven in de cache-gamevals).

## Wat de agent moet doen

1. Script in `content/skills/smithing` (eigen bestand, bijvoorbeeld `RockShellArmourScript.kt`).
2. Item-op-item voor elke combinatie van de drie stukken, met het keuzemenu en de eisen hierboven.
3. De recepten als data: een kleine dbtable of enum in de smithing-pack (keuze → onderdelen →
   product), niet als Kotlin-tabel. Gamevals voluit.
4. Tests (verplicht, want items verplaatsen): elk recept haalt precies de juiste stukken weg en
   geeft één product; zonder hammer of onder level 60 verandert er niets; ontbrekend onderdeel:
   niets weg; vol inventaris kan hier niet misgaan (je verliest altijd minstens één slot), maar
   test dat het totaal klopt.

## Buiten deze taak

- Waar de stukken vandaan komen (drops): blijft zoals het is.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.

## Test in de client (door de hoofdchat)

Met `::item` de stukken en een hammer: elk van de vijf onderdelen maken; daarna zonder hammer en
met een account onder level 60.
