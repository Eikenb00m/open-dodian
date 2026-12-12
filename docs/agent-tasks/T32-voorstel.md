# T32-voorstel: commando's per rang (speler, moderator, admin, dev)

**Status:** besloten op 11 december 2026; de besluiten in sectie 6 gaan voor op de voorstellen en open vragen hierboven.

## 1. Hoe rangen nu werken

- Een speler heeft `player.modLevel` (type `dev.or2.central.account.Rights`, `engine/game/.../Player.kt`).
  Dat is een enum uit de externe library `dev.or2:central-common` 2.0.2 (versie in
  `gradle/libs.versions.toml`, `openruneCentral`). Hij heeft **drie** waarden: `NONE`, `MOD`,
  `ADMINISTRATOR`. Er is **geen dev-niveau**.
- `onCommand` controleert de rang alleen als je `requiredRights = Rights.X` zet
  (`api/cheat/.../CheatHandlerBuilder.kt`, `player.modLevel.isAtLeast(...)`). Laat je het leeg, dan
  mag iedereen het. Bij een geweigerd commando gebeurt er niets (zonder `invalidRights` zelfs geen melding).
- Rang komt binnen via de central-server (`Rights.fromRightsColumn(...)` in
  `AccountLoadResponseHook`, kolom `rights`). Op een realm met `devMode` krijgt **iedere** speler bij
  elke login `ADMINISTRATOR` (`applyConfigTransforms`, ook in `WorldTypeSwitchService`).
- De rang bepaalt ook: de crown in publieke/privechat (`modLevel.clientCode`, 0 = geen, daarna de
  mod- en admin-crown), `playerMod = isAtLeast(MOD)` richting de client, en admins mogen klikken
  op de wereldkaart/minimap om te teleporteren (`modLevelTeleMoveSpeed`, `WorldMapScript`) en
  sterven niet (`PlayerDeath`).
- Mute en ban zitten al in het account (`muted_until`, `banned_until`, central mute-updates), maar
  er is **geen commando** in de server om iemand te muten, bannen, kicken of jailen.

### Wat "dev boven admin" betekent

`Rights` kan niet uitgebreid worden zonder de library te wijzigen. Opties:

| Optie | Wat | Voor | Tegen |
|---|---|---|---|
| A. Dev = admin + vlag | Een extra vlag naast `modLevel` (bijv. lijst accountnamen/ids in `game.yml`, of een kolom in de central-database). `requiredDev` check in `CheatHandlerBuilder`. | Geen library-wijziging, snel, crown blijft de admin-crown | Twee systemen naast elkaar; rang komt niet uit central |
| B. Library uitbreiden | `Rights.DEV` toevoegen in OpenRune-Central (aparte repo) en versie ophogen | Netjes, `isAtLeast(DEV)` overal bruikbaar | Wijziging buiten deze repo, client kent geen derde crown (zie onder) |
| C. Alleen `devMode` | Dev-commando's werken alleen op een realm met `devMode` | Geen code voor rangen | Geen echte "dev op de live wereld", iedereen op die realm is dan dev |

Aanbeveling: **A**. Kleinste ingreep, werkt op de live wereld, en `CheatHandlerBuilder` krijgt een
tweede veld (`requiresDev = true`). Op een `devMode` realm geldt iedereen automatisch als dev.

**Crown-icoon per rang:** de client kent alleen mod (1) en admin (2). Een eigen dev-crown vraagt
een extra sprite in de modicons-array van het cache plus een client die hem toont; de
`staffModLevel` die naar de client gaat is `clientCode`. Voorstel: dev toont gewoon de admin-crown.

## 2. Hoe Dodian het doet (bron: `ub3r-monorepo/game-server/.../command/`)

Dodian heeft eigenlijk **geen aparte dev-rang** in de zin van `playerRights`. Het gebruikt twee dingen:
`playerRights` 0/1/2 (speler/mod/admin, de crown) en `specialRights` = `playerGroup` 6, 10 of 35 (de
"dev"-groepen). Opgedeeld in mappen `player/`, `admin/` (staff), `dev/` en `beta/` (alleen op
beta-werelden, `gameWorldId > 1`).

- **Speler** (`PlayerCommands`, `SocialCommands`): `::request ::report ::suggest ::bug ::rules ::droplist
  ::drops ::news ::highscores ::price ::max ::players`, `::yell` / `/tekst` (alleen met premium;
  kleurcodes `b: r: p: o: g: y: d:`; gemute spelers niet), `::latestclient ::thread ::noclip
  ::slay_sim` (niet overnemen, zie T32).
- **Moderator** (`playerRights >= 1`, `StaffCommands`): `::invis ::teleto ::teletome ::kick ::staffzone
  ::test_area ::camera ::creset ::slots ::checkbank ::checkinv ::banmac ::tradelock`, `::toggleyell
  ::togglepvp ::toggletrade ::toggleduel ::toggledrop ::toggleshop ::togglebank`, `::mod <tekst>`
  (stafchat, regel `[STAFF]`). Moderators mogen niet teleporteren in de wildernis tenzij dev.
- **Admin** (`playerRights >= 2`): `::busy ::meeting ::alltome`, plus `::bank/::b` op de hoofdwereld.
- **Dev** (`specialRights`): `::pnpc ::rank ::combat ::remitem ::remskill ::setlevel ::setxp ::reset ::master
  ::quest ::update ::reloaditems ::reloadshops ::tele ::mypos ::goup ::godown ::travel ::bank`, de
  debug-set (`::npca ::loot ::death ::damage ::heal ::immune ::event ::gem ::boost_on ...`), npc-/droptabel-tools
  (`::tnpc ::findnpc ::addnpc ::droptable ::npc_data ...`), visuals (`::gfx ::emote ::varbit ::if ::sound ...`),
  `::shopdiag`, `::forcetask ::bosspawn ::bosstele`.
- Er is op Dodian **geen** `::ban`, `::mute` of `::jail`-commando in de game; dat gaat via de
  website/database. Alles daarvan hieronder is dus een suggestie van mij.

## 3. Voorstel per rang

Legenda status: **bestaat** = staat al in deze repo, **aanpassen** = bestaat maar rang/gedrag moet
anders, **nieuw** = nog te bouwen. Items met `(suggestie)` komen niet uit Dodian.

### 3.1 Speler (iedereen, geen `requiredRights`)

| Commando | Wat | Status | Notitie |
|---|---|---|---|
| `::players` | Aantal online + scroll met crown, naam, combat level | bestaat | `PlayerCommandsScript`, wacht op test in client |
| `::max` | Melee/ranged/magic max hit | bestaat | idem |
| `::price <item>` | Marktprijs | bestaat | idem |
| `::rules` `::droplist` `::drops` `::news` `::bug` `::report` `::suggest` `::request` | Opent URL uit `links` in `game.yml` | bestaat | URL's zijn nog niet ingevuld |
| `::highscores [naam] [naam2]` | Opent highscores | bestaat | idem |
| `::yell <tekst>` | Bericht naar iedereen, met crown | aanpassen | Bestaat (`content/other/yell`) voor iedereen. Dodian: alleen premium, gemute spelers niet, kleurcodes `b: r: ...`. Besluit zie vraag 5 |
| `::commands` (suggestie) | Lijst met wat je mag gebruiken, uit de `desc`-velden | nieuw | Er bestaat al een commandolijst-mechaniek (`desc`); controleren of die per rang filtert |
| `::worldtype` | Wereldtype-menu | bestaat | Nu voor iedereen, laten staan |
| `::discordlink [naam]` | Code om Discord te koppelen | bestaat | Nu voor iedereen, laten staan |
| `::bank` / `::b` | Bank openen | n.v.t. | Op Dodian alleen staff/hoofdwereld; **niet** voor spelers |

### 3.2 Moderator (`Rights.MOD`)

Allemaal nieuw; Dodian heeft de set, onze server heeft er nog niets van.

| Commando | Wat | Status | Notitie |
|---|---|---|---|
| `::mod <tekst>` | Stafchat naar alle staff, `[STAFF]` | nieuw | Dodian |
| `::kick <naam>` | Speler uit het spel zetten | nieuw | Dodian |
| `::teleto <naam>` | Naar een speler | nieuw | Dodian; niet in de wildernis |
| `::teletome <naam>` | Speler naar jou | nieuw | Dodian; niet in de wildernis |
| `::invis` | Onzichtbaar (toggle) | nieuw | Dodian |
| `::checkbank <naam>` `::checkinv <naam>` | Bank/inventaris bekijken | nieuw | Dodian; alleen lezen |
| `::slots <naam>` (nader bepalen) | Dodian-controlecommando | nieuw | Mij onbekend wat het precies toont, eerst Dodian-code lezen |
| `::tradelock <naam>` | Ruilen blokkeren voor een speler | nieuw | Dodian |
| `::toggleyell` `::togglepvp` `::toggletrade` `::toggleduel` `::toggledrop` `::toggleshop` `::togglebank` | Wereldfuncties aan/uit | nieuw | Dodian; vraag 4 over bereik |
| `::mute <naam> [duur]` `::unmute <naam>` | Spreken blokkeren | nieuw (suggestie) | `muted_until` en central-mute-updates bestaan al; alleen het commando ontbreekt |
| `::jail <naam>` `::unjail` | Naar een cel | nieuw (suggestie) | Alleen als Dodian-spelers dat willen; vraag 3 |
| `::banmac <naam>` | Op MAC bannen | nieuw | Dodian; hangt van de client af, zie vraag 3 |
| `::staffzone` | Naar de staffzone | nieuw | Dodian; heeft een staffzone-tegel nodig |

### 3.3 Admin (`Rights.ADMINISTRATOR`)

| Commando | Wat | Status | Notitie |
|---|---|---|---|
| Alles van moderator | | | `isAtLeast` regelt dat vanzelf |
| `::ban <naam> [duur]` `::unban <naam>` | Account blokkeren | nieuw (suggestie) | `banned_until` bestaat; Dodian doet dit via de website |
| `::meeting` `::alltome` | Alle staff / iedereen naar jou | nieuw | Dodian, admin |
| `::busy` | Dodian-admincommando (staf op bezet) | nieuw | Mij onbekend wat precies; lezen in `StaffCommands.kt` regel 160 |
| `::bank` | Bank openen | aanpassen | Bestaat als `::openbank` (nu admin). Hernoemen naar `::bank` / `::b` |
| `::tele x y [z]`, `::mypos` | Teleporteren, positie | aanpassen | Bestaan, nu admin. Dodian: dev. Mijn voorstel: admin houdt `::tele` en `::mypos` (zonder wilderniscontrole) |
| `::forcetask` `::bosspawn` `::bosstele` | Slayer-task / boss voor testen | nieuw | Dodian zet ze achter dev; hier voorstel dev |
| `::item <naam of id> [aantal]` | Item spawnen | aanpassen | Nu admin. Vraag 1: bij een echte economie hoort dit bij dev |
| `::up` `::down` `::goup` `::godown` | Verdieping | aanpassen | Alleen als `::tele` admin blijft |

### 3.4 Dev (nieuw niveau boven admin, zie sectie 1)

Alle bestaande debug-commando's. Ze staan nu allemaal op `ADMINISTRATOR` (via de helper in
`content/other/commands/.../ScriptHelpers.kt`) en gaan naar dev. De helper krijgt `requiresDev`
in plaats van `Rights.ADMINISTRATOR`; de losse commando's met een eigen `requiredRights`
krijgen dezelfde wijziging.

| Groep | Commando's | Status |
|---|---|---|
| Stats | `::master` `::reset` | aanpassen (dev) |
| Spawnen | `::item` `::invadd` `::invclear` `::spawn` `::spawnold` `::npc` `::npcadd` `::npcgrid` `::object` `::locadd` `::locdel` `::objectdel` | aanpassen (dev); `::item` zie vraag 1 |
| Teleport | `::tele` `::telezone` `::up` `::down` `::forward` `::back` `::left` `::right` | aanpassen (dev, of admin zie vraag 1) |
| Vars | `::varp` `::varbit` `::getvarp` `::getvarbit` | aanpassen (dev) |
| Visuals/debug | `::anim` `::spot` `::synth` `::npcanim` `::nanim` `::npcspot` `::nspot` `::npcproj` `::nproj` `::interface` `::ifopen` `::componentdebug` `::transmog` | aanpassen (dev) |
| Gevecht/test | `::god` `::maxhit` `::poison` `::venom` `::venomclear` `::disease` `::diseaseclear` `::die` `::testloot` `::spellbook` | aanpassen (dev) |
| Server | `::reboot` `::slowreboot` `::loadplugin` `::pluginenable` `::plugindisable` `::pluginreload` `::plugins` | aanpassen (dev); `::slowreboot` evt. admin, vraag 2 |
| Account | `::gamemode` `::worldtype` (staat nu open voor iedereen, laten) | aanpassen (dev, alleen `::gamemode`) |
| Content-tests | `::randomevent` `::star` `::gemstonecrab` `::echo` `::doomsim` `::gauntlet` en varianten `::pet` `::craftmat` `::toababa` `::toa*` `::baba` `::apmeken` `::zebak` `::akkha` `::het` `::kephri` `::scabaras` `::wardens` `::bots` | aanpassen (dev). Let op: `::star`, `::gemstonecrab`, `::echo` en `::bots` hebben **nu geen rangcontrole**, dus iedereen kan ze gebruiken. Dat is een bug om mee te nemen |
| Dodian-dev | `::rank <naam>` (rang van een speler wijzigen), `::setlevel` `::setxp` `::remitem` `::remskill` `::update` `::reloaditems` `::reloadshops`, `::pnpc`, `::npca`, `::loot`, `::damage`, `::heal`, `::event`, `::droptable`, `::findnpc`, `::shopdiag` | nieuw, naar behoefte (suggestie) |

Ook meteen goed te zetten in dezelfde ronde: `SkillGuideEvents` (regel 40) en `SpawnMenuScript` (regel
185) controleren `ADMINISTRATOR` buiten commando's om; beslis of die dev worden.

## 4. Bouwplan (als je akkoord gaat)

1. Rang: optie A of B uit sectie 1 (klein, in `api/cheat` en `CheatHandlerBuilder`; geen kennis van de client nodig).
2. Helper `ScriptHelpers.kt` en alle losse `requiredRights = ADMINISTRATOR` naar dev of admin, volgens vraag 1.
3. Rangloze commando's (`star`, `gemstonecrab`, `echo`, `bots`) afdichten.
4. Moderatorset bouwen in `content/other/mod-commands/` (stafchat, kick, teleto/teletome, invis, checkbank/checkinv, mute, toggles).
5. Admin: `::ban`, `::meeting`, `::alltome`, `::bank`.
6. `::commands` per rang laten filteren.
7. Unit-tests alleen voor: rangcontrole (`isAtLeast` plus dev-vlag, geen toegang zonder), mute/ban-duur parsing, item-moving commando's (`::checkbank` is lezen, geen verplaatsing).

## 5. Open vragen

1. **Wat is admin en wat is dev?** In Dodian zijn `::item`, `::tele`, `::master`, `::setlevel` dev-only. Moet een admin in OSRS-Dodian items kunnen spawnen en teleporteren, of alleen dev? Mijn voorstel: admin = moderatie en wereld, dev = alles wat items/stats/vars/npc's maakt.
2. **Welke serverbeheer-commando's** (`::reboot`, `::slowreboot`, plugins) mogen voor admin? Voorstel: `::slowreboot` admin, de rest dev.
3. **Moderatie-set:** wil je `::mute`, `::jail`, `::banmac` en `::ban` echt in de game? Dodian doet ban/mute via de website. Voor `::jail` is een cel-locatie nodig; `::banmac` werkt alleen als de client een MAC meestuurt. Voorstel: wel `::mute`/`::unmute`/`::kick`, alleen `::ban` voor admin, jail en banmac laten vallen.
4. **Toggles** (`::toggleyell` e.d.): voor moderator of admin? In Dodian moderator. Voorstel: moderator voor yell en trade, admin voor de rest.
5. **`::yell`:** alleen premium zoals Dodian, voor iedereen zoals nu, of alleen met een vereiste (bijv. niet gemute)? Mute wordt in `::yell` nu niet gecontroleerd, check ik mee.
6. **Dev-rang (sectie 1):** optie A (vlag naast `modLevel`, zonder library-wijziging), B (library uitbreiden) of C (alleen `devMode`)? En hoe wijzig je een rang: `::rank <naam> <niveau>` voor dev, of via de central-database?
7. **Crown van dev:** de admin-crown laten zien (geen client-aanpassing), of een eigen icoon (vraagt een extra sprite en client-aanpassing)?
8. **Op een `devMode` realm** is iedereen nu automatisch admin. Moet iedereen daar dan ook dev zijn, of blijft dev afgeschermd?
9. **`::bank`:** admins mogen de bank overal openen? Op Dodian alleen op de hoofdwereld.
10. **Rangloze commando's** (`::star`, `::gemstonecrab`, `::echo`, `::bots`) afdichten bij de rangronde: akkoord?

## 6. Besluiten van de gebruiker (per commando)

| Commando | Rang | Besluit |
|---|---|---|
| `::players` | iedereen | Laten zoals het is |
| `::max` | iedereen | Laten zoals het is |
| `::price` | - | Eruit halen |
| `::rules` `::droplist` `::drops` `::news` `::bug` `::suggest` `::request` `::highscores` | - | Eruit halen (alle link-commando's weg) |
| `::report` | - | Eruit halen; in plaats daarvan de normale OSRS Report-interface werkend maken (nieuwe taak) |
| `::yell` | iedereen behalve gemute spelers | Met Dodian-kleurcodes (`b: r: p: o: g: y: d:`) en crown |
| `::commands` | iedereen | Nieuw; toont alleen wat je rang mag |
| `::worldtype` | moderator en hoger | Nu voor iedereen, rang toevoegen |
| `::discordlink` | iedereen | Voorlopig laten staan; misschien later weg |
| `::mod` | moderator en hoger | Staffchat met `[STAFF]` |
| `::kick` | moderator en hoger | |
| `::teleto` | admin en hoger | Geen Wilderness-regel |
| `::teletome` | admin en hoger | Geen Wilderness-regel |
| `::invis` | admin en hoger | |
| `::checkbank` `::checkinv` | admin en hoger | Alleen bekijken |
| `::slots` | - | Eruit (opende op Dodian de casino-gokkast, T29 niet doen) |
| `::tradelock` | moderator en hoger | |
| `::mute` `::unmute` | moderator en hoger | Met duur; via `muted_until` |
| `::staffzone` | moderator en hoger | Naar 2120, 4914, 0 |
| `::ban` `::unban` | admin en hoger | Met duur; via `banned_until` |
| `::banmac` | - | Voorlopig weglaten. Uitzoeken: kan RSProx een apparaat-ID (MAC/UUID) meesturen? |
| `::jail` `::unjail` | moderator en hoger | Houden. Nog bedenken: waar komt de cel (locatie) |
| `::toggleyell` | moderator en hoger | |
| `::toggletrade` `::toggledrop` `::toggleshop` `::togglebank` `::togglepvp` | admin en hoger | |
| `::toggleduel` | admin en hoger | Duels komen terug zoals op Dodian (T30, spec in de maak) |
| `::test_area` | - | Eruit |
| `::camera` `::creset` | - | Eruit |
| `::alltome` | admin en hoger | Alle online spelers naar jou |
| `::openbank` | admin en hoger | Bestaat al; geen `::bank`/`::b` |
| `::meeting` | - | Eruit |
| `::busy` | - | Eruit |
| Dev-rang | - | Optie A: dev-vlag naast admin, admin-crown, `::rank <naam> <niveau>` alleen dev; op een devMode-realm is iedereen dev |
| `::tele` `::mypos` | admin en hoger | |
| `::item` | dev | |
| `::up` `::down` `::forward` `::back` `::left` `::right` | admin en hoger | Zelfde rang als `::tele` |
| Stats, spawnen, vars, beeld/debug, gevecht/test (sectie 3.4, groepen 1-5) | dev | Alle bestaande debug-commando's |
| Plugin-commando's (`::loadplugin` `::pluginenable` `::plugindisable` `::pluginreload` `::plugins`) | - | Eruit |
| `::reboot` `::slowreboot` | dev | Eén commando: `::reboot` doet hetzelfde als `::slowreboot` (met aftelling) |
| `::gamemode` | dev | |
| Content-tests (`::randomevent` `::star` `::gemstonecrab` `::echo` `::bots` `::doomsim` `::gauntlet` `::pet` `::craftmat` en de ToA-commando's) | dev | Nu deels zonder rangcontrole: afdichten |
| Nieuw: `::setlevel` `::setxp` `::pnpc` `::droptable` `::findnpc` | dev | |
| Nieuw: `::remitem <item> <aantal> <speler>` `::remskill <skill> <xp> <speler>` | dev | Haalt items of XP weg bij een speler, zoals Dodian |

**Logging:** elk staff-commando (moderator en hoger) wordt in de database gelogd: wie het gebruikte, welk commando, voor welke speler (doelwit) en wanneer.
