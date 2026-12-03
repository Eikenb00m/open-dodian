# T22-C: Boss kill-meldingen gelijk aan Dodian

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Een boss-kill wordt gemeld voor precies de bosses die Dodian meldde, en de mini-bosses van Dodian
krijgen hun gebiedsmelding.

## Hoe het op Dodian werkt

Zie `docs/agent-tasks/T22-resultaat.md` (vondst 5 en vervolgtaak C) en de originele bron
`../ub3r-monorepo/game-server/src/main/java/net/dodian/uber/game/model/entity/npc/Npc.java`:

- Alleen NPC's met `boss = true` (rond regel 100-140) krijgen een kill-melding; regel ~647 sluit
  daarvan Dagannoth Prime (2266), Black Demon (1432), Head Mourner (5311) en Abyssal Guardian
  (2585) uit.
- Mini-bosses (`miniBoss`, rond regel 142) krijgen een gebiedsmelding, zoals "... the Bandit camp."
  en "... the Pollnivneach." Zoek de exacte tekst en wanneer hij komt (bij spawn of bij kill) op in
  `Npc.java`.

## Wat er al is

- `content/other/boss-kills/` met `pack/src/main/resources/pack/configs/boss_kills.toml`
  (`enum.dodian_bosses` en de killcount-varps).
- Het overzicht per boss, met de OSRS-gameval waaronder hij hier staat: `docs/agent-tasks/T22-resultaat.md`.

## Wat de agent moet doen

1. Haal Dagannoth Prime (`npc.dagcave_magic_boss`), Black Demon (`npc.grandtree_blackdemon`) en
   Abyssal Guardian (`npc.abyssal_pyramid`) uit `enum.dodian_bosses`. De killcount-varps blijven
   (die tellen nog steeds), alleen de melding gaat uit. Controleer of de melding echt alleen uit
   de enum komt; zo niet, meld waar nog meer.
2. Controleer de rest van de enum tegen de `boss = true`-lijst van Dodian; meld bosses die hier
   gemeld worden maar op Dodian niet (en andersom), zonder ze zelf te veranderen behalve de drie
   uit stap 1.
3. De gebiedsmeldingen van de mini-bosses: alleen bouwen voor mini-bosses die hier al gespawnd
   staan. De bandit- en thug-bosses staan nog niet in de wereld (dat is T22-G): schrijf voor hen
   alleen in je verslag wat de melding moet zijn.
4. Geen tests nodig (configuratie).

## Buiten deze taak

- Head Mourner (T22-A), spawns van ontbrekende bosses (T22-G), de boss-arena (wacht op een keuze).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws; de module compileert.
- [ ] Verslag: wat er uit de enum is gehaald, de afwijkingen uit stap 2, en de meldteksten voor T22-G.

## Test in de client (door de hoofdchat)

Na een cache-build een Black Demon doden met `::npc`: geen wereldmelding; een Ice Queen: wel.
