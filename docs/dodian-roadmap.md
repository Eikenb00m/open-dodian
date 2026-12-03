# Dodian-roadmap: een Dodian-kloon met OSRS-XP

Het doel: de wereld, content en het gevoel van Dodian (thuis in Yanille, gratis teleports,
Dodian-NPC's, drops, bosses en activiteiten) op deze OSRS rev 242-server, met **OSRS-XP**
in plaats van de verhoogde XP van Dodian.

Bronnen voor "wat Dodian heeft": de originele Dodian Ub3r-server in `../ub3r-monorepo/game-server`
(packages `net.dodian.uber.game.*`) en de eerdere poging in `../Dodian-OpenRune-Server`
(`DODIAN.md`: kaarteditor, muziekregio's, patrouilles, zwaaideuren).

Houd dit bestand bij: vink dingen af zodra ze op `main` staan en voeg toe wat je tegenkomt.

Stand van 2 december 2026.

## 1. Klaar (op `main`)

- **Start en dood:** starten en respawnen in Yanille (2606, 3102); home teleport komt daar uit.
- **Serverbanner:** `<server-name> <version> - N players online` bovenin, uit `game.yml`.
- **Character designer:** gratis bij de Makeover Mage en bij de eerste login van een nieuw account.
- **NPC-spawns:** alle upstream-spawns vervangen door die van Dodian, per gebied, met een eigen
  kijkrichting en loopafstand per spawn.
- **Drops:** 59 Dodian-droptabellen (`content/drops/.../overrides/dodian`), die voorgaan op de
  upstream-tabellen.
- **Teleports in het modern spellbook:** Yanille, Seers' Village, Catherby, Taverley,
  Legends' Guild, Fishing Guild en Ardougne, zonder runes, level of quest, zonder cast-XP.
- **Poll booths:** Jagex' ballot-interface bij de bankhokjes; polls en stemmen in Postgres
  (schema `dodian`).
- **Deuren in Yanille:** alle deuren gaan open en dicht, de Magic Guild-deuren op elk level, en de
  dungeondeur alleen met de red key (1543, niet verhandelbaar).
- **Starterspakket:** bronze sword, wooden shield, bronze axe en pickaxe, tinderbox, small fishing
  net, 100 coins en 5 bread (`enum.dodian_starter_kit`).
- **Geen grondspullen:** alle 2.788 grondspawns weggehaald.
- **`::yell`** voor elke speler.
- **Boss kill-meldingen** met de bosses van Dodian.

## 2. Gebouwd maar nog niet gecommit (lokale wijzigingen op `main`)

Gebouwd in losse sessies in dezelfde checkout. Op 2 december samen gebouwd: de verse cache en
alle code compileren. De volledige testsuite draait nog; daarna volgt de test in de client.

| Wat | Waar | Stand |
|---|---|---|
| Agility (uit OpenRune PR 483): alle OSRS-courses, ook Gnome, Barbarian, Werewolf en Wilderness | `content/skills/agility/` | Los getest in de game |
| Welkomstscherm: banner en nieuws uit het admin-portaal | `content/other/welcome-news/`, `GameframeScript.kt`, `Player.kt`, `CharacterAccountApplier.kt` | Los getest; "Read more" geeft nog een chatbericht |
| Achtergrond en logo van het inlogscherm uit het admin-portaal | login-pack, `uber-osrs-portal` | Wacht op een keuze (zie 3) |
| Charter boats | `content/other/charter-boats/` | Onbekend |
| Looting bag | `content/other/looting-bag/` | Onbekend |
| Seers' Village, Ardougne-pack | `content/areas/city/seers-village/`, `ardougne/pack/` | Onbekend |
| Obstakels in de Yanille-dungeon | `content/areas/city/yanille/.../YanilleDungeonObstacles.kt` | Onbekend |
| Dodian-altaar (prayer), thieving-kraampjes | `content/skills/prayer/`, `content/skills/thieving/` | Onbekend |
| Virtuele voorraad in de omnishop | `content/interfaces/omnishop/` | Onbekend |
| Drop-meldingen en 25 aangepaste Dodian-drops | `api/drop-table-plugin/`, `content/drops/` | Onbekend |
| Extra NPC-spawns: Canifis, Sophanem, Catherby, Yanille, Shilo Village | `.data/raw-cache/map/npcs/` | Onbekend |

Opgelost bij het samen bouwen op 2 december:

- **Botsende loc-id's:** de verse cache gaat tot loc 63475. De eigen deuren in Yanille
  (63400-63403) zijn verplaatst naar 64900-64903. Let op: `.data/gamevals-binary/max-ids.toml`
  zegt nog 63338 en loopt achter; kies eigen id's ruim boven wat de cache echt heeft.
- **Twee verouderde tests:** `RunAutoEnableTest` (`PlayerRunUpdateProcessor` wil nu een config)
  en `FoundryLifecycleTest` (`PlayerDeath` krijgt nu een `PlayerRespawnPoint`).

## 3. Wacht op een keuze

- **Inlogachtergrond, bovenste 18 pixels:** die strook tekent de client zelf. Kies: terugdraaien
  (gewoon de bovenkant van het plaatje, gespiegeld), een zwarte strook, of de huidige overvloeiing
  houden.
- **"Read more" op het welkomstscherm:** het adres van de nieuwspagina op de website.
- **Wereldkaart:** de volledige OSRS-kaart met Dodian-spawns houden (nu), of alleen de kaarten van
  Dodian zoals de eerdere poging deed (`DodianMapClear`).

## 4. Nog te doen voor een Dodian-kloon

### 4.1 Basis

- [ ] Het werk uit hoofdstuk 2 testen en per feature committen.
- [ ] `gradlew travelReport` draaien en ladders, trappen en deuren in de Dodian-gebieden die nergens
      op reageren oplossen.
- [ ] De NPC-spawns in de client nalopen en verkeerde rechtzetten (wil je later zelf doen).
- [ ] Muziek per regio (de eerdere poging heeft een muziekeditor en `DodianMusic`).
- [ ] OSRS-quests uitzetten, zoals op Dodian (besloten 2 december 2026; taak T44). De
      quest-manager blijft, quests tellen als voltooid. Gebouwd: `disabled-script-packages` in
      `game.yml` zet `org.rsmod.content.quest.area` en de quest-packages in Draynor, Barbarian
      Village, Lumbridge en Taverley uit. Uitgeschakelde quests staan niet meer in het quest-journal.
      Quest-dialogen in gemengde NPC-scripts (Duke Horacio, Reldo, Aubury enz.) en Sleeping Giants
      in Giants' Foundry draaien nog.
- [ ] Getallen in speltekst altijd als in OSRS ("1,500"): server en tests draaien met
      `-Duser.language=en -Duser.country=US` (gedaan op 2 december, nog niet gecommit).

### 4.2 Skills

| Skill | Upstream | Nog te doen voor Dodian |
|---|---|---|
| Fletching | **ontbreekt** | De hele skill: bows, arrows, darts, bolts (Dodian `skill/fletching`) |
| Agility | niet gecommit (2) | De ticketruil van Dodian (`AgilityTicketExchangeService`) |
| Slayer | aanwezig | De masters van Dodian (Turael, Mazchna, Vannaka, Duradel) en hun takenlijst, ook boss-taken (KBD, Dagannoth Prime, Ice Queen, San Tojalon, Black Knight Titan, ...) |
| Smithing | aanwezig | Rockshell smithing van Dodian (`skill/smithing/rockshell`) |
| Thieving | aanwezig | De marktkraampjes in Yanille (niet gecommit), de thieving skillcape-winkel |
| Prayer | aanwezig | Het Dodian-altaar (niet gecommit) |
| Runecrafting | aanwezig | Reizen naar de essence mine zoals op Dodian |
| Farming | deels | Was op Dodian ook niet af: kiezen hoe ver we gaan |
| Hunter, Construction | n.v.t. | Dodian heeft ze niet: weglaten of uitzetten |

Alle andere skills bestaan upstream; check ze tegen de trainingsplekken van Dodian (met OSRS-XP).

### 4.3 Bosses en gevaarlijke NPC's

Dodian-bosses om één voor één na te lopen (upstream heeft 28 van de 179 OSRS-bosses):
King Black Dragon, Kalphite Queen, Kalphite King, Dagannoth Prime, TzTok-Jad, Ice Queen,
Black Knight Titan, San Tojalon, Venenatis, Mithril dragon, Abyssal Guardian, Ungadulu,
Head Mourner, Jungle Demon, Bandit boss, Menaphite thug boss, Ogre Chieftain, de "Final boss".
Elk heeft nodig: spawn, combat-stats/script, droptabel (meestal al aanwezig), boss kill-melding.
De King Black Dragon houdt het OSRS-gevecht van upstream (besloten 2 december 2026). Het volledige
overzicht per boss staat in `docs/agent-tasks/T22-resultaat.md`.

### 4.4 Reizen

- [ ] De vijf "coming soon"-teleports: Dragon Dungeon, Gnome Stronghold, Pandemonium,
      Civitas illa Fortis, Woodcutting Guild. Geparkeerd (2 december 2026); tot dan geven ze
      "This teleport is coming soon!".
- [ ] Eigen sprites voor de teleports.
- [ ] Boat-teleports (werkten nooit: er moet ondersteuning voor bootlocaties komen).
- [ ] De reis-NPC's en -objecten van Dodian: Captain Tobias, het hek van de Legends' Guild,
      de essence mine, de `::travel`/`::tele`-plekken van Dodian.

### 4.5 Activiteiten en sociaal

- [ ] Party Room met drop parties en ballonnen (`activity/partyroom`): later.
- [ ] De omroeper voor het spelersaantal.
- Niet doen (besloten 2 december 2026): de casino-gokkast en duels (`::duelreq`, `::chalreq`).

### 4.6 Spelercommando's (Dodian `command/player`)

- [x] `::yell`
- [ ] `::players`, `::drops` / `::droplist`, `::highscores`, `::news`, `::rules`, `::price`,
      `::max`, `::slay_sim`
- [ ] `::bug`, `::report`, `::suggest`, `::request` (naar het admin-portaal of Discord)

### 4.7 Items

- [ ] XP-lampen en eventpakketten (`item/reward`).
- [ ] Speelgoed en novelty-combinaties (`item/cosmetic`).
- [ ] Barrows-reparatie zoals op Dodian (`item/equipment`).
- [ ] De sleutels van Dodian: de red key (1543) valt al als drop (onder meer `abyssal_pyramid`,
      `troll_champion`); met een shiny key (85) wordt red een orange (1544) en orange een
      yellow key (1545). Op Dodian mag je bepaalde NPC's alleen aanvallen met de juiste sleutel
      (`PlayerAttackCombat.requireKey`), en de fire giants-slayertaak vraagt de red key.

### 4.8 Interfaces en client

- [ ] Character designer: de pronoun-dropdown springt terug naar He/him; sommige onderdelen voelen
      als ontbrekend.
- [ ] "Read more" op het welkomstscherm als echte link (adres van de website nodig).
- [ ] Keuze voor de inlogachtergrond (hoofdstuk 3).

### 4.9 Website en admin-portaal (`uber-osrs-portal`)

- [ ] Polls beheren (de polls staan nu in Postgres).
- [ ] Nieuwsberichten (voor het welkomstscherm).
- [ ] Highscores-pagina.
- [ ] Accountregistratie.

## 5. Later: OpenRune Central Server

De gameserver gaat later draaien met de
[OpenRune Central Server](https://github.com/OpenRune/OpenRune-Central-Server) (lokale checkout:
`../OpenRune-Central-Server`). De realm-instellingen horen daar, in de tabel `realms`, en worden
beheerd via de admin-web daarvan (tabblad Realms). Die stellen we dus in bij die overstap, niet in
deze repo.

Nu draait central in hetzelfde proces als de gameserver (`central.same-instance: true` in
`game.yml`), met de ontwikkelrealm 255 die `dev_realm.sql` van central aanmaakt. De huidige
waarden, om te regelen als de Central Server erbij komt:

| Instelling | Nu | Voor een Dodian-kloon met OSRS-XP |
|---|---|---|
| `player_xp_rate_in_hundreds` | 15000 (150x, gekopieerd naar elk nieuw character) | 100 (1x OSRS-XP); kiezen wat er met characters op 150x gebeurt |
| `dev_mode` | 1 (elke login wordt ADMIN) | 0 bij live gaan |
| `login_message` | "Welcome to OpenRune." | Een eigen welkom van Uber OSRS |
| `require_registration` | 0 | 1 zodra registratie bestaat (4.9) |
| `auto_assign_display_names` | 1 | Kiezen |
| `spawn_coord` / `respawn_coord` | Yanille (2606, 3102) | Zo houden |
