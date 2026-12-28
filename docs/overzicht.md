# Overzicht: waar staat wat

Stand van **28 december 2026**. Begin hier als je kwijt bent welke code waar staat of wat er live
draait. Werk dit bestand bij na elke merge of uitrol.

Verder lezen:

- [Extra world of een compleet nieuwe server](extra-world-en-nieuwe-server.md)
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
| `uber-osrs-launcher` | **geen** | alleen op de pc | De Uberon-launcher (fork van de RSProx-launcher) |
| `uber-osrs-portal` | `Eikenb00m/uber-osrs-portal` | privé | Lokaal hulpmiddel voor spawns, drops, gebieden en branding |

Alleen om in te kijken, niet in gebruik voor onze server: `OpenRune-Server`, `OpenRune-Central-Server`
(schone forks voor bijdragen), `Dodian-OpenRune-Server` (eerdere poging) en `ub3r-monorepo` (de
originele Dodian).

open-dodian en Central zijn **openbaar**. Zet er nooit wachtwoorden, sleutels, tokens of het
publieke thuisadres in.

## Wat live draait en uit welke branch

| Onderdeel | Branch | Commit | Staat op GitHub? |
|---|---|---|---|
| Gameserver | open-dodian `rev-241-websocket` | `6921d83d1` | **Nee** |
| Central | Ub3rOn-Central-Server `fix-whitelist-login` | `737a9fb` | **Nee** (`td16-forum-roles` eronder wel) |
| Forum | dodian-forum `td16-forum-roles` | `29305b4` | Vijf commits niet |
| Launcher | uber-osrs-launcher `feature/uber-launcher` | laatste (wordt aan gewerkt) | **Nee**, deze repo heeft geen GitHub |

De branches zijn afgeleid uit git en de notities; de draaiende containers zijn hiervoor niet
uitgelezen.

**`main` is niet wat er live draait**, tot de samenvoeging hieronder klaar is. Een pakket dat je van
`main` bouwt, is revisie 242 en werkt niet met de webclient en de launcher.

### Waarom revisie 241

De webclient (ClientLabs) gaat niet hoger. OpenRune staat al op 243. Haal OpenRune dus niet zomaar
binnen: dat verhoogt de revisie en dan kan niemand meer inloggen. Kies losse commits.

De revisie staat op vier plekken, en die moeten gelijk zijn: `config/game.yml`, `javConfig.revision`
van Central, `runeliteCommit` in de launcher-instellingen (RuneLite 1.13.4 is de laatste voor 241) en
de gebouwde cache.

## De branches van open-dodian

| Branch | Wat | Advies |
|---|---|---|
| `main` | Hoofdlijn, revisie 242, 13 commits niet gepusht | Wordt na de samenvoeging de live versie |
| `rev-241-websocket` | Live: 241, WebSocket, back-ups, TD16c | Zit in `opruimen-en-docs` |
| `opruimen-en-docs` | `main` + `rev-241-websocket` + deze docs | Samenvoegen met `main` |
| `rev-241`, `td16c-discord-forum` | Tussenstappen | Zitten helemaal in de live branch; kunnen weg |
| `dodian-polls-db`, `dodian-spawn-facing`, `remove-npc-spawns` | Oud werk van november | Zitten in `main`; kunnen weg |
| `worktree-agent-a7133992c66b00f9f` | Lege rest van een agent | Zit in `main`; kan weg |
| `pr483/head`, `pr/262-fletching` | Kopieën van pull requests van OpenRune | Niet van ons; kunnen weg |
| `origin/barbarianvillage` | Al opgenomen in OpenRune (PR 284) | Kan weg |

Extra werkmappen: `build/rev241`, `build/ws241`, `build/central-fix` (Central), `build/opruimen` en
`.claude/worktrees/agent-…`. Verwijder ze met `git worktree remove`, niet met de Verkenner.

### Niet-gecommitte wijzigingen in de hoofdmap

| Bestanden | Wat het is | Advies |
|---|---|---|
| `api/net/.../websocket/`, `ServerConfig.kt`, `NetworkModule.kt`, `build.gradle.kts`, `libs.versions.toml`, `game.example.yml` | De WebSocket van OpenRune zelf, met eigen certificaat. De vier bronbestanden zijn gelijk aan OpenRune `main` | Niet nodig: live draait onze eigen versie achter de tunnel, die geen open poort of certificaat vraagt |
| `deploy/unraid/*` | De bijbehorende poorten (8092, 8093) en Traefik-stappen | Niet nodig, zelfde reden |
| `docs/agent-tasks/TD16-rollen-via-forum.md` | Verslag van de live test op 26 december | Bewaren |
| `docs/agent-tasks/TD8-*.md` (4) | Ontwerp van de launcher, in gebruik door de launcher-sessie | Bewaren, door die sessie laten committen |

In `dodian-forum` staan ook wijzigingen open: `README.md`, `pages_play.html` en `play.css` (de
Play-pagina). Bewaren en committen.

## Adressen en poorten

| Adres | Gaat naar | Van buiten bereikbaar |
|---|---|---|
| `https://uberon.net` | Forum bij de webhost | ja |
| `https://uberon.net/launcher/` | Instellingen en installers van de launcher | ja |
| `https://api.uberon.net` | Central, alleen de paden in de [tunnel-README](../deploy/unraid/tunnel/README.md) | ja |
| `wss://web.uberon.net` | WebSocket van de gameserver | ja |

| Container | Poort in het netwerk | Poort op Unraid | Van buiten |
|---|---|---|---|
| `dodian-game` | 49594 (game), 8091 (WebSocket) | 49594 | alleen de WebSocket, via de tunnel |
| `dodian-central` | 8080 (http), 9091 (world-link) | 8070, 9071 | alleen de toegestane paden |
| `dodian-admin-web` | 80 | 8071 | **nooit** |
| `dodian-postgres` | 5432 | 5433 | **nooit** |
| `dodian-tunnel` | - | - | maakt zelf verbinding met Cloudflare |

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
| Privésleutel voor launcher-updates | Bij de eigenaar; zie de README van de launcher |

Raakt `game.key` kwijt, dan moeten alle clients een nieuwe publieke sleutel krijgen. Raakt de
updatesleutel kwijt, dan krijgen bestaande launchers geen updates meer. Bewaar van allebei een kopie
buiten de pc.

## Iets wijzigen: wat moet je doen

| Je wijzigt | Dan |
|---|---|
| Kotlin in open-dodian | `shadowJar`, `package_unraid.sh`, uitrollen ([Unraid](../deploy/unraid/README.md#bijwerken)) |
| Iets in een `-pack`, spawns of gamevals | Eerst client en server uit en `buildCache` (`freshCache` als er iets weggaat), daarna als hierboven |
| `config/game.yml` op Unraid | `docker compose restart` in `dodian-game` |
| Central | `./gradlew :central-app:shadowJar`, jar vervangen in `dodian-central`, container herstarten |
| Beheerpaneel | Broncode vervangen in `dodian-admin-web`, image opnieuw bouwen |
| Een realm of world in het paneel | De gameserver herstarten |
| Forum | Bestanden uploaden en de cache legen in het ACP |
| Launcher | Zie "Publishing a version" in de README van de launcher |

Nieuws en polls beheer je in het beheerpaneel; die zijn na maximaal een minuut in de game te zien.
