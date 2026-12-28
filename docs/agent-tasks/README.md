# Agent-taken

Nieuw hier? Begin bij [`OVERDRACHT.md`](OVERDRACHT.md): doel, rollen, valkuilen en de huidige stand.

Werkwijze: de hoofdchat plant, reviewt en voegt samen (builds, cache, server, commits). Het
programmeren doen werk-agents op **Sonnet**, of **Haiku** als de taak klein en duidelijk genoeg is.
Elke taak wordt eerst in de hoofdchat tekstueel uitgewerkt in een eigen bestand
(`Txx-naam.md`, volgens [`_sjabloon.md`](_sjabloon.md)); pas dan gaat er een agent mee aan de slag.

Regels voor agents:

- Eén taak per agent, en nooit twee agents tegelijk op dezelfde bestanden.
- Een agent bouwt de cache niet, start de server niet en commit niet: dat doet de hoofdchat.
- Een agent logt nooit in op de client: testen in de client doet de hoofdchat (met de MCP), en
  inloggen doet de gebruiker.
- Volg `AGENTS.md` (gamevals voluit, data in de cache, geen overbodige comments, tests voor alles
  wat items verplaatst).
- Eigen id's: de hoofdchat geeft elke agent bij de start een eigen id-reeks per tabel, zodat agents
  die tegelijk werken niet op hetzelfde id uitkomen (op 2 december botsten twee agents op enum 64501).
- Code die gegenereerde cache-accessors gebruikt (`api/generated`, die pas na een cache-build
  bestaan) hoort in de eigen content-module, nooit in een gedeelde `api/`-module: daar breekt hij
  het compileren van de hele repo tot de volgende cache-build.

Status: ⬜ open · ✏️ wordt uitgewerkt · 📄 uitgewerkt, klaar voor een agent · 🔧 agent bezig ·
🧪 testen in de client · ✅ klaar · ⏸️ later · ❌ besloten niet te doen

Open vragen voor de gebruiker staan in [`vragen.md`](vragen.md).

Model: **H** = Haiku, **S** = Sonnet, **HC** = hoofdchat zelf (testen, keuzes, samenvoegen).

## Volgorde voor agents

Kan tegelijk (andere bestanden): T16, T44, T32, T22, T18, T20, T21. Let op: T32 en T44 passen
allebei `ServerConfig` en `game.example.yml` aan, dus die twee niet tegelijk.

Ronde 1 (gestart 2 december 2026): T16, T44, T22, T18. T22 klaar; T21 erbij gestart en klaar (testen in de client); T37 gestart. T18 klaar (wacht op cache-build); T20 gestart. T44 klaar (filtertest draait pas als smithing en fletching compileren); T32 gestart. T16 klaar (wacht op cache-build); T22-C gestart en klaar (wacht op build); T32 klaar (wacht op build); T37 klaar (wacht op cache-build); T17 gestart (ids: enum 64442-64449, dbtable 63468-63471, dbrow 50000-50059, varp 64434-64439, varbit 64431-64440).
Na elkaar: eerst T37 (sleutels), dan T17 (slayer gebruikt de sleutelcheck).

Controle 3 december 2026 (na cache-build): alle afgeleverde taken compileren en hun tests zijn groen:
Fletching 12, Smithing/rock-shell 9, quests-filter 7, spelercommando's 12, sleutels 13, skillcapes 5 + 6
integratie, slayer 37 + 3 integratie; gamevals-check schoon. De hoofdchat herstelde kleine fouten
(imports naar de echte gegenereerde namen, zichtbaarheid en een test-dependency bij skillcapes,
skillnaam met hoofdletter). Alles wacht nu op de test in de client (🧪) en op akkoord om te committen.

## A. Lopend werk afronden (testen en committen)

| # | Taak | Model | Status |
|---|---|---|---|
| T01 | Volledige testsuite groen (op de 2 quest-tests na, zie T44) | HC | ✅ |
| T02 | Agility testen in de client. Gnome-log en Seers/Ardougne rooftop werken en geven XP | HC | ✅ |
| T03 | Welkomstscherm testen (banner, nieuws, Play) | HC | ✅ |
| T04 | Charter boats: niet in de eerste versie | HC | ⏸️ later |
| T05 | Looting bag testen. In de Wilderness items erin (gebruiken of Deposit), Check toont de inhoud, in de bank "View" en "Bank your loot" (getest 8 december) | HC | ✅ |
| T06 | Seers' Village en Ardougne-pack testen. Seers-ladder en dakluik, Ardougne-deuren en -poorten, beide rooftops | HC | ✅ |
| T07 | Obstakels in de Yanille-dungeon testen. Getest bij B24 | HC | ✅ |
| T08 | Dodian-altaar en thieving-kraampjes testen. Botten op het altaar in Seers: één per 3 ticks, multiplier 2 + (Firemaking+1)%; kraampjes bij B10 | HC | ✅ |
| T09 | Virtuele voorraad in de omnishop testen. Geen omnishop-NPC in de Dodian-gebieden (Pirate Jackie, Wormtongue en de Forestry-winkel staan niet gespawnd) | HC | ⏸️ later (niet nodig voor Dodian) |
| T10 | Drop-meldingen en aangepaste Dodian-drops testen. Dodian-drops bij KQ, Jad en de key-bosses gezien; een broadcast-drop zelf niet gezien (kans ~2%) | HC | ✅ |
| T11 | Extra NPC-spawns nalopen. Customs officers staan er (Canifis gecontroleerd), maar horen bij de charter boats (T04 ❌) | HC | ✅ |
| T12 | [Zwarte strook boven het inlogscherm](T12-zwarte-strook-inlogscherm.md) | H | ✅ |
| T13 | Alles per feature committen en pushen | HC | ✅ |

## B. Basis

| # | Taak | Model | Status |
|---|---|---|---|
| T14 | [Deuren, ladders en ingangen in de Dodian-gebieden](T14-reizen-in-dodian-gebieden.md): 18 van 85 opgelost, 67 terecht overgeslagen ([resultaat](T14-resultaat.md)) | S | ✅ |
| T14-B | [Gilde-deuren die Dodian gebruikt](T14-B-gilde-deuren.md): Legends' Guild voor iedereen, Heroes'/Cooking met OSRS-eisen | S | ✅ |
| T15 | Muziek per regio: 35 regio's met moderne gebiedsmuziek (getest 12 december: Yanille, Varrock, Falador, Wilderness). De Wilderness is één zone die al haar nummers tegelijk vrijspeelt, net als in de moderne OSRS-modus (besluit 12 december: zo laten) | S | ✅ |
| T44 | [OSRS-quests uitzetten](T44-quests-uit.md) | S | ✅ |

## C. Skills

| # | Taak | Model | Status |
|---|---|---|---|
| T16 | [Fletching overnemen uit OpenRune PR 262](T16-fletching.md) Getest 8 december: XP klopt (Wiki × 150), cape Search/Boost/emote werken; melding bij te laag level toegevoegd. | S | | ✅ |
| T17 | [Slayer-masters en takenlijsten van Dodian](T17-slayer-dodian.md), met OSRS-points én de Dodian-streakbonus. Getest: de 10e taak bij Mazchna gaf 30 punten en de streakbonus. | S | ✅ |
| T18 | [Rock-shell armour smeden](T18-rockshell.md) | H | ⏸️ later |
| T19 | Agility-ticketruil: zit al in de Brimhaven Agility Arena; meetesten bij T02 | HC | ✅ geen agent nodig |
| T20 | [Skillcapes zoals op Dodian](T20-thieving-skillcape.md): Cape Shop, draageisen (getrimd: 50M XP), hood | S| ✅ |
| T20-B | [Capes op de Dodian-plekken](T20-B-capes-op-dodian-plekken.md): skillcapes met hood bij de verkoper in de Legends' Guild (2725, 3369), Mac (2735, 3370, max cape en hood, 13,37M, max total), teamcapes bij Dori in Edgeville (3080, 3509) | S | ✅ |
| T20-C | [Max cape en skiller max cape bij Mac](T20-C-max-en-rainbow-cape.md): max cape bij 99 in 20 skills (zonder Construction, Sailing, Hunter, Farming), skiller max cape (`obj.pride24_cape`, hernoemd) voor pure skillers | H| ✅ |
| T17-B | Slayer-aanvalseis volgt de Dodian-taaklevels (Gargoyle vanaf 63 enz.), [spec](T17-B-slayer-aanvalseis.md), neemt T22-J mee. Getest: slayer 62 geweigerd, 63 door de levelcheck (Gargoyle). | S | ✅ |
| T21 | [Reizen naar de essence mine](T21-essence-mine.md) Getest 8 december: je landt op de 8 vaste Dodian-tegels, portal terug naar Yanille/Ardougne werkt. | H | | ✅ |

## D. Bosses

| # | Taak | Model | Status |
|---|---|---|---|
| T22 | [Boss-inventaris](T22-boss-inventaris.md) → [resultaat](T22-resultaat.md) | S | ✅ |
| T22-A | [Head Mourner als echte boss](T22-A-head-mourner.md): eigen NPC `npc.head_mourner`, 4 tests groen Getest 8 december: alleen met slayer-task, drop en task-teller kloppen. | S | | ✅ |
| T22-B | Boss-arena (`boss_area.toml`) en de Jungle Demon in Lumbridge (`lumbridge.toml`) weggehaald door de hoofdchat Getest 8 december: arena leeg, geen Jungle Demon. | HC | | ✅ |
| T22-C | [Boss kill-meldingen gelijk aan Dodian](T22-C-meldingen.md): enum aangepast; compileren nog, en Prime meldt mogelijk nog via de OSRS-highscores-varp (dan uitzondering in `BossKillBroadcast`). Getest: wereldmelding voor Dwayne, KQ, Jad, Titan, San Tojalon en Jungle Demon; gebiedsmelding voor de drie mini-bosses | H | ✅ |
| T22-D | [San Tojalon, Black Knight Titan en Jungle Demon](T22-D-key-bosses.md): sleutels, zelf-boosts, magie met genezing. Getest: zonder sleutel "You need a key to attack this monster.", met sleutel kill count, melding en drops | S | ✅ |
| T22-E | [Speciale aanvallen](T22-E-boss-aanvallen.md) van Abyssal Guardian, Ice Queen, Black Demon, Ungadulu, Dagannoth Prime, Nechryael, Mithril Dragon Getest 8 december: alle speciale aanvallen gezien, behalve Nechryael (vraagt een gedrainde Defence). | S | | ✅ |
| T22-F | [Venenatis en Kalphite Queen](T22-F-venenatis-kq-kk.md): spawn, stijl-eisen, slayer 88, drops (Kalphite King geschrapt, 3 december). KQ getest: één koningin, drops werken nu (stonden in een overgeslagen map). Venenatis: alleen-magie-melding getest, een kill met magie nog niet 8 december: magie raakt haar nu (`defence_magic=0`), maar door haar magic level 666 duurt een kill ~15 min zonder magic gear; de gebruiker laat haar zo taai. | S | | ✅ |
| T22-G | [Bandit Boss, Menaphite Thug Boss, Pollnivneach Bandit Boss en Dwayne](T22-G-minibosses.md). Getest: alle vier dood met melding; Dwayne verdween eerst halverwege (ontbrekende varn), opgelost | S | ✅ |
| T22-H | [TzTok-Jad](T22-H-jad.md): spawn, gevecht, vier loot-rolls, drops. Getest: kill count en melding; de rolls gebruiken nu de OSRS-tabel (alleen de pet, 1/200) | S | ✅ |
| T22-I | King Black Dragon: upstream-gevecht (OSRS) blijft, besloten 2 december 2026 | HC | ✅ |
| T22-J | Slayer-levels afdwingen bij aanvallen: gedaan in T17-B | — | ✅ |

## E. Reizen

| # | Taak | Model | Status |
|---|---|---|---|
| T24 | De lege teleports invullen. Dragon Dungeon (T24-A) en Gnome Tree Stronghold (agility course, B26) zijn klaar; de drie andere slots blijven leeg ("Unknown Teleport") tot er een invulling is (besloten 16 december) | H | ⏸️ later |
| T24-A | [Dragon Dungeon](T24-A-dragon-dungeon.md) in de Smoke Dungeon: teleport, draken in 12946 en 13202, KBD achter de poort (5 dragon bones) | S | ✅ |
| T25 | Eigen sprites voor de teleports: 9 iconen ([voorbeeld](T25-sprites-preview.png)); de drie lege teleports houden geen eigen icoon (besloten 16 december). Getest 16 december: alle negen zichtbaar in het spellbook | S | ✅ |
| T26 | Boat-teleports werkend maken | S | ⏸️ later |
| T27 | Reis-NPC's en -objecten van Dodian | S | ⏸️ later |

## F. Activiteiten en sociaal

| # | Taak | Model | Status |
|---|---|---|---|
| T28 | Party Room met drop parties | S | ⏸️ later |
| T29 | ~~Casino-gokkast~~ | — | ❌ niet doen |
| T30 | [Duels zoals op Dodian](T30-duels.md) (besluit 11 december: toch doen). 12 december met twee accounts in de client getest: uitdagen (naar de speler lopen), regels, inzet, bevestigen, aftellen (2 ticks per stap), gevecht, uitbetaling, logboek en volledig herstel van de stats | S | ✅ |
| T31 | [Omroeper voor het spelersaantal](T31-omroeper.md) | H | ✅ |

## G. Spelercommando's

| # | Taak | Model | Status |
|---|---|---|---|
| T32 | [Spelercommando's](T32-spelercommandos.md): `::players`, `::max`, `::price` en de links (`::rules`, `::highscores`, `::bug`, ...). [Voorstel per rang](T32-voorstel.md), keuzes gemaakt op 11 december (sectie 6). Gebouwd; getest 12 december: `::commands`, `::players`, `::max`, `::yell` met kleurcodes en kroon, `::staffzone`, `::tele`, dev-commando's, logging naar de database. Jail valt weg (besloten 16 december: mute, kick of ban, en voor een gesprek neemt staff een speler apart). Report-knop werkt (16 december getest: venster, regel kiezen, bevestiging; rapporten in `abuse_reports`, staff krijgt een melding) | H | ✅ |
| T33 | Samengevoegd met T32 | — | ✅ |

## H. Items

| # | Taak | Model | Status |
|---|---|---|---|
| T34 | [Meer random events](T34-random-events.md); XP-lampen alleen via de Genie (besloten 3 december) | S | ✅ |
| T34-B | [Random events met eigen kamer en hun beloningen](T34-B-random-events-met-kamer.md), twee agents na T34; genegeerd event = teleport naar het plein van Yanille. Bug B30 (leeg scherm na uitloggen in een event-kamer) is opgelost, zie BUGS_TODO. | S | ✅ |
| T35 | [Speelgoed en novelty-combinaties](T35-speelgoed.md): 15 tests groen | H | ✅ |
| T35-B | Spunky-actie op item 13203 en de zinnen-enum weggehaald door de hoofdchat (freshCache) Getest 8 december: alleen Wear/Use/Drop/Examine. | HC | | ✅ |
| T36 | Barrows-reparatie: op Dodian nooit af ("WIP: Repair!"), dus niets over te nemen; OSRS-reparatie blijft | — | ❌ niet nodig |
| T37 | [Sleutels van Dodian](T37-sleutels.md): red/orange/yellow en crystal key, shiny key, sleutel-NPC's, trappen en doorgangen Getest 8 december: meldingen noemen nu de kleur ("You need an orange key ..."). | S | | ✅ |
| T37-B | [Sleutels aanpassen](T37-B-sleutels-aanpassen.md): strange floor naar 70 Agility; crystal key-deur op 2907, 9698 dicht; shiny key craften uit de vier sleutels bij 90 Crafting (met tests) Getest 8 december. | S | | ✅ |

## I. Interfaces en client

| # | Taak | Model | Status |
|---|---|---|---|
| T38 | [Pronoun-dropdown en de character designer afmaken](T38-pronoun-dropdown.md) | S | ✅ |
| T39 | "Read more" naar het adres uit het admin-paneel, samen met de Central Server | H | ⏸️ later |

## J. Website en admin-portaal

| # | Taak | Model | Status |
|---|---|---|---|
| T40 | Polls beheren: in het beheerpaneel van Central ([TD14](TD14-nieuws-en-polls-naar-central.md)) | S | ✅ |
| T41 | Nieuwsberichten: in het beheerpaneel van Central ([TD14](TD14-nieuws-en-polls-naar-central.md)) | S | ✅ |
| T42 | Highscores-pagina: gebouwd op het forum, zie [forumregistratie, deel 2](TD4-TD5-forumregistratie.md); nog nakijken | S | 🧪 |
| T43 | Accountregistratie: via het forum, zie [forumregistratie](TD4-TD5-forumregistratie.md); teststappen nog doorlopen | S | 🧪 |

## Ronde 2 (7 december 2026): bugs uit BUGS_TODO.md

| # | Taak | Model | Status |
|---|---|---|---|
| T45 | [Alle Dodian-winkels, Aubury in Yanille](T45-dodian-winkels.md) | S | ✅ |
| T46 | [Yanille- en Taverley-dungeon](T46-dungeons.md) | S | ✅ |
| T47 | [Plekken afsluiten, kleine wereld-fixes](T47-toegang-afsluiten.md) | S | ✅ |
| T48 | [Run energy en dood-regels](T48-run-energy-en-dood.md) | S | ✅ |
| T49 | [Slayer-monsters alleen met taak](T49-slayer-alleen-met-taak.md) | S | ✅ |
| T50 | [Ice Queen-barrage en Ardougne-kraampjes](T50-ice-barrage-en-ardy-stalls.md) | S | ✅ |
