# T37-B: Sleutels: strange floor, crystal-deur en de shiny key craften

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Drie besluiten van de gebruiker (3 december) over de sleutels van T37 uitvoeren.

## Besloten

1. **Strange floor in Taverley Dungeon:** 70 Agility plus de crystal key, zoals Dodian (nu 80, OSRS).
2. **Dubbele deur op 2907, 9698 (Taverley Dungeon):** Dodian vroeg een crystal key en slayer 120,
   onhaalbaar. **De deur blijft dicht**: niemand komt erdoor, met een passende melding (kijk of
   Dodian een tekst had; anders de standaard "This door is locked.").
3. **Shiny key craften:** red key, orange key, yellow key en de crystal key samen worden één shiny
   key, bij **90 Crafting**. Alle vier verdwijnen. De shiny key blijft daarna doen wat hij doet
   (opwaarderen, zie `ShinyKeys.kt`).

## Wat er al is

- `content/other/dodian-keys/`: `DodianKeys.kt` (de sleutel-gamevals, waaronder `SHINY`),
  `ShinyKeys.kt` + `ShinyKeyScript.kt` (opwaarderen, crystal-helften samenvoegen bij 60 Crafting,
  inventaris-plus-bank-check), `ShinyKeysTest.kt`, enum `dodian_keys.toml`.
- Strange floor: `content/skills/agility/pack/.../shortcut/AgilityShortcutCrossings.kt`, rij
  `dbrow.agility_shortcut_taverley_strange_floor`; de crystal key-eis die T37 erbij zette (zoek in
  `content/skills/agility` en `content/other/dodian-keys` naar de crystal key).
- De deur op 2907, 9698: zoek wat T37 ermee deed (`docs/agent-tasks/T37-sleutels.md`, verslag) en
  `gradlew :or-cache:dumpLocs -Plocs=2905:9696:2909:9700` voor de loc (alleen lezen; dumpLocs mag,
  het start de server niet).

## Wat de agent moet doen

1. Het agility-level van de strange floor naar 70, alleen voor de Taverley-vloer.
2. De deur dicht met een melding (geen open-variant, geen doorgang).
3. Het craft-recept: kies een logische trigger (een van de vier sleutels op een andere gebruiken),
   check 90 Crafting ("You need 90 crafting to ..."), check dat alle vier in de **inventaris**
   zitten, haal ze weg en geef de shiny key. Een melding bij succes in Dodian-stijl.
4. Tests (verplicht, items verplaatsen): alle vier aanwezig → precies vier weg en één shiny key
   erbij; één ontbreekt of te laag Crafting → niets verandert; totalen vóór en na kloppen.

## Buiten deze taak

- Andere sleutel-eisen; T22-D.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

enum 64570-64574 (alleen als je data toevoegt). Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: per punt wat je deed en wat een cache-build of freshCache nodig heeft.

## Test in de client (door de hoofdchat)

Strange floor met 70 Agility en crystal key: erover. De deur op 2907, 9698: dicht met melding. De
vier sleutels met `::item` en 90 Crafting: één shiny key.
