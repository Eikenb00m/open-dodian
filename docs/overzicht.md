# Overzicht: waar staat wat

Stand van **28 december 2026**. Begin hier als je kwijt bent welke code waar staat of wat er live
draait. Werk dit bestand bij na elke merge of uitrol.

Verder lezen:

- [Extra world of een compleet nieuwe server](extra-world-en-nieuwe-server.md)
- [Lokaal testen met RSProx](lokaal-testen.md)
- [Upgraden naar revisie 243](upgrade-revisie-243.md)
- [Wat we aan OpenRune kunnen bijdragen](bijdragen-aan-openrune.md)
- [Uitrol op Unraid](../deploy/unraid/README.md), [tunnel](../deploy/unraid/tunnel/README.md),
  [back-ups](../deploy/unraid/backup/README.md)
- [Overdracht voor agents](agent-tasks/OVERDRACHT.md) en de [roadmap](dodian-roadmap.md)

## Hoe het samenhangt

```text
 Windows/Mac: Uberon-launcher ─┐
 Browser: ClientLabs ──────────┴─ wss://web.uberon.net ─┐
                                                        │
 Launcher, ClientLabs, forum ──── https://api.uberon.net ┤  Cloudflare Tunnel
                                                        ▼
 ┌─ Unraid, Docker-netwerk "dodian" ────────────────────────────────────────┐
 │  dodian-tunnel ──► dodian-game:8091   (WebSocket naar gamepoort 49594)   │
 │        └─────────► dodian-central:8080 (alleen de toegestane paden)      │
 │                                                                          │
 │  dodian-game ──world-link 9091──► dodian-central ──► dodian-postgres     │
 │  dodian-game ──saves──────────────────────────────► dodian-postgres      │
 │  dodian-admin-web ──/api──► dodian-central                               │
 └──────────────────────────────────────────────────────────────────────────┘
 Webhost: uberon.net = phpBB-forum + /launcher/ (instellingen en installers)
```

Er staat geen poort open op de router. De game gaat via de WebSocket door de tunnel.

## De repo's

| Map in `Documents/GitHub` | GitHub | Zichtbaar | Wat |
|---|---|---|---|
| `open-dodian` | `Eikenb00m/open-dodian` | openbaar | De gameserver (fork van OpenRune-Server) en alle projectdocs |
| `Ub3rOn-Central-Server` | `Ub3rOn/OpenRune-Central-Server` | openbaar | Central: accounts, worlds, realms, beheerpaneel, forum-API, Discord-bot |
| `dodian-forum` | `Eikenb00m/dodian-forum` | privé | phpBB-extensies en de forumstijl |
| `uber-osrs-launcher` | `Eikenb00m/uber-osrs-launcher` | privé | De Uberon-launcher (fork van de RSProx-launcher) |
| `uber-osrs-portal` | `Eikenb00m/uber-osrs-portal` | privé | Lokaal hulpmiddel voor spawns, drops, gebieden en branding |
| - (alleen op GitHub) | `Eikenb00m/uberon-bugs` | privé | De buglijst uit Discord en van het forum: alleen issues. Zie [bugs oppakken](agent-tasks/bugs-oppakken.md) |

Alleen om in te kijken, niet in gebruik voor onze server: `OpenRune-Server`, `OpenRune-Central-Server`
(schone forks voor bijdragen), `Dodian-OpenRune-Server` (eerdere poging) en `ub3r-monorepo` (de
originele Dodian).

open-dodian en Central zijn **openbaar**. Zet er nooit wachtwoorden, sleutels, tokens of het
publieke thuisadres in.

## Wat live draait en uit welke branch

| Onderdeel | Branch | Commit | Staat op GitHub? |
|---|---|---|---|
| Gameserver (revisie 243) | open-dodian `merge-openrune`, sinds 29 december ook in `main` | `12bcd4886` (pakket van 28 december) | ja, in `main` |
| Central | Ub3rOn-Central-Server `main` | `7ae8075` | ja |
| Forum | dodian-forum `main` | extensie `bugtracker` uit `50104d4`; de rest `29305b4`, plus de Play-pagina | ja |
| Launcher | uber-osrs-launcher `feature/uber-launcher` | laatste (wordt aan gewerkt) | ja, tot `09d36e2`; push nieuwe commits zelf |

De branches zijn afgeleid uit git en de notities; de draaiende containers zijn hiervoor niet
uitgelezen.

**Werk voortaan vanuit `main`.** Die heeft in alle drie de repo's dezelfde programmacode als live, op de pc en op
GitHub. Central heeft in `main` ook een herstelde test.

In de hoofdmap van open-dodian staan de cache en `game.yml` op 243. Die `game.yml` is voor
[lokaal testen](lokaal-testen.md) en raakt de live database niet.

De workflow "Sync OSRS Revision" is voor 241 overgeslagen: die commit zelf op `main` en publiceert een
openbare serverrelease. Daardoor ontbreekt de release `gamevals-241`, die de controles op pull requests
nodig hebben. Alleen die maken kan met de workflow "Publish Revision Gamevals".

### Revisie 243

Uberon draait sinds ongeveer 29 december op 243; heel OpenRune is daarvoor samengevoegd. Zie
[het stappenplan](upgrade-revisie-243.md). Haal OpenRune daarna niet zomaar weer binnen: dat kan de revisie
verhogen en dan kan niemand meer inloggen.

De revisie staat op vier plekken, en die moeten gelijk zijn: `config/game.yml`, `javConfig.revision`
van Central, `runeliteCommit` in de launcher-instellingen (RuneLite 1.13.4 is de laatste voor 241) en
de gebouwde cache.

## De branches

In Central en het forum is er alleen `main`. open-dodian heeft deze:

| Branch | Wat |
|---|---|
| `main` | Hoofdlijn: revisie 243 |
| `merge-openrune` | De branch waaruit 243 live ging, met werkmap `build/ws243`. Zit helemaal in `main` en kan weg |
| `rev-241-websocket` | De oude 241-versie. De werkmap is op 29 december verwijderd; de branch staat nog op GitHub |

Daarnaast staan er drie `fix/`-branches voor de pull requests bij OpenRune; zie
[bijdragen-aan-openrune.md](bijdragen-aan-openrune.md).

De launcher werkt nog op `feature/uber-launcher`.

Alle verwerkte branches zijn op 28 december verwijderd, ook op GitHub. In `.claude/reservekopie-2026-12-28` op de
pc staan hun commitnummers, de verwijderde WebSocket-code van OpenRune en de lokale kopie van PR 262.
Verwijder werkmappen met `git worktree remove`, niet met de Verkenner.

### Nog niet gecommit

- `docs/agent-tasks/TD8-*.md` (4) in open-dodian: van de launcher-sessie.

De Play-pagina van het forum staat online op `https://uberon.net/app.php/play`, met opzet **alleen voor
ingelogde leden**; een gast krijgt "not available". De downloadlink van de launcher is nog niet ingevuld. De
stappen staan in de README van `dodian-forum`.

## Testen

| Repo | Commando | Let op |
|---|---|---|
| open-dodian | `gradlew test integration --continue` en `gradlew :or-cache:checkGamevals` | Java 21 |
| Central | `gradlew test` | Zet `JAVA_HOME` op Java 21; Gradle 8.14 start niet op Java 25 |
| dodian-forum | `php tools/<naam>_check.php` (vier scripts) | Gebruikt alleen testgegevens |

De rang van een moderator heet overal `MOD`: in Central, de gameserver en het forum. Verander die naam niet
in één van de drie.

## Adressen en poorten

| Adres | Gaat naar | Van buiten bereikbaar |
|---|---|---|
| `https://uberon.net` | Forum bij de webhost | ja |
| `https://uberon.net/launcher/` | Instellingen en installers van de launcher | ja |
| `https://api.uberon.net` | Central, alleen de paden in de [tunnel-README](../deploy/unraid/tunnel/README.md) | ja |
| `https://api.uberon.net/droplist/` | `dodian-droplist`: de droplijst en de plaatjes voor het forum ([README](../deploy/unraid/droplist/README.md)) | ja |
| `wss://web.uberon.net` | WebSocket van de gameserver | ja |
| `https://play.uberon.net` | De webclient, gehost door ClientLabs. Gebruik altijd `https`; via `http` klopt het gameadres niet | ja |

### Welk adres gebruiken de clients?

In de openbare worldlijst staat voor world 1 `10.0.0.46`. Dat is geen probleem (nagegaan in de code op
28 december 2026):

| Client | Verbindt met | Worldlijst |
|---|---|---|
| Uberon-launcher | `gameUrl` uit `launcher.json`: `wss://web.uberon.net/` | Van Central; de launcher vervangt het adres van elke world |
| ClientLabs | vast adres uit hun instellingen: `wss://web.uberon.net:443/game` | **Werkt niet**, zie hieronder |
| RSProx, thuis | gebruikt mogelijk wel het worldadres (niet nagegaan) | Van Central |

Laat `10.0.0.46` dus staan zolang je thuis met RSProx test.

**Bekend punt bij ClientLabs** (`https://play.uberon.net`, ook `https://play.clientlabs.dev/uberon`): "Click to switch" op het inlogscherm doet
niets en er staat "World 510". Hun client vraagt de lijst op bij `/worldlist` op hetzelfde adres, en dat geeft 404,
omdat `worldListUrl` voor Uberon niet is ingevuld. Onze kant klopt: Central geeft de lijst en staat andere
websites toe. Dit blijft voorlopig zo; de eigenaar van Uberon is betatester en overlegt zelf met ClientLabs.

| Container | Poort in het netwerk | Poort op Unraid | Van buiten |
|---|---|---|---|
| `dodian-game` | 49594 (game), 8091 (WebSocket) | 49594 | alleen de WebSocket, via de tunnel |
| `dodian-central` | 8080 (http), 9091 (world-link) | 8070, 9071 | alleen de toegestane paden |
| `dodian-admin-web` | 80 | 8071 | **nooit** |
| `dodian-postgres` | 5432 | 5433 | **nooit** |
| `dodian-tunnel` | - | - | maakt zelf verbinding met Cloudflare |
| `dodian-bugs` (bugbord, eigen netwerk) | 8072 | 8072 | **nooit**, er zit geen inlog op |
| `dodian-droplist` (eigen netwerk met de tunnel; start hem vóór de tunnel) | 80 | - | alleen `/droplist/`, via de tunnel |

Op dezelfde Unraid draait ook een oudere server, `openrune`. Die staat los van Uberon; blijf ervan af.

## Waar de geheimen staan

Alleen de plek, nooit de waarde.

| Geheim | Plek |
|---|---|
| RSA-sleutel van de server (`game.key`) | `.data/game.key` op de pc en `dodian-game/config/game.key` op Unraid |
| World key en databasewachtwoord van de game | `dodian-game/.env` op Unraid |
| Wachtwoord van Postgres | `.env` van het compose-project `dodian` op Unraid |
| Tunneltoken | `dodian-tunnel/.env` op Unraid |
| Registratiegeheim | Central (`OPENRUNE_REGISTRATION_SECRET`) en het ACP van het forum |
| Discord-bot en OAuth2 | Instellingen van Central en het ACP van het forum |
| GitHub-sleutel en model-sleutel van de bugtracker | Het deel `bugs` van `discord-settings.yml` op de server |
| GitHub-sleutel en model-sleutel van het bugbord | `dodian-bugs/.env` op Unraid |
| Geheim tussen het forum en de bugtracker | `forum-secret` in `discord-settings.yml` en het ACP van het forum |
| Privésleutel voor launcher-updates | Bij de eigenaar; zie de README van de launcher |

Raakt `game.key` kwijt, dan moeten alle clients een nieuwe publieke sleutel krijgen. Raakt de
updatesleutel kwijt, dan krijgen bestaande launchers geen updates meer. Bewaar van allebei een kopie
buiten de pc.

## Iets wijzigen: wat moet je doen

| Je wijzigt | Dan |
|---|---|
| Kotlin in open-dodian | `shadowJar`, `package_unraid.sh`, uitrollen ([Unraid](../deploy/unraid/README.md#bijwerken)) |
| Iets in een `-pack`, spawns of gamevals | Eerst client en server uit en `buildCache` (`freshCache` als er iets weggaat), daarna als hierboven |
| Dodian-drops, of een nieuwe cache | Ook de droplijst: `package_unraid.sh droplist`, map op Unraid wisselen ([README](../deploy/unraid/droplist/README.md#bijwerken)), daarna **Refresh now** in ACP > Extensions > Drop list |
| `config/game.yml` op Unraid | `docker compose restart` in `dodian-game` |
| Central | `./gradlew :central-app:shadowJar`, jar vervangen in `dodian-central`, container herstarten |
| Beheerpaneel | Broncode vervangen in `dodian-admin-web`, image opnieuw bouwen |
| Een realm of world in het paneel | De gameserver herstarten |
| Dubbel XP aan of uit | In het paneel bij de realm "Event XP multiplier" op 2 (uit: 1), daarna de gameserver herstarten |
| Forum | Bestanden uploaden en de cache legen in het ACP |
| Launcher | Zie "Publishing a version" in de README van de launcher |

Nieuws en polls beheer je in het beheerpaneel; die zijn na maximaal een minuut in de game te zien.
