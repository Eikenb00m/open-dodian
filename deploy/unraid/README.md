# De gameserver op Unraid

De gameserver draait als container `dodian-game`, in een eigen compose-project naast Central,
Postgres en het beheerpaneel. Hij gebruikt hetzelfde Docker-netwerk (`dodian`) en praat daar
rechtstreeks met `dodian-central` en `dodian-postgres`.

| Bestand op Unraid (`/mnt/user/appdata/dodian-game`) | Inhoud | Komt uit |
|---|---|---|
| `Dockerfile`, `docker-compose.yml`, `server.jar`, `data/` | De server en de cache | het pakket, bij elke update nieuw |
| `.env` | World key en databasewachtwoord | zelf invullen, blijft staan |
| `config/game.yml` | Instellingen, zonder geheimen | `game.unraid.yml` |
| `config/game.key` | De RSA-sleutel van de server | `.data/game.key` op de pc |

Gebruik `/mnt/user` of `/mnt/disk1`. `/mnt/cache` is op deze server RAM en is na een herstart leeg.

**Neem de bestaande `game.key` mee.** De clients hebben de bijbehorende publieke sleutel; met een
nieuwe kan niemand inloggen. De container start daarom niet als het bestand ontbreekt. `game.key`,
`.env` en de ingevulde `game.yml` komen nooit in git of in het pakket.

## Pakket maken (op de pc, in Git Bash)

Bouw eerst de cache als er iets in een `-pack` is veranderd, met client en server uit
(`gradlew :or-cache:buildCache`). Daarna:

```bash
./gradlew :server:app:shadowJar
bash tools/scripts/package_unraid.sh
```

Dat geeft `build/unraid/dodian-game.tar.gz`.

## Eerste keer

1. Controleer op Unraid de containerpoorten. De compose gaat uit van world-link 9091 en Postgres
   5432 **binnen** het netwerk; op de host zijn dat 9071 en 5433. Wijkt het af, zet dan
   `CENTRAL_LINK_PORT` of `JDBC_URL` in `.env`.

   ```bash
   docker ps --format 'table {{.Names}}\t{{.Ports}}'
   docker network inspect dodian --format '{{range .Containers}}{{.Name}} {{end}}'
   ```

2. Zet het pakket in `/mnt/user/appdata`, pak het uit en maak de instellingen:

   ```bash
   cd /mnt/user/appdata
   tar xzf dodian-game.tar.gz
   cd dodian-game
   mkdir -p config
   cp game.unraid.yml config/game.yml
   cp env.example .env
   ```

3. Vul `.env` in en kopieer `.data/game.key` van de pc naar `config/game.key`.
4. Maak de bestanden leesbaar voor de container (gebruiker 99:100):

   ```bash
   chown 99:100 config/game.yml config/game.key
   chmod 600 .env config/game.key
   ```

5. **Stop de gameserver op de pc.** Twee servers met hetzelfde worldnummer tegelijk geeft problemen met
   sessies en saves.
6. Start en kijk mee tot er "Server ready in ..." staat:

   ```bash
   docker compose up -d --build
   docker logs -f dodian-game
   ```

7. Zet in het beheerpaneel bij world 1 de host op het adres waar spelers verbinden (nu staat daar
   het adres van de pc) en herstart de gameserver.

## Bijwerken

Maak eerst een back-up van de database. Bewaar het oude pakket: daarmee ga je terug.
Automatische back-ups en terugzetten staan in [backup/README.md](backup/README.md).

```bash
cd /mnt/user/appdata
docker exec dodian-postgres pg_dump -U dodian -Fc dodian_central > dodian_central-$(date +%F-%H%M).dump
rm -rf dodian-game/data
tar xzf dodian-game.tar.gz
cd dodian-game && docker compose up -d --build
```

`.env` en `config/` blijven staan. Bij het stoppen slaat de server alle spelers op; dat mag 40
seconden duren. Gebruik dus `docker compose stop` of `restart`, nooit `docker kill`.

Een nieuwe databasemigratie draait bij het starten en is met een oud pakket niet terug te draaien;
daarvoor is de back-up.

Een tweede world op dezelfde Unraid: [handleiding](../../docs/extra-world-en-nieuwe-server.md).

## Webclient (ClientLabs)

De browser verbindt met `wss://web.uberon.net`. Cloudflare regelt het certificaat en de tunnel geeft
de verbinding door aan de websocket van de gameserver, poort 8091 binnen het netwerk `dodian`. Er
hoeft geen poort open op Unraid of de router.

1. In `config/game.yml`:

   ```yaml
   websocket:
     enabled: true
     port: 8091
     trusted-proxies: ["172.16.0.0/12", "192.168.0.0/16"]
   ```

   `trusted-proxies` is verplicht achter de tunnel. Zonder die regel ziet de server alle webspelers
   als één adres, en delen ze samen de limiet van 10 verbindingen. Controleer of het netwerk in dit
   bereik valt met `docker network inspect dodian | grep Subnet`.

2. Extra route bij de tunnel: subdomain `web`, Path leeg, Service `HTTP`, `dodian-game:8091`.
3. De route van `api` laat ook `/jav_config.ws` en `/worldslist.ws` door; zie `tunnel/README.md`.
4. In `central-config.yaml` onder `javConfig`: `revision` gelijk aan de gameserver, en in
   `configProps` de `codebase` en `param=17` op de publieke adressen.

De worldlijst in de webclient werkt nog niet; dat ligt bij ClientLabs. Zie het
[overzicht](../../docs/overzicht.md#welk-adres-gebruiken-de-clients).
