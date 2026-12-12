# T30: Duels (legacy-duelregels van OSRS, Dodian-gedrag eromheen)

**Model:** Sonnet (deeltaken A-D en F), Haiku (G, H) · **Status:** 📄 uitgewerkt, wacht op de antwoorden bij "Open vragen"

Besluit 11 december: duels komen terug (eerder "niet doen" op 2 december, zie `OVERDRACHT.md`
regel 152 en `docs/dodian-roadmap.md` regel 114; die twee regels moeten nog bijgewerkt worden).
Besluit 11 december (coördinator): we gebruiken de **regels en interfaces van het oude OSRS Duel
Arena** (de legacy-duelregels), voor zover de 240.2-cache ze nog heeft. Dat staat vast en is geen
open vraag.

## Doel

Twee spelers kunnen elkaar uitdagen via de speleroptie "Challenge", de duelregels onderhandelen in
de legacy-duelinterface van OSRS, bevestigen en in een arena vechten. De verliezer verliest geen
items, de winnaar krijgt een melding, en uitloggen of verbinding kwijt midden in het gevecht geeft de
tegenstander de winst. `::toggleduel` zet het hele systeem aan of uit.

## Hoe het op Dodian werkt

Alles zit in `../ub3r-monorepo/game-server/src/main/` (hieronder afgekort tot `.../game`):

**Aanvragen.** Er is geen `::duelreq`- of `::chalreq`-commando. Dat zijn chatmarkeringen voor de
oude 317-client:

- Rechtsklik "Challenge" op een speler stuurt packet 153: `.../java/.../netty/listener/in/DuelRequestListener.java:18-45`
  (leest het slot van de ander) en daarna `PacketInteractionRequestService.handleDuelRequest`
  (`.../kotlin/.../engine/systems/net/PacketInteractionRequestService.kt:58-95`). Opcode 128 gaat
  via dezelfde route (`TradeDuelSessionService.requestLegacyTrade`, `TradeDuelSessionService.kt:21-28`).
- `Client.duelReq(pid)` (`Client.java:3631-3685`) controleert in deze volgorde: zelf of de ander
  bezig (`PlayerInteractionGuardService.duelBlockMessage`, `PlayerInteractionGuardService.kt:68`),
  "You are currently busy" / "is currently busy!", in gevecht (`CombatLogoutLockService`: "You can't
  duel while in combat."), wildernis ("You cant duel in the wilderness!"), `Server.dueling` uit
  ("Dueling has been temporarily disabled"). Een tweede client met hetzelfde account op de server
  wordt uitgelogd.
- Eerste klik: `duelRequested = true`, de aanvrager krijgt "Sending duel request..." en de ander
  krijgt de chatregel `<naam>:duelreq:`, die de client omzet in "wishes to duel with you". Pas als
  de ander terug-challenget (`duel_with` wijst naar elkaar) gaan beide schermen open
  (`openDuel()`, `Client.java:3687-3697`). Er is dus geen aparte accepteer-knop of time-out.
- Het blokkeren van `chalreq`/`duelreq`/`tradereq` in yell-tekst staat in
  `.../command/player/SocialCommands.kt:42-46`.
- `::toggleduel` (admin): `Server.dueling = !Server.dueling` plus een yell
  (`.../command/admin/StaffCommands.kt:278-281`); standaard `true` (`Server.java:47`). Een dev-commando zet
  hem uit (`DevAccountAndStateCommands.kt:132`). `Server.pking` is een aparte schakelaar voor PvP.

**Waar.** Er is **geen arena**. Het duel gebeurt waar je staat, overal behalve in de wildernis
(`PlayerAttackCombat.kt:78-92` laat aanvallen toe als `duelFight && duel_with == target.slot`).
Niemand wordt verplaatst en er zijn geen coördinaten.

**Regels-interface** (client-interface 6575, bevestigscherm 6412, overwinningsscherm 6733):

- Elf vinkjes, namen in `Client.java:144-146`: No Ranged, No Melee, No Magic, No Sp. Atk, Fun
  Weapons, No Forfeit, No Drinks, No Food, No Prayer, No Movement, Obstacles. Buttons en toggle:
  `.../ui/DuelInterface.kt:9-24`, `Client.toggleDuelRule` (`Client.java:3823-3841`). Een wijziging
  wist de bevestiging van beide kanten en loopt via een rate-limit van 800 ms (400 ms voor kleding).
- Elf kledingslots die je kunt uitzetten (`duelBodyRules`, `Client.java:151-157`,
  `toggleDuelBodyRule` `:3843`). Bevestigen controleert dat er ruimte in de inventaris is om de
  uitgezette kleding en de inzet terug te nemen (`hasEnoughSpace`, `:4329-4378`) en haalt de kleding
  bij de start uit (`removeEquipment`, `:4380-4394`). Aantrekken tegen de regels in:
  "Current duel rules restrict this from being worn!" (`:1890`).
- De regels staan in varbit 286 als optelsom van bitmaskers (`RefreshDuelRules`, `:3006-3021`, maskers
  in `setConfigIds` `:4258-4282`).
- Beide spelers moeten **volle hitpoints** hebben om stap 1 te bevestigen
  (`DuelInterface.kt:45-52`: "You are low on health, so please heal up!").
- Minstens één stijl moet aan blijven (`TradeDuelStateMachine.kt:58-63`: "At least one combat
  style must be enabled!").

**Wat de regels echt doen.** Niet alles in de interface wordt afgedwongen:

- Melee/ranged/magic uit: `PlayerAttackCombat.kt:63-77` ("... has been disabled for this duel!").
- Eten uit: `PacketItemActionService.kt:73-76` (rule 7). Drinken uit: bestaat als vinkje, maar
  potions zijn tijdens `inDuel` altijd geblokkeerd (`PotionItemContent.kt:32`).
- Bidden: tijdens `duelFight` altijd geblokkeerd (`PrayerManager.kt:44`), de regel doet niets extra.
- Bewegen: tijdens `inDuel` altijd geblokkeerd, ook in het gevecht ("You cannot move during this
  duel!", `PacketWalkingService.kt:127-133`). Het bevestigscherm zegt "Movement will be disabled"
  (`Client.java:3754`). De regels "No Movement" en "Obstacles" doen dus niets.
- "No Sp. Atk", "Fun Weapons", "No Forfeit": niet gevonden in de afdwinging. Rule 5 (`duelRule[5]`) zet
  alleen het terugkaatsen van schade uit (`PlayerCombatState.java:50`). Er is geen forfeit-mogelijkheid.
- Andere items gebruiken tijdens het duel: "This item cannot be used in a duel!"
  (`PacketItemActionService.kt:77-81`, uitgezonderd 4155, 2528, 6543 en 5733). Bank, winkel, Slayer en
  koken zijn dicht (`PlayerInteractionGuardService.kt:8-48`, `PacketBankingService.kt:409`, `Slayer.kt:99`).
- Rule 4 (Fun Weapons) en wapenbonussen: bij `duelFight` telt de bonus van slot 8 (cape-slot in
  hun nummering) niet mee (`Client.java:2427`).

**Inzet (staking).**

- Items uit de inventaris naar `offeredItems` (`stakeItem`, `Client.java:3082-3147`) en terug
  (`fromDuel`, `:3162-3219`). Alleen verhandelbare items ("You can't trade that item"). Elke wijziging
  wist de bevestigingen. Rate-limit 200 ms. Er is geen aparte munteninterface; coins zijn gewone items.
- Twee bevestigschermen: stap 1 op het regelscherm (`confirmDuelStageOne`,
  `TradeDuelStateMachine.kt:47-75`: controleert stijlen en ruimte), stap 2 op een samenvatting met
  inzet, regels en "Hitpoints will be restored" (`confirmDuel`, `Client.java:3734-3760`).
  Tweede bevestiging van beiden: kleding uit, `startDuel()` voor beiden
  (`TradeDuelStateMachine.kt:78-94`).
- Afbreken (sluiten, lopen, ander openen) geeft de inzet terug (`declineDuel`, `Client.java:3699-3732`);
  `closeOnLogout` doet hetzelfde voor een scherm dat nog open is (`TradeDuelSessionService.kt:54-62`).

**Start.** `startDuel()` (`Client.java:3762-3795`): `canAttack = false`, gebed uit, effecten en
boosts terug naar 0, het gevecht begint na een afteller via forced chat: eerst "It is time to
D-D-D-DUEL!", dan 3, 2, 1, "Fight!" met een tik van 600 ms (`DuelCountdownService.kt:9-41`, 7 stappen).
Daarna `canAttack = true`.

**Einde.**

- Verliezer sterft gewoon (`PlayerDeathTickService.beginDeath`, `.../engine/lifecycle/PlayerDeathTickService.kt:50-56`):
  de tegenstander krijgt `duelWin = true` en `DuelVictory()`. Daarna volgt de normale doodsanimatie, de
  melding "Oh dear you have died!" en een respawn in Yanille op (2604 + rnd(6), 3101 + rnd(3)) (`:69`).
  Items blijven staan: alleen `died()` in de wildernis laat iets vallen (`Client.java:4159`).
- Winnaar (`DuelVictory`, `Client.java:3023-3063`): "You have defeated <naam>!", hitpoints terug naar
  max, aanval gereset. Met inzet: `acceptDuelWon` geeft zijn eigen en de andere inzet terug in de
  inventaris (`:4204-4248`), schrijft `DuelLog` (tabel `GAME_LOGS_PLAYER_DUELS`, `DuelLog.kt:16-42`) en
  een `TradeLog`, slaat beide spelers op (`PlayerSaveReason.DUEL`) en toont scherm 6733 met naam en
  combat level van de verliezer. Zonder inzet alleen `resetDuel()` bij beiden.
- Uitloggen of verbinding kwijt tijdens het gevecht: de ander krijgt direct `duelWin` en `DuelVictory()`
  (`Client.java:1065-1070`). Een inzet staat dan nog in `offeredItems` van de weggevallen speler; die
  gaat naar de winnaar via dezelfde route. Zijn er geen aparte herstelregels voor een servercrash
  (items zitten dan alleen in het geheugen), dan kunnen ze verdwijnen: zie het ontwerp.
- Er is geen forfeit en geen time-out.

**Dodian-bijzonderheden samengevat.** Overal duelleren (geen arena), geen verplaatsing, geen
item-verlies, altijd stilstaan, altijd zonder gebed en potions, "Challenge" moet door beide kanten
gedaan worden, beide spelers vol hitpoints, `::toggleduel` voor admins, uitgebreide logging, spelers
moeten dezelfde account niet tweemaal gebruiken.

## Wat er al is

**In de 240.2-cache** (gecontroleerd in `.data/gamevals-binary/gamevals_generated.dat` en `gamevals.dat`;
de client-interfaces zelf nog niet geopend):

- Interfaces `pvp_arena_legacyduel_options` en `pvp_arena_legacyduel_confirm`. Dat is de **legacy-duel**
  van de Emir's Arena (PvP Arena, 2022), die de oude Duel Arena-regels namaakt. Componenten van
  `options`: `option_melee`, `option_ranged`, `option_magic`, `option_prayer`, `option_potions`,
  `option_food`, `option_forfeit`, `option_movement`, `option_noswitch`, `option_funweapons`,
  `option_showinv`, per kledingslot `duel_wornoption0..13` met `nosign` en `duel_wornicon`,
  de tegenstander (`opponent_name`, `opponent_level`, `opponent_detail`, levels van attack, strength,
  defence, ranged, magic, prayer, hitpoints), `preset_*` (voorinstellingen), `whip_indicator`,
  `acceptdecline` en `acceptwarning`. `confirm` heeft `otherworn0..13`, `otherinv`, `options_display`,
  `options_container`, `options_scrollbar`, `accept`, `decline`. Er is geen `option_specials`; of de
  regel "No Sp. Atk" bestaat moet de dump uitwijzen.
- Clientscripts `duel_initworn` (205), `duel_accept_button` (1443) en `duel_colour_variation` (1444)
  in `.data/gamevals/clientscript.rscm`.
- Variabelen die de interface aansturen, met gamevals-ids (type nog te bevestigen in de cache-dump):
  `dueloptions`=286 (precies varp/varbit 286 zoals Dodian), `duel2accept`=284, `duelwornoptions`=642 met
  `duelwornoptions0..13`=643-656, inventarissen `dueloffer`=134, `duelwinnings`=136, `dueltax`=614,
  `duelholding_dummy`=615, en `pvpa_legacyduel_transmit_iacceptoptions` en
  `pvpa_legacyduel_transmit_iacceptconfirm` (de accepteer-vlaggen).
- Een apart `pvp_arena_unrankedduel` (loadout-duels) en `pvp_arena_*` voor de staging-area: **niet** de
  bedoeling. We willen alleen de legacy-duel.
- Locs `duel_arena_*` (muren, kolommen, "aged"-varianten, bedden, steigers), NPC-/shopsets
  `duel_rottenfruitshop`, `duel_fadli`, `duel_jaraah`, `duel_mubariz` en muziek `music_duelarena`.
  De `*_aged`-locs wijzen erop dat het gebied rond (3360, 3240) nu **ruïnes** zijn met de Emir's Arena
  ernaast. Of de oude arenavloeren (drie vloeren, obstakelvloer) nog in de kaart staan is **nog niet
  gecontroleerd**: zie deeltaak A.
- Dueling-ring-teleports bestaan al: `dbrow.teleport_jewellery_dueling_emir_s_arena`
  (`content/travel/teleport-jewellery`). Dodian heeft geen Duel Arena, dus die teleport blijft zoals hij is.

**In de server:**

- Speleropties: `MiscOutput.setPlayerOp(player, slot, op, priority)` in
  `api/player-output/.../MiscOutput.kt:109` en `clearPlayerOp`. Bij inloggen staan slot 3 "Follow",
  slot 4 "Trade with", slot 8 "Report" (`content/other/login/.../LoginScript.kt:167-172`).
- `content/areas/wilderness/.../WildernessAreaScript.kt:91-128` kent al een `DUEL_FLAG` en zet slot 1 op
  "Challenge" of "Fight" (`setCanPvp(canPvp, duel)`). Niemand zet die vlag nu aan; dit is het haakje
  voor de arena.
- Handlers: `onOpPlayer1..5`, `onApPlayer1..` en `onOpPlayerT/U` (`api/script-advanced`,
  `api/script/.../PlayerScriptEventExtensions.kt`). Voorbeeld: `PvPCombatScript.kt:48-55` en
  `content/other/ironman/.../IronmanScript.kt:15` (`onOpPlayer4` voor "Trade with").
- **Er is geen speler-tot-speler-trade** in de repo. Alleen het label en de ironman-blokkade bestaan.
  De aanvraagstroom moet dus nieuw gebouwd worden; er is geen sjabloon om te kopiëren.
- PvP-aanvallen: `PvPCombat` in `api/combat`; een speler mag alleen aanvallen als alle
  `PvPAttackValidateHook`'s doorlaten (`api/death/.../PvPAttackValidateHook.kt`, voorbeeld
  `WildernessPvPHook.kt`). Dit is waar "alleen mijn duelpartner" afgedwongen moet worden.
- Dood: hooks `PlayerDeathHook`, `PlayerDeathOverrideHook`, `PlayerRespawnHook`, `PlayerDeathPreDropHook`
  (`api/death`), standaardafhandeling in `api/death-plugin/.../StandardPvmDeathHook.kt`. Hier komt
  "geen item-verlies in een duel" en "respawn in de arena-uitgang".
- Itemstroom: `ServerCacheManager`-gegenereerde accessors en de bestaande inventaris- en
  bank-API's in `api/inv-storage`, `api/invtx`. Voorbeeld van tests voor itemstromen: de
  banktests uit commit `ef6e5e5fe` ("Bank: wire up integration tests, item-flow dupe tests").
- Admin-commando's: `content/other/commands` en `api/cheat` (`onCommand`, `cheat { ... }`, rechten via
  `requiredRights`).

## Voorgesteld ontwerp

Nieuwe module `content/minigames/duel-arena/` (package `org.rsmod.content.minigames.duelarena`) met een
`-pack` voor gamevals en eventuele dbtables. Geen aanpassingen in `api/` behalve waar hieronder staat.

**Aanvraagstroom.**

- Slot 1 (en alleen daar) krijgt "Challenge" voor spelers in het duelgebied (zie arena). Buiten de
  arena bestaat er geen duelknop (Dodian had hem overal, maar Dodian had geen arena; zie vraag 1).
- `onOpPlayer1` stuurt een uitdaging: beide spelers krijgen een chatbericht "<naam> wishes to duel with
  you." (chatfilter `chat_trade_text` bestaat in de cache). Een uitdaging is open tot de uitgedaagde
  terug-challenget, een van beiden wegloopt of 30 seconden voorbij zijn. Dit is een bewuste
  verbetering op Dodian, dat geen time-out had. Zie vraag 5.
- Dezelfde guards als Dodian, met dezelfde meldingen: bezig, in gevecht, wildernis, `::toggleduel` uit,
  zelfde account tweemaal.
- Per duel één `DuelSession` (alleen runtime) met de twee spelers, regels, inzet en fase
  (`REQUESTED`, `RULES`, `CONFIRM`, `COUNTDOWN`, `FIGHT`, `ENDED`). Toestand die de client moet zien, gaat
  via varps/varbits (`dueloptions`, `duel2accept`, `duelwornoptions`) en niet via attrs (zie
  `AGENTS.md`, "State storage"). Alleen de sessie zelf, een niet-serialiseerbaar object, mag een attr zijn.

**Regels-interface.** Hergebruik `pvp_arena_legacyduel_options` en `pvp_arena_legacyduel_confirm`. Zij
horen bij de cache en zijn al in Jagex-stijl; er hoeft niets nieuws gebouwd te worden volgens de
interfaceregels in `AGENTS.md`. De server opent ze met `ifOpenMainSidePair` (of de dichtstbijzijnde
variant) en stuurt de clientscripts van de interface aan. De exacte `runClientScript`-argumenten volgen
uit de dump in deeltaak A en uit [osrs-dumps](https://github.com/Joshua-F/osrs-dumps) (zoek
`pvp_arena_legacyduel_options.if3` en `duel_initworn`). Regels die de interface kent maar de server
niet kan afdwingen worden niet aangeboden of grijs gezet (zie vraag 3).

Regels in het ontwerp (de legacy-set): No Ranged, No Melee, No Magic, No Prayer, No Drinks, No Food,
No Forfeit, No Movement, No Weapon Switch (`option_noswitch`), Fun Weapons, plus de kledingslots.
Dit is wat de cache-interface aanbiedt; Dodian's "No Sp. Atk" en "Obstacles" komen er alleen bij als de
interface ze heeft (anders vervalt Obstacles, en kan Sp. Atk een extra regel in de bestaande
interface zijn; vraag 3).

Afdwingen in de server, per regel een eigen testbare plek:

| Regel | Waar |
|---|---|
| Melee/Ranged/Magic uit | `PvPAttackValidateHook` op de stijl van de aanval (magic ook bij spells en autocast) |
| Prayer uit | `onOpHeld`/prayer-tab: aanzetten weigeren; bij start alle gebeden uit |
| Drinks / Food uit | `onOpHeld` op consumables: weigeren met melding; Karambwan en combo-eten tellen als food |
| Movement uit | beide spelers vast op hun startpositie (`player.walk`-guard), niet via een permanente `inDuel`-blokkade |
| Forfeit | zonder "No Forfeit" mag je het duel opgeven via de uitgang of een trapdoor (vraag 4); met de regel niet |
| Weapon switch uit | `onOpHeld` op wield-ops weigeren tijdens `FIGHT` |
| Kledingslots uit | bij de start de slots leegmaken (naar inventaris), wearpos-guard tijdens het duel |
| Fun Weapons | alleen wapens uit een lijst (cache-enum `duel_fun_weapons`) |

**Arena.** Twee opties; welke het wordt is vraag 1:

1. Het oude Duel Arena-gebied bij Al Kharid (rond 3360, 3240) als de kaart de vloeren nog heeft.
2. Een eigen duelplek op Dodian-kaart (bijvoorbeeld bij Yanille) met een afgebakende vloer.

In beide gevallen: een gebied (`area.duel_arena_*` in de `-pack`), de spelers worden bij de start
op twee tegenoverliggende tegels gezet, de tegenstander krijgt de speleroptie "Fight" via
`setCanPvp(true, duel = true)`, en bij het einde gaan beide spelers naar een vaste uitgangstegel.
De wildernis-optie blijft los (duels werken niet in de wildernis, net als Dodian).

**Inzet.** Besluit nodig (vraag 2). Als ja, dan:

- De legacy-interface in de cache heeft duidelijke aanwijzingen voor een inzetpaneel (`otherinv`, de
  inventarissen `dueloffer` en `duelwinnings`), maar het is niet bevestigd dat de client-scripts nog
  werken. Is het paneel er niet of stuk, dan bouwen we de inzet als een eigen onderdeel met de
  standaardcomponenten uit `AGENTS.md` (steel border, standaardframe, 16px scrollbar), gebaseerd op de
  trade-interfaces `trademain`/`tradeoffer`/`tradeconfirm` in de cache.
- Itemveiligheid volgt de regels van `AGENTS.md`. Alle verplaatsing gaat via een transactie (`api/invtx`)
  die in één stap zowel uit de inventaris haalt als in de `dueloffer`-inventaris legt; de inzet staat
  tijdens het duel in een eigen inventaris en niet in het geheugen van de sessie, zodat een
  servercrash niets laat verdwijnen.
- Uitwerking per gebeurtenis:
  - Aanbieden en terugnemen: controle op slot en aantal bij het nemen; een item dat tussen
    controle en nemen verdwijnt, geeft niets.
  - Stapels: nooit boven `Int.MAX_VALUE` (bij de winnaar uitbetalen kan dit raken; dan lukt de uitbetaling
    niet en gaat het restant terug naar de inzetinventaris en de bank, nooit verloren).
  - Elke wijziging van inzet of regels wist beide bevestigingen (anders kun je na bevestigen nog
    wisselen, het bekende oplichtmiddel).
  - Genoeg ruimte voor alle teruggekregen items en uitgezette kleding, anders weigert stap 1.
  - Annuleren, uitloggen of een tijdslimiet geven elk de inzet aan de eigenaar terug.
  - Na afloop gaat de volledige inzet van beide kanten naar de winnaar; bij gelijkspel of crash ontvangt
    iedereen zijn eigen inzet.
  - Herstart/crash: de inzetinventaris is persistent (zoals de bank) en wordt bij het inloggen
    teruggegeven als het duel niet meer bestaat.
- Alleen verhandelbare items; ironman-accounts mogen niet inzetten (bestaat al voor trade:
  `IronmanRestrictions.blockTrade`, bevestigen of dat hier hergebruikt kan worden).
- Loggen zoals Dodian (`DuelLog`): een nieuwe regel in de bestaande logtabel of in het logsysteem van deze
  server (te kiezen door de coördinator).

**Einde van het duel.**

- Verliezer: geen item-verlies, geen skull. Gebruik een `PlayerDeathOverrideHook` die alleen voor
  `FIGHT`-spelers greep; de verliezer verschijnt op de uitgang met volle hitpoints en zonder gebed.
- Winnaar: melding "You have defeated <naam>!", hitpoints en gebed terug naar max, boosts weg,
  tegenstanders-gegevens in het overwinningsscherm (Dodian: scherm 6733, alleen met inzet).
- Opgeven (met forfeit toegestaan): de opgever verliest.
- Uitloggen of verbinding kwijt: wint de ander. De server moet dit ook doen bij een crash-herstart
  (sessie weg, inzet terug) en nooit blijven hangen op `FIGHT`.
- Time-out van het duel (bijvoorbeeld 10 minuten): beide krijgen hun inzet terug (vraag 5).

**Wereldschakelaar.** `::toggleduel` (admin), zoals op Dodian: een veld in de duelmodule met een yell.
Eventueel ook een veld in `game.yml` voor de standaardwaarde. Het commando hoort in de lijst van
[T32-voorstel.md](T32-voorstel.md) (regel 193 noemt het al).

## Wat de agent moet doen

Eerst de hoofdchat (deeltaak A: het is werk met de cache, dus een agent zonder gradle kan het niet).

**A. Onderzoek in de cache (hoofdchat, geen agent).**

1. Dump de interfaces: in de client `list_interfaces`, `dump_interface` en `screenshot` voor
   `pvp_arena_legacyduel_options` en `pvp_arena_legacyduel_confirm`; leg vast welke componenten er
   zijn, welke clientscripts erbij horen, en of er een inzetpaneel is.
2. `gradlew :or-cache:dumpLocs -Plocs=3312:3200:3392:3290` en kijk of de `duel_arena_*`-locs er nog
   staan, en op welke vloer. Doe hetzelfde rond de Emir's Arena.
3. Schrijf de uitkomst onder "Resultaat van deeltaak A" in dit bestand. Daarna kunnen de andere deeltaken
   beginnen en kan vraag 1 en 3 beantwoord worden.

**B. Module en sessie (Sonnet).** `content/minigames/duel-arena/` met `build.gradle.kts` (kopieer van
`content/other/yell`), `-pack` met `gamevals.toml`, `DuelSession`, de fasen en de guards van
`duelReq`. `onOpPlayer1` voor "Challenge", uitdagingen met time-out. Eigen ids in de `gamevals.toml`
(range kiezen na `grep` in alle `gamevals.toml`, hoger dan 64678 zoals de bestaande modules).
Bestanden: alleen de nieuwe module.

**C. Regelsinterface (Sonnet).** Openen van `pvp_arena_legacyduel_options`, regels en kledingslots
aan/uit zetten via varps/varbits, beide kanten synchroon, bevestiging wissen bij elke wijziging,
stap 1 (volle hitpoints, minstens één stijl, ruimte in inventaris), stap 2 met
`pvp_arena_legacyduel_confirm`. Hangt af van A en B.

**D. Regels afdwingen en het gevecht (Sonnet).** Een `PvPAttackValidateHook` voor "alleen je duelpartner",
de afteller (3, 2, 1, Fight!), de regeltabel hierboven, `setCanPvp(true, duel = true)` voor de
"Fight"-optie. Hangt af van B en C.

**E. Inzet (Sonnet, alleen als vraag 2 "ja" is).** De inzet-inventaris, het aanbieden en terugnemen,
uitbetalen, herstel na uitloggen of herstart, `DuelLog`. Plus de verplichte tests (hieronder).

**F. Arena, einde en uitloggen (Sonnet).** Het gebied, de startposities, de uitgang, de dood zonder
verlies (`PlayerDeathOverrideHook`), de overwinning, opgeven, uitloggen en verbinding kwijt tijdens
`FIGHT`.

**G. `::toggleduel` en documentatie (Haiku).** Het commando, een yell, `docs/duels.md` (kort) en de
regel in `docs/agent-tasks/README.md`.

**H. Tests (Sonnet; elke deeltaak levert de eigen tests af).** Zie hieronder.

### Verplichte tests (`AGENTS.md`)

Voor alles wat items verplaatst (alleen als er inzet is, en voor de kledingslots die uit moeten):

- Volle inventaris halverwege (het hele duel wordt teruggedraaid; niets gaat verloren).
- Stapel boven `Int.MAX_VALUE` bij uitbetalen.
- Dubbel of in dezelfde tik klikken op aanbieden, terugnemen, bevestigen en annuleren.
- Een aangeboden item dat tussen controle en nemen weggegooid, gebankt of verbruikt wordt.
- Totaal van elk item voor en na (inzet, winnaar, verliezer, kleding): er is niets bijgekomen of kwijt,
  ook bij afbreken, uitloggen, herstart en dood door iets anders dan de tegenstander.
- Aanbieden na de eerste bevestiging, en bevestigen na een wijziging van de ander (oplichting).

Voor logica: de afteller (`DuelCountdown`), het wissen van bevestigingen, welke regel welke aanval
blokkeert (een tabeltest over alle stijlen en regels), het bepalen van de winnaar bij gelijktijdige dood.

## Buiten deze taak

- Geen `pvp_arena_unrankedduel`, loadouts, rank points, staging-area, scoreboard of spectators.
- Geen aanpassing van de bestaande wilderniscode, behalve het gebruik van `setCanPvp(duel = true)`.
- Geen speler-tot-speler-trade bouwen; als de trade er later komt, kan de inzet daarop aansluiten.
- Geen gokken met munten buiten een duel; het casino blijft uit (T29).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen (alleen de
  hoofdchat doet dat).

## Klaar als

- [ ] Compileert (`gradlew :content:minigames:duel-arena:compileKotlin`).
- [ ] Tests voor logica en itemstromen slagen (`gradlew :content:minigames:duel-arena:test` en
  `:integration`), met de dupe-gevallen hierboven.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.
- [ ] Cache gebouwd (`buildCache`) als `-pack` of gamevals veranderd zijn.
- [ ] Geen constante in Kotlin met spelgegevens (regels, fun-wapens, startposities staan in de cache).
- [ ] `docs/agent-tasks/README.md` op 🧪 en de regels in `OVERDRACHT.md` en `dodian-roadmap.md` die duels
  "nooit" noemen zijn bijgewerkt.

## Test in de client (door de hoofdchat)

Tools van de OpenRune-Developer-Tools-MCP (zie `docs/client-mcp.md`). Twee spelers nodig: de gebruiker
logt zelf in met account 1; een tweede client of een bot voor account 2.

1. `::toggleduel` aan en uit: als het uit is geeft Challenge "Dueling has been temporarily disabled".
2. `get_player_menu`/rechtsklik op de tweede speler: staat "Challenge" op slot 1 (alleen in het
   duelgebied)? `click_menu_option` en kijk in `get_chat_history` naar "wishes to duel with you".
3. Terug-challengen: opent de regelsinterface? `screenshot {interfaceId}` en `dump_interface` voor
   `pvp_arena_legacyduel_options`: staan de opponent-naam en -levels erin, kloppen de rule-tekst en kleuren?
4. Regels aan en uit, aan beide kanten: `get_var_history {sinceMs: 3000}` voor `dueloptions` (286) en
   `duelwornoptions`; beide spelers zien hetzelfde. Een wijziging wist "Other player has accepted".
5. Bevestig stap 1 met één speler gewond (melding), met alle drie de stijlen uit (melding), met een volle
   inventaris (melding), en daarna goed. Stap 2: `screenshot` van `pvp_arena_legacyduel_confirm`.
6. Afteller: `get_chat_history`/forced chat "3, 2, 1, Fight!"; aanvallen vóór "Fight!" mislukt.
7. Per regel een aanvalspoging: No Melee, No Ranged, No Magic, No Prayer, No Drinks, No Food, No Movement,
   No Weapon Switch, een uitgezet kledingslot. De juiste melding en niets lekt door.
8. Aanvallen op een derde speler of NPC tijdens het duel: geweigerd.
9. Winst en verlies: verliezer sterft, krijgt geen item-verlies en verschijnt op de uitgang; winnaar krijgt
   de melding en volle hitpoints. `get_inventory {inventoryId: 93}` voor en na bij beide.
10. Uitloggen tijdens `FIGHT` en tijdens de bevestigingen: de ander wint, resp. het scherm sluit; inzet
    terug. Server herstarten midden in een duel met inzet: na inloggen staan de items weer terug.
11. Met inzet: items en coins aanbieden, terugnemen, wijzigen na bevestigen (bevestiging weg),
    totaal van beide spelers voor en na vergelijken.

## Resultaat van deeltaak A

(Door de hoofdchat in te vullen: welke componenten de interfaces hebben, of er een inzetpaneel is, of de
oude arenavloeren in de kaart staan, en de gebruikte clientscript-argumenten.)

## Open vragen

Beslist is al: de regels en interfaces van het legacy-duel van OSRS (besluit 11 december). Beslist moet
nog worden:

1. **Waar is de arena?** (a) het oude Duel Arena-gebied bij Al Kharid (rond 3360, 3240), als de kaart het
   nog heeft; (b) een eigen duelplek op Dodian-grond (bijvoorbeeld bij Yanille) met een afgebakende vloer,
   of (c) Dodian-stijl: overal buiten de wildernis, zonder arena. Voorstel: (b), want de Duel Arena in
   Al Kharid ligt ver van het Dodian-thuisgebied en is in OSRS vervangen door de Emir's Arena. Moet
   elk duel op een eigen vloer (apart exemplaar per duel) of delen alle duels één arena?
2. **Inzet: ja of nee?** Dodian had inzet in items en coins. In OSRS bestaat inzet sinds 2022 niet meer.
   Met inzet: dubbele bevestiging, uitbetaling, logging, en veel meer testwerk (de verplichte dupe-tests).
   Zonder inzet blijft er een duel met alleen regels en vriendschappelijk gevecht. Voorstel: eerst zonder
   inzet bouwen (deeltaken B, C, D, F, G) en inzet als aparte vervolgtaak E.
3. **Welke regels?** De interface heeft de legacy-set (zie "Wat er al is"). Dodian had ook "No Sp. Atk" en
   "Obstacles", die in de legacy-interface mogelijk niet bestaan. Moeten we "No Sp. Atk" als extra regel
   toevoegen (eigen component) of weglaten? Voorstel: alleen wat de interface heeft, en Dodian's
   altijd-aan-regels (stilstaan, geen gebed in het gevecht) vervangen door de keuzes van de speler.
4. **Opgeven (forfeit):** mag je opgeven (via een uitgang of trapdoor in de arena)? Dodian had het niet.
   De legacy-regel "No Forfeit" heeft alleen zin als het kan. Voorstel: ja, via een uitgang in de arena,
   tenzij "No Forfeit" is aangevinkt.
5. **Time-outs:** uitdaging vervalt na 30 s, een duel is maximaal 10 minuten (daarna gelijkspel). Akkoord,
   of liever geen limiet zoals op Dodian?
6. **Winst na overlijden:** de verliezer respawnt in de arena-uitgang (voorstel) of in Yanille zoals
   Dodian (`PlayerDeathTickService.kt:69`)?
7. **Wie mag duelleren:** ironman-accounts (alleen zonder inzet), combat-level- of rang-eisen, en de
   afstandsregel (moeten beide spelers in de arena-hal staan om te challengen)?
8. **Logging:** `DuelLog` schrijft op Dodian in een SQL-tabel. Hier ook naar de database of naar het
   serverlog? Hangt samen met de Central Server (OVERDRACHT, sectie 1).
9. **Tegenstrijdige documenten:** `OVERDRACHT.md` regel 152 en `docs/dodian-roadmap.md` regel 114 noemen
   duels nog "bewust nooit" resp. "niet doen"; `docs/agent-tasks/T32-voorstel.md` regel 193 verwacht ze
   terug. Mag de hoofdchat die regels aanpassen?

## Besluiten van de gebruiker (11 december 2026)

Deze gaan voor op de voorstellen en open vragen hierboven.

1. **Plek:** overal duelleren zoals Dodian (buiten de Wilderness), geen arena en geen teleport.
2. **Inzet:** ja, staken bouwen, volledig dupe-proof (items in een persistente inventaris, transactie via `api/invtx`, dupe-tests verplicht).
3. **Regels:** de OSRS legacy-duelregels uit de cache-interface.
4. **Opgeven:** mag, behalve als "No Forfeit" aanstaat.
5. **Tijd:** een uitdaging vervalt na 30 seconden; een gevecht heeft geen tijdslimiet.
6. **Verliezer:** respawnt gewoon in Yanille, verliest niets behalve de inzet.
7. **Wie:** iedereen. Ironmen mogen duelleren maar niet staken (ironman-regels blokkeren ruilen).
8. **Log:** elk duel in de database: beide spelers, regels, inzet van beide kanten, winnaar, tijd en reden van het einde (dood, opgeven, uitloggen).
