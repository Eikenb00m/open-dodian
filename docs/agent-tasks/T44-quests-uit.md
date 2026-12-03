# T44: OSRS-quests uitzetten

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Net als op Dodian zijn er geen OSRS-quests: de quest-scripts starten niet, terwijl alles wat
"quest voltooid?" vraagt gewoon blijft werken (zoals nu, met `assume-completed`).

## Hoe het op Dodian werkt

Dodian heeft geen OSRS-quests. Op 2 december 2026 is besloten ze hier ook uit te zetten: de
grondspullen en NPC-spawns die quests nodig hebben, zijn al weg (Dodian-spawns, geen grondspullen).

## Wat er al is

- `content/quest/`: de quests zelf in `org.rsmod.content.quest.area.*` (baxtorianfalls, draynor,
  falador, goblinvillage, lumbridge, misthalin, morytania, rimmington, varrock, wizardstower) en
  de quest-manager in `org.rsmod.content.quest.manager` (QuestRequirements, quest-journal enz.).
  **De manager moet blijven**: `MagicRuneManager`, teleports, crafting en andere code vragen via
  `QuestRequirements` of een quest klaar is.
- Delen van quests staan ook in area-modules, bijvoorbeeld de Ernest the Chicken-puzzels in
  `content/areas/city/draynor/` (`ErnestLeverPuzzle`, `ErnestGateClearance`, `DraynorManor*`).
- `game.yml`: `gameplay.quest-requirements.mode: assume-completed` (blijft zo).
- `server/app/.../GameServer.kt`: slaat scripts al over die bij een andere world type horen
  (`resolveScriptContext`, melding "Skipped N plugin script(s) scoped to other world types").
  Daar hoort ook het uitzetten van quest-scripts.
- Ter inspiratie: de eerdere poging `../Dodian-OpenRune-Server` had `DodianScriptFilter` met een
  lijst uitgeschakelde packages (`.data/dodian/disabled-content.toml`).
- Twee tests falen nu omdat de quest-data weg is:
  - `content/areas/city/draynor/src/test/.../ErnestNativePuzzleTest.kt` (zoekt de oil can op de grond);
  - `content/quest/src/test/.../childrenofthesun/GuardTailTest.kt` (zoekt
    `.data/raw-cache/map/npcs/varrock_children_of_the_sun.toml`).

## Wat de agent moet doen

1. Voeg aan `ServerConfig` (`api/server-config`) een lijst toe, bijvoorbeeld
   `disabled-script-packages`, met een KDoc, en documenteer hem in `game.example.yml`.
2. Laat `GameServer` scripts overslaan waarvan de class in zo'n package (of een sub-package) zit,
   op dezelfde plek als het world-type-filter, met een eigen telling in het log
   ("Skipped N plugin script(s) in disabled packages"). Geldt ook voor scripts die later
   herladen worden (`ExternalPluginLoader.scriptContextResolver`).
3. Inventariseer welke scripts bij quests horen:
   - alles onder `org.rsmod.content.quest.area`;
   - quest-scripts in area-modules (zoek op quest-varps/-varbits, `QuestRequirements`, quest-npc's
     en de naam van de quest). Zet die in een eigen sub-package (bijvoorbeeld
     `org.rsmod.content.areas.city.draynor.quest`) als ze nu tussen gewone gebiedscode staan, zodat
     één package-regel ze uitzet. Verplaats geen code die ook buiten de quest gebruikt wordt.
4. Zet in `game.example.yml` een voorbeeld en in een nieuwe sectie in `DODIAN.md`-stijl (in
   `docs/dodian-roadmap.md` hoofdstuk 1 hoeft niet, dat doet de hoofdchat) welke packages voor
   Dodian uit moeten. De echte `game.yml` is gitignored: geef de regel die de hoofdchat daar moet
   zetten.
5. Zet de twee falende tests uit met `@Disabled("OSRS quests are switched off on Dodian, see
   docs/agent-tasks/T44-quests-uit.md")`. Zet geen andere tests uit.
6. Schrijf een unit test voor het filter: een script in een uitgeschakeld package start niet, een
   script erbuiten wel, en een sub-package telt mee.

## Buiten deze taak

- De quest-manager, `QuestRequirements` en het quest-journal blijven werken.
- Geen quest-code verwijderen: alleen uitzetten, zodat het later terug kan.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Alles compileert (`gradlew classes testClasses integrationClasses`).
- [ ] De nieuwe filtertest slaagt; de twee quest-tests staan op `@Disabled` met de reden.
- [ ] Een lijst van de uitgeschakelde packages en van elk verplaatst script (oud en nieuw package).
- [ ] De regel voor `game.yml`.

## Test in de client (door de hoofdchat)

1. In het serverlog staat "Skipped N plugin script(s) in disabled packages".
2. Een quest-NPC of quest-object (bijvoorbeeld Ernest's deur in Draynor Manor) doet niets meer
   of geeft "Nothing interesting happens".
3. Teleports, spells en crafting die een quest vragen, werken nog (quests tellen als voltooid).
