# Dodian-roadmap: een Dodian-kloon met OSRS-XP

Het doel: de wereld, content en het gevoel van Dodian (thuis in Yanille, gratis teleports,
Dodian-NPC's, drops, bosses en activiteiten) op deze OSRS rev 241-server, met **OSRS-XP**
in plaats van de verhoogde XP van Dodian.

Bronnen voor "wat Dodian heeft": de originele Dodian Ub3r-server in `../ub3r-monorepo/game-server`
(packages `net.dodian.uber.game.*`) en de eerdere poging in `../Dodian-OpenRune-Server`
(`DODIAN.md`: kaarteditor, muziekregio's, patrouilles, zwaaideuren).

De todo-lijst voor de eerste online test met spelers staat in [`livegang-todo.md`](livegang-todo.md),
de uitrol van de gameserver in [`deploy/unraid`](../deploy/unraid/README.md).

Houd dit bestand bij: vink dingen af zodra ze op `main` staan en voeg toe wat je tegenkomt.

Stand van 28 december 2026. Waar welke code staat en wat er live draait: [`overzicht.md`](overzicht.md). De takenlijst met status per taak staat in
[`agent-tasks/README.md`](agent-tasks/README.md), losse bugs en to-do's in
[`agent-tasks/BUGS_TODO.md`](agent-tasks/BUGS_TODO.md).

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

## 2. Klaar sinds 3 december (op `main`, getest in de client)

Fletching, agility (met de ticketruil), slayer-masters en takenlijsten van Dodian, skillcapes
(Legends' Guild, Mac, Dori), essence mine, alle Dodian-bosses (T22), Dragon Dungeon-teleport,
Gnome Tree Stronghold-teleport (voor de agility course), muziek per regio, quests uit, sleutels en
de shiny key, random events met eigen kamer, speelgoed, duels, de omroeper, spelercommando's,
alle Dodian-winkels, de Yanille- en Taverley-dungeon, run energy en dood-regels, de bank-interface
(TD10) en de settings-menu's (TD9). Details per taak in `agent-tasks/README.md`.

Let op bij eigen id's: kies ze ruim boven wat de cache echt heeft (de verse cache gaat tot
loc 63475, `.data/gamevals-binary/max-ids.toml` zegt nog 63338).

## 3. Besluiten

Alle besluiten en de taak die ze uitvoert: [`agent-tasks/vragen.md`](agent-tasks/vragen.md).
Nog open: Final Boss en Ogre Chieftain (eerst laten zien in de client).

## 4. Nog te doen voor een Dodian-kloon

### 4.1 Basis

- [ ] De NPC-spawns in de client nalopen en verkeerde rechtzetten (wil je later zelf doen).
- [ ] Quest-dialogen in gemengde NPC-scripts (Duke Horacio, Reldo, Aubury enz.) en Sleeping Giants
      in Giants' Foundry draaien nog (quests zelf staan uit, T44).

### 4.2 Skills

- [ ] Rock-shell smithing (T18, later).
- [ ] Farming: was op Dodian ook niet af; kiezen hoe ver we gaan.
- [ ] Hunter en Construction: Dodian heeft ze niet; weglaten of uitzetten.

### 4.3 Reizen

- De drie lege teleports ("Unknown Teleport", zonder eigen icoon) blijven leeg tot er een
  invulling voor is (besloten 16 december). Dragon Dungeon en Gnome Tree Stronghold zijn klaar.
- [x] Eigen sprites voor de teleports (T25).
- [ ] Boat-teleports (T26, later).
- [ ] De reis-NPC's en -objecten van Dodian, zoals Captain Tobias (T27, later).

### 4.4 Activiteiten en sociaal

- [ ] Party Room met drop parties en ballonnen (T28, later).
- Niet doen: de casino-gokkast.

### 4.5 Moderatie

- [x] De OSRS Report-interface werkend maken (T32). Geen jail: wie zich niet gedraagt krijgt een
      mute, kick of ban, en voor een gesprek neemt staff een speler apart (besloten 16 december).

### 4.6 Interfaces en client

- [ ] "Read more" op het welkomstscherm als echte link, met de Central Server (T39).

### 4.7 Website, admin-portaal en central server

- [x] Polls en nieuwsberichten beheren: in het beheerpaneel van Central (TD14, 26 december).
- [ ] Highscores-pagina en accountregistratie op het forum: gebouwd, de teststappen nog doorlopen (T42, T43).
- [ ] Central cache server, central server en admintool samenvoegen (TD1-TD2).
- [ ] phpBB-forum, website en de login-koppeling (TD3-TD6).
- [x] Webclient (TD7): ClientLabs, via `web.uberon.net`. Daarom blijft de server op revisie 241.
- [ ] Eigen launcher (TD8): wordt gebouwd in `../uber-osrs-launcher`.

## 5. OpenRune Central Server (los, sinds 16 december)

De gameserver draait niet meer met central in hetzelfde proces, maar met de losse
[Central Server-fork van Ub3rOn](https://github.com/Ub3rOn/OpenRune-Central-Server) (lokale clone:
`../Ub3rOn-Central-Server`). De fork heeft dezelfde migraties V01-V28 (versie 2.0.2) als de
central-bibliotheek in deze repo, plus V30 voor het beheerpaneel (tabellen `admin_sessions` en
`admin_audit_log`) en V31 (kolom `worlds.world_key_plain`, zodat de eigenaar een world key kan
terugzien). De gameserver migreert dezelfde database mee en start gewoon met V30 erin
(getest op 16 december); houd V01-V28 gelijk als een van beide bijwerkt.

Opzet, op de Unraid-server 10.0.0.46 als compose-project `dodian` (Docker-netwerk `dodian`; de
oudere OpenRune-containers daar blijven los draaien):

| Container | Poort op de host | Inhoud |
|---|---|---|
| `dodian-postgres` (Postgres 18) | 5433 | database `dodian_central`, gebruiker `dodian` |
| `dodian-central` (jar uit de fork) | 8070 (http), 9071 (world-link) | `central-config.yaml` in `/mnt/user/appdata/dodian-central` |
| `dodian-admin-web` (nginx) | 8071 | Het beheerpaneel van de fork; bron en Dockerfile in `/mnt/user/appdata/dodian-admin-web` |

Het beheerpaneel open je op `http://10.0.0.46:8071/`. Het praat alleen met de admin-API van Central
(nginx stuurt `/api/` door naar `dodian-central:8080`); niemand logt meer rechtstreeks op de
database in, en de oude pg-bridge is weg. Staff logt in met zijn eigen game-account:

| Rang | `accounts.rights` | Mag in het paneel |
|---|---|---|
| Eigenaar | `ADMINISTRATOR,OWNER` | alles; er blijft altijd minstens één eigenaar |
| Administrator | `ADMINISTRATOR` | rangen speler/moderator, wachtwoorden, display names, worlds, realms, logboek |
| Moderator | `MOD` | accounts en saves bekijken, mutes, kicks, bans en locks geven en opheffen |

Je kunt alleen iets doen met een account dat een lagere rang heeft dan jij (eigenaars uitgezonderd).
Zolang er geen eigenaar is, zet Central bij het starten `Admin setup code: XXXX-XXXX` in zijn log
(`docker logs dodian-central`); met die code maak je in het paneel de eerste eigenaar aan. Elke
wijziging komt in het Logboek. Een ban, tijdelijke ban of lock zet de speler binnen een paar
seconden uit de game en beëindigt zijn paneelsessies. `http.trustProxy` staat aan in
`central-config.yaml`, zodat Central het IP van de bezoeker ziet. Houd poort 8071 toch binnen het
LAN tot er https voor staat.

Het beheerpaneel staat sinds 17 december op `main` van de fork; de jar en het paneel op de server
zijn van `main`. Het paneel en de meldingen van de API zijn Engels. Een eigenaar kan op het
Worlds-tabblad de key van een world tonen ("Show key") en een nieuwe maken; een key die vóór V31 is
gezet (zoals die van world 255 nu) bestaat alleen als hash en is pas te zien na een nieuwe key, die
dan ook in `game.yml` moet.

In `game.yml` (niet in git): `central.same-instance: false`, `host` 10.0.0.46, `link-port` 9071,
een `world-key` en `central.postgres.jdbc-url` naar 10.0.0.46:5433. De world key staat als SHA-256
in `worlds.world_key_sha256` van world 255; zolang die kolom leeg is, accepteert Central alleen een
lege key en weigert hij de gameserver. Het schema `dodian` (polls en nieuws) maakt Central aan met
migratie V34; zonder dat schema blijft de database-gateway van de gameserver in zijn foutpauze
hangen. Nieuws en polls beheer je op de tabbladen News en Polls van het beheerpaneel: moderators
kijken, administrators en eigenaars bewerken, en elke wijziging staat in het Logboek. De gameserver
leest ze elke minuut opnieuw in. Getest op 26 december: een post en een poll uit het paneel
verschenen in de game, en een stem in de poll booth stond daarna in het paneel.

**Let op:** hieronder staat de stand van 16 december. De live world en realm zijn nu nummer 1, en de
instellingen kunnen veranderd zijn; het beheerpaneel is leidend.

Realm 255 (`realms`), na de overstap met een schone database:

| Instelling | Nu | Nog te doen |
|---|---|---|
| `player_xp_rate_in_hundreds` | 100 (1x OSRS-XP) | - |
| `dev_mode` | 1 (elke login wordt ADMIN) | 0 bij live gaan |
| `login_message` | "Welcome to Uber OSRS." | - |
| `require_registration` | 0 | 1 zodra registratie bestaat (4.9) |
| `auto_assign_display_names` | 1 | Kiezen |
| `spawn_coord` / `respawn_coord` | Yanille (2606, 3102) | - |

Een wijziging in `realms` werkt pas na een herstart van de gameserver.

Elke realm heeft zijn eigen karakters (TD15). Realm 255 gebruikt de saves in schema `main`; een
nieuwe realm krijgt in Central een eigen save-prefix (`realm<id>`) en dus een leeg karakter, bijvoorbeeld
voor een speed-realm voor wedstrijden. Account, naam en vrienden blijven gedeeld.

Getest op 16 december met `claudetest` en `claudetest2`: inloggen, spawn en welkomstbericht, de
save (positie en inventaris na opnieuw inloggen), vrienden en ignore (opgeslagen in Central en na
opnieuw inloggen terug in de lijst), `staff_command_log` (`::item`, `::kick`) en `abuse_reports`.
Het beheerpaneel is dezelfde dag getest: `claudetest` is eigenaar via de setup-code, `claudetest2`
moderator; de moderator krijgt 403 op rang, wachtwoord, world key en logboek; een ban zet
`claudetest2` binnen 2 seconden uit de game en weigert zijn paneellogin; na opheffen kan hij weer
in. Op 17 december zijn alle schermen in de browser doorgeklikt, als eigenaar en als moderator:
accounts, save, straffen, worlds (key maken, tonen, wissen op een test-world), realms en logboek. De
moderator ziet geen logboek en kan alleen bekijken en straffen.

- [x] Het portaal (`uber-osrs-portal`) heeft geen database meer nodig: het bewerkt alleen de
      TOML-bestanden in de checkout (TD14).
- [ ] De jav_config van Central (`param=17`, worldlist) instellen zodra spelers van buiten inloggen.
- [ ] Spelersregistratie via een API vanaf de website (bouwt op de admin-API en de rang-checks).
- [ ] Saves via Central laten lopen, zodat een speler met dezelfde stats op een andere world kan
      inloggen (met de race bij uitloggen, TD13).
- [ ] Gameserver-problemen die bij de overstap zijn gevonden: TD11 (geen nieuwe databaseverbinding na
      een stille verbreking; opgelost, nog testen op Unraid) en TD12 (`last_login` een uur verschoven), in
      `docs/agent-tasks/BUGS_TODO.md`.
