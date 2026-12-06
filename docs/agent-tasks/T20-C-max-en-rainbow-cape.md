# T20-C: Max cape en rainbow cape bij Mac

**Model:** Haiku · **Status:** 🧪 testen in de client

## Doel

Mac in de Legends' Guild (`npc.mac`, 2735, 3370) verkoopt twee capes:

- de **max cape** (met hood), zoals in OSRS: 99 in elke skill die meetelt;
- de **rainbow cape** (`obj.pride24_cape`) voor pure skillers: 99 in elke niet-combat-skill, terwijl
  de combat-skills nooit getraind zijn.

Besloten door de gebruiker op 6 december 2026.

## Welke skills meetellen

Voor nu tellen **Construction, Sailing, Hunter en Farming nergens mee**.

| Groep | Skills |
|---|---|
| Combat | Attack, Strength, Defence, Hitpoints, Ranged, Prayer, Magic |
| Niet-combat (rainbow) | Cooking, Woodcutting, Fletching, Fishing, Firemaking, Crafting, Smithing, Mining, Herblore, Agility, Thieving, Runecrafting |
| Slayer | Telt mee voor de max cape. Niet voor de rainbow cape: Slayer train je alleen met combat. |

- **Max cape:** 99 in alle 20 skills (combat + niet-combat + Slayer), dus totaal 1980.
- **Rainbow cape:** 99 in alle 12 niet-combat-skills. Daarnaast Attack, Strength, Defence, Ranged,
  Prayer en Magic op level 1, en Hitpoints op 10. Slayer wordt niet gecontroleerd.

Een speler kan nooit voor beide tegelijk in aanmerking komen.

## Wat er is

- Laatste goede versie op `main` (commit `d14554e37`):
  - `content/other/skillcapes/src/main/kotlin/org/rsmod/content/other/skillcapes/MacScript.kt`
    (dialoog, keuze, koop, hood via `onOpNpcU`);
  - `MaxCape.kt` (`MAX_STATS`, `hasMaxTotal`, `buyMaxCape` met een `invTransaction`);
  - tests `src/test/.../MaxCapeRequirementsTest.kt` en `src/integration/.../MaxCapePurchaseTest.kt`.
- Een andere tool (opencode) heeft `MacScript.kt` in de werkmap stukgemaakt. Die wijziging is niet
  gecommit:
  - een `if`-ketting met 99-checks in de dialoog;
  - comments die de code navertellen;
  - een rainbow-pad dat geen cape geeft;
  - een lege `onOpNpcU`, zodat de hood weg is;
  - geen newline aan het eind.

  Gooi die weg: `git checkout -- content/other/skillcapes/src/main/kotlin/org/rsmod/content/other/skillcapes/MacScript.kt`.
  Raak de andere niet-gecommitte bestanden in de repo **niet** aan; die zijn van iemand anders.

## Wat de agent moet doen

1. Zet `MacScript.kt` terug naar `HEAD` (zie hierboven).
2. In `MaxCape.kt`:
   - Haal `stat.farming` uit `MAX_STATS`. Hernoem en splits de lijst gerust, bijvoorbeeld in
     `COMBAT_STATS`, `SKILLING_STATS` en Slayer, en zet hem in `SCREAMING_SNAKE_CASE`.
   - Voeg `Player.qualifiesForRainbowCape()` toe volgens de tabel hierboven.
   - Maak de koop generiek, zodat één transactie beide capes dekt: de max cape met hood, of de
     rainbow cape alleen. Laat de bestaande regel voor het aantal vrije vakjes kloppen voor beide.
     De rainbow cape heeft geen hood: 0 vrije vakjes als de coins precies opgaan, anders 1.
   - De prijs is voor beide `MAX_CAPE_PRICE` (13.370.000).
3. In `MacScript.kt` biedt de dialoog de cape aan waar de speler recht op heeft:
   - max cape: zoals nu;
   - rainbow cape: zelfde opbouw, eigen zin ("I see you have mastered every skill without ever
     lifting a weapon...");
   - geen van beide: "You are quite weak!", zoals nu.

   De hood via `onOpNpcU` blijft alleen voor de max cape werken.
4. Tests (verplicht, er gaan items en coins over de hand):
   - Werk `MaxCapeRequirementsTest` en `MaxCapePurchaseTest` bij voor het nieuwe totaal.
   - Nieuwe gevallen:
     - rainbow-eisen wel en niet gehaald (één combat-skill op 2, Hitpoints op 11, één
       niet-combat-skill op 98);
     - de rainbow cape kopen: precies één cape erbij, precies de prijs eraf, geen hood;
     - een volle inventaris: niets verandert;
     - te weinig coins: niets verandert;
     - twee keer kopen: twee keer betalen en twee capes, nooit een cape zonder betaling.

## Buiten deze taak

- De skillcape-winkel (B12 in `BUGS_TODO.md`).
- Itemnamen in de cache. `pride24_cape` heet in de cache al "Rainbow cape".
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Geen nieuwe id's nodig.

## Klaar als

- [ ] `gradlew :content:other:skillcapes:test :content:other:skillcapes:integration` is groen.
- [ ] Geen overbodige comments (`AGENTS.md`).
- [ ] Verslag: wat er veranderd is en de uitkomst van de tests.

## Test in de client (door de hoofdchat)

1. Zet een account met `::` commands op 99 in de 20 skills. Bij Mac kun je de max cape met hood
   kopen voor 13,37M.
2. Een account met de 12 niet-combat-skills op 99 en combat op 1 (Hitpoints 10) krijgt de rainbow
   cape aangeboden.
3. Een account met één combat-level te veel krijgt geen van beide.
