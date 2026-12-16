# Dodian-roadmap: een Dodian-kloon met OSRS-XP

Het doel: de wereld, content en het gevoel van Dodian (thuis in Yanille, gratis teleports,
Dodian-NPC's, drops, bosses en activiteiten) op deze OSRS rev 242-server, met **OSRS-XP**
in plaats van de verhoogde XP van Dodian.

Bronnen voor "wat Dodian heeft": de originele Dodian Ub3r-server in `../ub3r-monorepo/game-server`
(packages `net.dodian.uber.game.*`) en de eerdere poging in `../Dodian-OpenRune-Server`
(`DODIAN.md`: kaarteditor, muziekregio's, patrouilles, zwaaideuren).

Houd dit bestand bij: vink dingen af zodra ze op `main` staan en voeg toe wat je tegenkomt.

Stand van 16 december 2026. De takenlijst met status per taak staat in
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
- [x] Eigen sprites voor de teleports (T25), nog te zien in de client.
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

- [ ] Polls beheren, nieuwsberichten, highscores-pagina, accountregistratie (T40-T43).
- [ ] Central cache server, central server en admintool samenvoegen (TD1-TD2).
- [ ] phpBB-forum, website en de login-koppeling (TD3-TD6).
- [ ] Webclient onderzoeken (TD7), eigen RSProx-build (TD8).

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
