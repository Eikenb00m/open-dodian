# Overdracht: zo werk je mee aan open-dodian

Voor elke AI-agent (of mens) die hier instapt, van welke aanbieder ook. Lees dit na
[`AGENTS.md`](../../AGENTS.md) in de root. Die gaat over de engine en de code-regels. Dit bestand gaat
over het project, de werkwijze en waar het werk nu staat.

**Waar staat welke code, en wat draait er live?** Dat staat in [`docs/overzicht.md`](../overzicht.md),
bijgewerkt op 28 december 2026. Lees dat eerst; het gaat boven de stand hieronder, die van
**5 december 2026** is (`main` op `527504dca`).

## 1. Het doel

open-dodian wordt een **kloon van Dodian** (de oude Ub3r-server), gebouwd op OpenRune: rev 241 (bewust, zie het overzicht),
Kotlin, plugins in `content/`.

- Dodian-inhoud: Yanille als thuis, gratis teleports, de Dodian-bosses, -sleutels, -slayer en -capes.
- XP-rates zoals in OSRS.
- Waar Dodian iets niet heeft, blijft het gewone OSRS-gedrag.

Bronnen om tegen te vergelijken (zusterrepo's naast deze map):

| Pad | Wat |
|---|---|
| `../ub3r-monorepo/game-server` | De originele Dodian-server (`net.dodian.uber.game.*`). Dit is de waarheid voor Dodian-gedrag. |
| `../Dodian-OpenRune-Server` | Een eerdere poging tot een port, met tooling (zie `DODIAN.md` daar). |
| `../uber-osrs-portal` | Website en admin-portaal (Node). Heeft nu niet-gecommit werk van de gebruiker; commit daar niets zonder te vragen. |
| `../Ub3rOn-Central-Server` | Central, in gebruik sinds 16 december. Realm-instellingen (XP-rate, dev-modus, registratie) horen daar. |
| `../dodian-forum`, `../uber-osrs-launcher` | Het forum en de Uberon-launcher. |

## 2. Waar alles staat

| Bestand | Inhoud |
|---|---|
| [`docs/dodian-roadmap.md`](../dodian-roadmap.md) | Het grote overzicht: wat klaar is, wat getest moet worden, wat nog moet. |
| [`docs/agent-tasks/README.md`](README.md) | De takenlijst (T01-T44) met status per taak. |
| `docs/agent-tasks/Txx-*.md` | Eén spec per taak, volgens [`_sjabloon.md`](_sjabloon.md). |
| [`docs/agent-tasks/vragen.md`](vragen.md) | Open vragen aan de gebruiker, en alle besluiten met datum. **Een besluit daar gaat boven een spec.** |
| `docs/*.md` | Hoe systemen werken: `instances.md`, `drops.md`, `doors.md`, `gates.md`, `boss-dsl.md` enz. |

De gebruiker is Nederlandstalig. Praat Nederlands en schrijf docs voor de gebruiker in het Nederlands.
Code, comments en commitberichten blijven Engels.

## 3. Werkwijze

Er zijn twee rollen. Het maakt niet uit welk model of welke aanbieder ze vervult.

**Coördinator** (één tegelijk; praat met de gebruiker):

- Werkt taken samen met de gebruiker uit tot een spec in `docs/agent-tasks/`, en zet vragen in
  `vragen.md`.
- Deelt specs uit aan uitvoerders, met per uitvoerder een eigen id-reeks (zie 4.2).
- Reviewt het resultaat, bouwt de cache, draait de tests, commit en pusht per feature naar `main`.
  Daarvoor heeft de gebruiker toestemming gegeven.
- Test in de client via de MCP van OpenRune-Developer-Tools: zie
  [`docs/client-mcp.md`](../client-mcp.md) voor alle tools, ook zonder MCP-ondersteuning (gewone HTTP). **De gebruiker logt
  zelf in**; voer nooit wachtwoorden of inloggegevens in.

**Uitvoerder** (één spec per uitvoerder; goedkoper model mag):

- Werkt alleen in de bestanden van de eigen taak. Nooit twee uitvoerders op dezelfde bestanden of
  dezelfde nieuwe bestandsnaam. Op 4 december overschreef de ene agent het TOML-bestand van de
  andere in dezelfde module.
- Bouwt de cache niet, start de server niet, commit niet en logt niet in.
- Levert een verslag: wat werkt, wat niet en waarom, welke ids gebruikt zijn, en of er een
  cache-build of freshCache nodig is.

Werk je alleen? Doe dan beide rollen na elkaar: eerst de spec, dan de code, dan review en build.

## 4. Valkuilen (allemaal echt gebeurd)

### 4.1 Cache bouwen

- Komt er iets **bij** in een `-pack` (config, gamevals, spawns)? Draai `gradlew :or-cache:buildCache`.
- Gaat er iets **af** (een param, een blok, een spawn of een enum)? Draai
  `gradlew :or-cache:freshCache`, met de server uit. `buildCache` laat verwijderde dingen staan.
- Ververs daarna de gegenereerde code:
  `gradlew :api:generated:clean :api:generated:compileKotlin`.
- Na het toevoegen van een nieuwe Gradle-module: gebruik `--no-configuration-cache` en verwijder
  `.gradle/configuration-cache`.
- De groepsnaam van gegenereerde enums komt van het gedeelde voorvoegsel. Toen
  `dodian_slayer_attack_levels` erbij kwam, verhuisden alle slayer-enums naar `DodianSlayerEnums`, en
  moesten de imports mee. Zonder gegenereerde accessor kan het ook: `enum<K, V>("enum.naam")`.
- Code die `api/generated` gebruikt, hoort in de eigen content-module en nooit in een gedeelde
  `api/`-module. Anders breekt de hele repo tot de volgende cache-build.

### 4.2 Ids

- Eigen ids staan in `gamevals.toml` van de module, ruim boven wat de cache echt heeft. De foutmelding
  van GameValProvider noemt het echte maximum; `max-ids.toml` liep een keer achter.
- Gebruikte reeksen staan in de specs (kopje "Id-reeks"). Kijk welke vrij zijn voor je een nieuwe
  kiest: `grep` in alle `gamevals.toml` onder `content/`.
- Item-, NPC- en loc-ids van OSRS staan in `.data/gamevals-binary/gamevals.dat`, als `naam=id`-tekst
  in een binair bestand. `.data/gamevals/obj.rscm` heeft alleen eigen ids.

### 4.3 Code

- `onOpHeldU(a, b)` werkt in beide richtingen. Registreer elk paar maar één keer; (a,b) én (b,a)
  laat de server bij het opstarten crashen met "already registered".
- Boss-aanvallen: `NpcAttackHook` voor speciale aanvallen, en `NpcAttackStyleHook` (in `api/combat`)
  voor bosses die alleen bepaalde aanvalsstijlen toelaten.
- Instances (`OsrsInstancing` / `RegionRegistry`) liggen op x ≥ 6400. Random events starten daar
  bewust niet.
- Integratietests waarin items op de grond vallen, hebben `player.observerUUID = 1L` nodig.
- Een dialoogtest moet eerst de npc-pagina doorklikken (`component.chat_left:continue`) en pas dan een
  optie kiezen.

### 4.4 Tests en controle

| Doel | Commando |
|---|---|
| Unit-tests van één module | `gradlew :pad:naar:module:test` |
| Integratietests van één module | `gradlew :pad:naar:module:integration` |
| Alles, vóór een commit | `gradlew test integration --continue` |
| Gamevals | `gradlew :or-cache:checkGamevals`; moet eindigen met "All gameval references resolve" |

## 5. Waar het werk nu staat

Alles hieronder staat op `main`, compileert en de volledige suite is groen. **Nog niets is in de
client getest.** Taken met 🧪 in [README.md](README.md) wachten daarop.

Testlijst voor de client (de stappen staan onderaan elke spec):

| Taak | Wat testen |
|---|---|
| T24-A | Dragon Dungeon. Kost de poort 5 dragon bones (los of noted, uit de inventaris) en is terug gratis? Kom je er niet langs zonder te betalen? Staan er draken vast? |
| T22-F, T22-H | Venenatis (3220, 9933), Kalphite Queen (3483, 9492) en Jad (2396, 5084). Staan ze op een goede tegel? Kloppen de gfx en de schade? |
| T22-D, T22-E | Kloppen de speciale aanvallen en boosts van de bosses? |
| T34, T34-B | `::randomevent <naam>` per event. Ga je naar de kamer, krijg je de beloning één keer, en ga je terug naar je oude tegel? Kom je bij negeren op het plein van Yanille? |
| T38 | Kies They/them in de character designer. Blijft de keuze staan na opnieuw openen en na opnieuw inloggen? |
| T20-B | De Cape Shop in de Legends' Guild, Mac (2735, 3370) en Dori in Edgeville. |
| T37-B | Shiny key: craft uit de vier sleutels (90 Crafting). Crystal key: kristalhelften 2382 en 2383, 60 Crafting. Strange floor (70 Agility). De deur op 2907, 9698 moet dicht blijven. |
| T17-B | Kun je een slayer-monster aanvallen op het Dodian-taaklevel? |
| T12 | De zwarte strook boven het inlogscherm. De portal-kant is nog niet gecommit, zie hieronder. |

Nog open, maar geen spoed:

- De kamer-events van B1 (`EventVisits.kt`) en B2 (`RoomSupport.kt`) hebben elk een eigen manier om
  je bij uitloggen terug te zetten. Die zouden één mechanisme moeten worden.
- Random events: frog tokens inruilen en de emotes van de outfits.
- T12 in `../uber-osrs-portal` (`server/repo/images.js`) committen, als de gebruiker zijn andere werk
  daar heeft afgerond.
- Vragen in [`vragen.md`](vragen.md): de Final Boss-ratten en de Ogre Chieftain moeten eerst in de
  client bekeken worden, en de gebieden van de mini-bosses (T22-G) nagekeken.

Geparkeerd door de gebruiker (niet aan beginnen zonder te vragen):

- T24 (de andere "coming soon"-teleports) en T25-T27 (reizen).
- T28 (Party Room) en T39.
- T40-T43 (portal), samen met de Central Server.

Bewust nooit:

- De anti-bot-melding "You take a rest".
- Dodian-XP-lampen: lampen komen alleen via de Genie.
- Het casino. (Duels zijn op 11 december 2026 alsnog gekozen: T30.)
- De Kalphite King.

## 6. Een nieuwe taak oppakken

1. Lees de roadmap, `README.md` en `vragen.md`. Een besluit in `vragen.md` wint.
2. Bestaat er nog geen spec? Schrijf er een volgens `_sjabloon.md`, met de ids die je gaat gebruiken.
   Zoek het Dodian-gedrag op in `../ub3r-monorepo/game-server`.
3. Bouw het volgens `AGENTS.md`:
   - gamevals voluit;
   - data in de cache (enum of dbtable), geen Kotlin-tabellen;
   - geen overbodige comments;
   - tests voor alles wat items verplaatst.
4. Controleer met compileren, de tests, `checkGamevals` en een cache-build (of freshCache).
5. Zet de status in `README.md` op 🧪, werk de roadmap bij, en commit per feature.
