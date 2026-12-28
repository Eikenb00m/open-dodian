# Een extra world of een compleet nieuwe server

Stand van 28 december 2026. De stappen zijn afgeleid uit de code en de huidige opzet; **een tweede
world en een nieuwe server volgens deze handleiding zijn nog niet in het echt uitgevoerd**.

| Je wilt | Ga naar |
|---|---|
| Een tweede world naast Uberon, met dezelfde accounts | [Deel A](#deel-a-tweede-world-op-unraid) |
| Een server die losstaat van Uberon, op een VPS of andere Linux-machine | [Deel B](#deel-b-compleet-nieuwe-server-zonder-unraid) |
| Alleen een nieuwe Cloudflare Tunnel | [Deel C](#deel-c-een-nieuwe-cloudflare-tunnel) |

**World of realm?** Een *world* is één draaiende gameserver. Een *realm* is een spelwereld met eigen
karakters, XP-rate en startplek. Elke world hoort bij één realm. Accounts, namen en vrienden
zijn voor alle realms gedeeld.

---

## Deel A: tweede world op Unraid

Central, Postgres, het beheerpaneel en de tunnel blijven dezelfde. Je zet alleen een tweede
gameserver neer.

### Weet dit vooraf: spelers kunnen nog niet kiezen

De server kan meerdere worlds aan, de clients nog niet:

- **Launcher:** stuurt elke world naar één adres, `gameUrl`. Kiest een speler world 2 in de lijst, dan
  komt hij toch op world 1.
- **ClientLabs:** verbindt altijd met één vast adres uit hun eigen instellingen, wat de speler ook kiest. De
  worldlijst werkt daar nu ook niet; zie het
  [overzicht](overzicht.md#welk-adres-gebruiken-de-clients). Dit kan alleen ClientLabs oplossen.

World 2 is dus nu te gebruiken als aparte test- of eventworld, met een eigen instellingenbestand voor
de launcher (stap 6). Echt wisselen tussen worlds vraagt eerst een aanpassing van de launcher.

Reken verder op maximaal 6 GB geheugen extra (`mem_limit`).

### 1. Kies de realm

| Keuze | Gevolg |
|---|---|
| Zelfde realm als world 1 | Zelfde karakters. Test eerst met een eigen account: uitloggen op de ene en inloggen op de andere is met twee worlds nog niet getest |
| Nieuwe realm | Iedereen begint opnieuw, met een eigen XP-rate en startplek. World 1 merkt er niets van. Veiligste keuze voor een test |

Een nieuwe realm maak je in het beheerpaneel onder Realms. De startplek van Yanille is
`0_40_48_46_30`. Laat "dev mode" **uit**: daarmee wordt iedereen die inlogt administrator.

### 2. Maak de world in het beheerpaneel

Onder Worlds:

| Veld | Waarde |
|---|---|
| World id | `2` |
| Host | hetzelfde als bij world 1 |
| Activity | de tekst in de wereldlijst |
| Realm | je keuze van stap 1 |
| Whitelist only | aan, met je eigen accountnaam, zolang je test |

Maak daarna een **key** voor world 2 en bewaar die voor stap 4. Elke world heeft zijn eigen key.

De whitelist werkt alleen met Central vanaf commit `737a9fb` (28 december in `main`); oudere versies verbreken de
verbinding bij elke inlogpoging op een world met beperkingen.

### 3. Zet de server neer

Gebruik hetzelfde pakket als world 1 ([zo maak je het](../deploy/unraid/README.md#pakket-maken-op-de-pc-in-git-bash)).
Het pakket moet een `docker-compose.yml` met `INSTANCE` bevatten; bij een ouder pakket heten beide
containers `dodian-game` en botsen ze. De laatste opdracht controleert dat en moet drie regels geven:

```bash
cd /mnt/user/appdata
mkdir -p dodian-game-2/config
tar xzf dodian-game.tar.gz -C dodian-game-2 --strip-components=1
cd dodian-game-2
cp env.example .env
cp ../dodian-game/config/game.yml config/game.yml
cp ../dodian-game/config/game.key config/game.key
grep INSTANCE docker-compose.yml
```

De `game.key` is met opzet dezelfde: de launcher kent één publieke sleutel.

### 4. Stel hem in

In `.env`:

```bash
INSTANCE=dodian-game-2
GAME_PORT=49595
WORLD_KEY=<de key van world 2>
DB_PASSWORD=<hetzelfde als in dodian-game/.env>
```

In `config/game.yml` verander je alleen `world: 1` in `world: 2`. Laat `game-port` en de
websocket-poort staan: elke container heeft zijn eigen poorten, en `GAME_PORT` regelt de poort op
Unraid.

```bash
chown 99:100 config/game.yml config/game.key
chmod 600 .env config/game.key
docker compose up -d --build
docker logs -f dodian-game-2
```

Klaar als er "Server ready in ..." staat. Controleer met `docker ps` dat `dodian-game` en
`dodian-game-2` allebei draaien.

### 5. Route in de tunnel

In de bestaande tunnel, als extra public hostname:

| Veld | Waarde |
|---|---|
| Subdomain | `web2` |
| Path | leeg |
| Service | `HTTP`, `dodian-game-2:8091` |

### 6. Inloggen op world 2

Kopieer `launcher.json` van world 1, zet `gameUrl` op `wss://web2.uberon.net/` en zet het bestand
onder een andere naam online. Start daarmee het jar-bestand van de launcher, met Java 11:

```powershell
java "-Duberon.config=https://uberon.net/launcher/launcher-world2.json" -jar Uberon.jar
```

Deze manier is nog niet geprobeerd.

### 7. Afronden

- De nachtelijke back-up neemt de database en alle mappen `dodian-*` mee, dus ook world 2.
- Bijwerken gaat per world. Houd beide op **dezelfde versie**: ze delen de database.
- Weghalen: `docker compose down` in `dodian-game-2`, de route in Cloudflare weg, en de world
  uitzetten in het paneel. **Een realm verwijderen wist ook alle karakters van die realm.**

---

## Deel B: compleet nieuwe server zonder Unraid

Alles op één Linux-machine: een eigen database, eigen accounts, eigen sleutel en eigen tunnel. Uberon
merkt er niets van. De bestanden staan in [`deploy/server`](../deploy/server).

### Wat je nodig hebt

- Linux met [Docker Engine en Compose](https://docs.docker.com/engine/install/), ongeveer 8 GB
  geheugen en 20 GB schijf (schatting: de game mag 6 GB, Central 512 MB).
- Een domein bij Cloudflare. In de voorbeelden is dat `example.com`.
- Een pc om te bouwen, met JDK 21, Git Bash, `open-dodian` en `Ub3rOn-Central-Server`. Het beheerpaneel
  bouwt Docker zelf op de server.

### 1. Eigen sleutel maken (pc)

Een nieuwe server krijgt een **eigen** sleutel. Doe dit in een aparte clone van open-dodian en niet in
je bestaande map, want daar staat de sleutel van Uberon in `.data`:

```bash
git clone https://github.com/Eikenb00m/open-dodian.git nieuwe-server
cd nieuwe-server
./gradlew install
```

Neem `main`; zie [wat er live draait](overzicht.md#wat-live-draait-en-uit-welke-branch). `install` haalt de cache op en maakt `.data/game.key` (geheim, voor de server) en
`.data/client.key` (publiek, voor de clients). Ontbreken alleen de sleutels, dan maakt
`./gradlew generateRsa` ze.

### 2. Bouwen (pc)

```bash
./gradlew :or-cache:buildCache
./gradlew :server:app:shadowJar
bash tools/scripts/package_unraid.sh
```

Ondanks de naam werkt dit pakket op elke Linux met Docker. In `Ub3rOn-Central-Server`:

```bash
./gradlew :central-app:shadowJar
```

### 3. Mappen klaarzetten (server)

Maak bijvoorbeeld `/opt/dodian`, met deze inhoud:

| Op de server | Komt uit |
|---|---|
| `docker-compose.yml` | `deploy/server/docker-compose.yml` |
| `.env` | `deploy/server/env.example` |
| `central/central-config.yaml` | `deploy/server/central-config.example.yaml` |
| `central/openrune-central-server.jar` | `central-app/build/libs/` in de Central-repo |
| `admin-web/` | de map `openrune-central-admin-web` uit de Central-repo, zonder `node_modules` |
| `game/` | de inhoud van `dodian-game.tar.gz` |
| `game-config/game.yml` | `game/game.unraid.yml` |
| `game-config/game.key` | `.data/game.key` van stap 1 |

```bash
cd /opt/dodian
mkdir -p game
tar xzf dodian-game.tar.gz -C game --strip-components=1
sudo chown 99:100 game-config/game.yml game-config/game.key
sudo chmod 600 .env game-config/game.key
```

Vul in:

- `.env`: `DB_PASSWORD`, een lang willekeurig wachtwoord (`openssl rand -hex 24`).
- `central/central-config.yaml`: de naam en je eigen domein.
- `game-config/game.yml`: `server-name` en de adressen onder `links`. `world` blijft `1`.

### 4. Central en het beheerpaneel starten

```bash
docker compose up -d --build
docker compose logs central | grep "setup code"
```

De gameserver en de tunnel starten nu nog niet; die wachten op `--profile live`.

Het paneel is alleen op de server zelf te openen. Maak vanaf je pc een SSH-tunnel en open
`http://localhost:8071/`:

```powershell
ssh -L 8071:127.0.0.1:8071 gebruiker@server
```

1. Maak met de setup-code de eerste eigenaar aan.
2. Maak realm `1`, startplek `0_40_48_46_30`, "dev mode" uit. Zonder forum zet je ook "require
   registration" uit, anders kan niemand een account maken.
3. Maak world `1` in die realm en maak een key. Zet die als `WORLD_KEY` in `.env`.

### 5. Tunnel en gameserver

Maak de tunnel volgens [deel C](#deel-c-een-nieuwe-cloudflare-tunnel) en zet het token als
`TUNNEL_TOKEN` in `.env`. Daarna:

```bash
docker compose --profile live up -d --build
docker compose logs -f game
```

Geef `--profile live` voortaan bij elke opdracht mee, ook bij `down` en `stop`, anders slaat Compose
de gameserver en de tunnel over.

### 6. Clients

| Client | Wat je instelt |
|---|---|
| ClientLabs | URL `https://api.example.com/jav_config.ws`, met de modulus uit `.data/client.key` en exponent `10001` |
| Launcher | Een eigen instellingenbestand met jouw `gameUrl`, `modulus`, `javConfigUrl` en `worldsBaseUrl`. Voor spelers bouw je een eigen installer met een eigen naam en updatesleutel; zie de README van de launcher |

### 7. Voordat er spelers op komen

- [ ] Een nieuw account is geen administrator: `::item` werkt niet.
- [ ] Van buiten zijn alleen de adressen van deel C te bereiken; `/api/admin` geeft 404.
- [ ] Er is elke nacht een back-up, ook buiten deze machine, en die is één keer teruggezet:

  ```bash
  docker compose exec -T postgres pg_dump -U dodian -Fc dodian_central > dodian_central-$(date +%F).dump
  ```

- [ ] Er is een kopie van `.env`, `game-config/` en `central/central-config.yaml`.

`backup.sh` van Unraid werkt hier niet zonder aanpassing: de containernamen en paden zijn anders.

Zet Postgres of het paneel nooit met een gewone poort open. Docker zet die open langs de firewall
(`ufw`) heen.

---

## Deel C: een nieuwe Cloudflare Tunnel

Een tunnel maakt zelf verbinding naar buiten, dus er hoeft geen poort open en het adres van de server
blijft verborgen.

**Eén tunnel per server.** Een extra world op dezelfde machine krijgt een extra route in de bestaande
tunnel. Gebruik een token nooit op twee machines: Cloudflare verdeelt het verkeer dan over beide.

1. Cloudflare-dashboard, Zero Trust, Networks, Tunnels, **Create a tunnel**, type Cloudflared. Geef
   hem de naam van de server.
2. Kopieer het token uit de getoonde opdracht: de lange tekst achter `--token`. Dat is een geheim.
   Installeer niets met die opdracht; de container doet het werk.
3. Zet het token in `.env` als `TUNNEL_TOKEN`.
4. Voeg twee public hostnames toe:

   | Subdomain | Path | Service bij deel B | Service op Unraid |
   |---|---|---|---|
   | `api` | zie hieronder | `HTTP`, `central:8080` | `HTTP`, `dodian-central:8080` |
   | `web` | leeg | `HTTP`, `game:8091` | `HTTP`, `dodian-game:8091` |

   ```text
   ^/(api/registration|api/highscores|jav_config\.ws|worldslist\.ws|worlds\.js)(/|$)
   ```

   **Laat Path bij `api` nooit leeg**, want dan staat heel Central open, ook het beheer.
5. Start de tunnel. In het dashboard moet hij "Healthy" worden.
6. Controleer van buiten je eigen netwerk:

   | Adres | Verwacht |
   |---|---|
   | `https://api.example.com/worlds.js` | de lijst met worlds |
   | `https://api.example.com/jav_config.ws` | `codebase` en `param=17` met jouw domein |
   | `https://api.example.com/api/admin` | 404 |
   | `https://api.example.com/` | 404 |

De namen achter Service zijn containernamen. De tunnel vindt ze alleen als hij in hetzelfde
Docker-netwerk zit; in deel B is dat vanzelf zo.

Is een token uitgelekt, vernieuw het dan in het dashboard, zet het nieuwe in `.env` en maak de
container opnieuw met `docker compose up -d`. Zet tweestapsverificatie aan op je Cloudflare-account: wie daarin kan, kan
een route naar je database maken.

## Als het niet werkt

| Wat je ziet | Kijk naar |
|---|---|
| Game stopt direct, "Missing or unreadable" | `game.yml` of `game.key` ontbreekt, of is niet van gebruiker 99:100 |
| "World not found in database" | De world bestaat niet in het paneel, of `world` in `game.yml` klopt niet |
| Central weigert de world | Verkeerde `WORLD_KEY`; die is per world anders |
| Client laadt, maar inloggen mislukt meteen | De publieke sleutel van de client hoort niet bij `game.key`, of de revisie verschilt |
| 502 op `web…` | Verkeerde containernaam of poort in de route, of `websocket.enabled` staat uit |
| Database leeg na een herstart op Unraid | De data stond op `/mnt/cache`; gebruik `/mnt/user` of `/mnt/disk1` |
