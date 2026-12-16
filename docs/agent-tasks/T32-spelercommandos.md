# T32: Spelercommando's van Dodian (samen met T33)

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Elke speler heeft de handige commando's van Dodian: zien wie er online is, eigen max hits, de
prijs van een item, en snel naar de regels, highscores, droplijst, nieuws of een meldpagina.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/command/player/PlayerCommands.kt`:

- `::players`: chatbericht "There are currently N players online!" en een scrollvenster met per
  speler de titel (Mod/Admin), de naam en het combat level. Maximaal 100 regels, met een melding
  als er meer online zijn.
- `::max`: drie chatregels met de melee-, ranged- en magic-max hit (met strength-bonus en
  magic-damage-bonus erachter).
- `::price <itemnaam>`: de prijs van een item.
- `::rules`, `::droplist` (en `::drops`), `::news`, `::highscores [naam] [naam2]`: openen een pagina
  op de website.
- `::bug`, `::report`, `::suggest`, `::request`: openen een forumpagina.
- Niet overnemen: `::latestclient`, `::thread`, `::noclip`, `::slay_sim` (alleen voor Dodian's
  eigen client, forum of als test).

## Wat er al is

- Voorbeeld van een commando voor iedereen: `content/other/yell/` (`YellScript`, `onCommand` met
  `cheat { ... }`). Rechten werken via `requiredRights` in `api/cheat/.../CheatHandlerBuilder.kt`:
  laat die leeg, zodat elke speler het mag.
- Max hit-formules: `api/combat/combat-formulas/.../maxhit/` (`melee/`, `ranged/`, `magic/`,
  per soort een PvN- en PvP-variant).
- Itemprijzen: `api/market/.../MarketPrices.kt`.
- Spelers online: `PlayerList` (zie `YellScript` en `content/other/server-banner`).
- Een scrollvenster met tekst: de quest-scroll in `content/quest/.../manager/QuestScrollScript.kt`
  laat zien hoe je regels in een scroll zet.
- Een webpagina openen: de client heeft daar een clientscript voor (zoek in
  [osrs-dumps](https://github.com/Joshua-F/osrs-dumps/tree/master/script) op `openurl`). Zoek
  eerst of de server al ergens een URL opent (`grep -ri openurl`).
- `ServerConfig` in `api/server-config/.../ServerConfig.kt` (velden met `@JsonProperty`, KDoc,
  voorbeeld in `game.example.yml`).

## Wat de agent moet doen

1. Nieuwe module `content/other/player-commands/` (package `org.rsmod.content.other.playercommands`),
   met dezelfde `build.gradle.kts` als `content/other/yell`.
2. Voeg aan `ServerConfig` een blok `links` toe met optionele URL's: `rules`, `highscores`,
   `droplist`, `news`, `bug`, `report`, `suggest`, `request`. Documenteer het in
   `game.example.yml` (uitgecommentarieerd).
3. Maak de commando's:
   - `::players`: zoals op Dodian, met de crown van de speler in plaats van de tekst Mod/Admin
     (zie `YellScript.crown()`), de naam en het combat level.
   - `::max`: melee-, ranged- en magic-max hit tegen een gewone NPC (de PvN-formules), in de
     kleuren van Dodian (`FF8000`, `0B610B`, `292BA3`). Magic: de max hit van de spell die op
     autocast staat; staat er niets op autocast, zeg dat dan.
   - `::price <naam>`: zoekt het item op naam (exacte naam eerst, anders de eerste die erop lijkt)
     en toont de prijs uit `MarketPrices`, met getallen als "1,500". Geen item gevonden of geen
     prijs: een duidelijke melding.
   - `::rules`, `::droplist`, `::drops`, `::news`, `::bug`, `::report`, `::suggest`, `::request`:
     openen de URL uit `links`. `::highscores` voegt `?player1=naam&player2=naam` toe zoals Dodian
     (underscores worden spaties, URL-encoded). Staat een URL niet in de config: "This page is
     not available yet."
4. Elk commando krijgt een `desc`, zodat het in de commandolijst staat.
5. Tests: alleen voor de logica die fout kan gaan zonder dat je het in de game ziet: het opbouwen
   van de highscores-URL en het zoeken van een item op naam. Commando-bedrading hoeft geen test.

## Buiten deze taak

- Geen website- of portaalcode; alleen links openen.
- Bestaande admin-commando's (`content/other/commands`) niet aanraken.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] `gradlew :content:other:player-commands:compileKotlin` slaagt.
- [ ] De tests slagen.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.
- [ ] Het stukje `game.yml` dat de hoofdchat moet invullen (met lege of voorbeeld-URL's).

## Test in de client (door de hoofdchat)

1. `::players`: chatregel met het aantal en een scroll met jezelf erin.
2. `::max` met en zonder wapen: drie regels in de juiste kleuren.
3. `::price shark` en `::price bestaatniet`.
4. `::rules` zonder URL in de config: "This page is not available yet."; met URL: de browser
   opent de pagina.
5. Een gewone speler (geen admin) kan alle commando's gebruiken.

## Aanpassing 16 december: jail eruit, echte Report-knop

- `::jail`, `::unjail` en `JAIL_COORD` zijn verwijderd uit `StaffCommands.kt`. Wie zich misdraagt
  krijgt mute, kick of ban; voor een gesprek neemt staff de speler apart.
- `::report` is geen commando meer: `links.report` is uit `ServerConfig` en `game.example.yml`
  gehaald. De Report-knop in de chatbalk doet dit nu zelf.
- Flow: de knop (`component.chatbox:reportabuse`, optie "Report abuse") opent
  `interface.reportabuse` in de chatbox (`AbuseReportScript`). De client stuurt na de regelkeuze
  het `SendSnapshot`-pakket; `SendSnapshotHandler` (api/net) geeft dat door aan
  `AbuseReports.sink`. Daar wordt de naam en regel gecontroleerd (`AbuseReportPolicy`: geen
  zelfreport, onbekende regel of ongeldige naam, 10 seconden wachttijd), opgeslagen in de tabel
  `abuse_reports` (wordt zelf aangemaakt), krijgt online staff (moderator+) een regel
  `[REPORT] ...` en krijgt de melder "Thank you, your abuse report has been received."
- Staat het vinkje "Mute player" aan en is de melder moderator of hoger (en rangt hoger dan het
  doelwit), dan wordt de speler 48 uur gemute via dezelfde route als `::mute`.
- "Report game bug" (optie 4 van dezelfde knop) geeft alleen een melding; de bugreport-interface
  is niet gebouwd.
- Test in de client: Report klikken, speler kiezen, regel kiezen; rij in `abuse_reports`; staff
  ziet de regel; mute-vinkje alleen als moderator.
