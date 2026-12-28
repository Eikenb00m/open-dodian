# Upgraden van revisie 241 naar 243

Stappenplan van 28 december 2026. **Stap 2, 3 en het bouwen van het pakket zijn die dag gedaan** op branch
`rev-243` (werkmap `build/ws243`): alle tests slagen en de server start. **Nog niet gedaan:** inloggen met een
client, de launcher, live zetten en de merge naar `main`.

Daarna is op branch `merge-openrune` heel OpenRune samengevoegd (stand `bace2cee3`, 137 commits). Die branch
bevat `rev-243` en is de branch die live gaat. `rev-243` blijft staan als terugvalpunt zonder die merge. Wat er
bij de merge is gekozen staat in [Heel OpenRune samengevoegd](#heel-openrune-samengevoegd).

Alleen `revision` in de yaml aanpassen is niet genoeg. De server praat dan nog steeds het
241-protocol. Deze onderdelen moeten op dezelfde revisie staan:

| Onderdeel | Waar |
|---|---|
| Netwerkcode van de gameserver | `rsprot-api` en `rsprot-shared` in `gradle/libs.versions.toml`, plus Kotlin |
| Cache en gamevals | `.data/`, gebouwd met `freshCache` |
| Gameserver | `game.yml` op de pc, `config/game.yml` op Unraid |
| Central | `javConfig.revision` in `central-config.yaml` |
| RuneLite in de launcher | `runeliteCommit` in `launcher.json` op uberon.net |

**Gevolg:** de webclient (ClientLabs) werkt na de overstap niet, tot zij 243 ondersteunen. De eigenaar
heeft besloten dat dit de upgrade niet tegenhoudt.

## 1. Voorbereiden

- [ ] Zoek uit welke RuneLite-versie op 243 zit. Volgens de commits van RuneLite is dat vanaf 1.13.8. Neem 1.13.10,
      commit `3607010f98483ce274c7314324b2243233726bf2`. Nog niet getest met onze launcher.
- [ ] Bewaar het pakket dat nu live draait (`dodian-game.tar.gz` van 241). Daarmee ga je terug.
- [ ] Werk in een eigen werkmap, zodat je 241 nog kunt repareren zolang die live is:

```powershell
git worktree add build/ws243 -b rev-243 main
```

- [ ] Kopieer `game.yml` en `.data/game.key` naar dezelfde plek in `build/ws243`. Ze staan niet in git.
      Gebruik de bestaande sleutel; met een nieuwe kan niemand inloggen.
      **Let op:** de `game.yml` in de hoofdmap wijst naar de live database en Central. Gebruik voor een proefstart
      een kopie van `game.example.yml`; die heeft een eigen database.

## 2. De code naar 243

Voer dit uit in `build/ws243`. Dit is de weg naar alleen 243, zonder de rest van OpenRune.

### 2a. Terug naar 242

```powershell
git revert 7eb394d85
```

Dit draait onze stap terug naar 241 terug. In de simulatie gaf dit geen conflicten.

### 2b. De netwerkcode van 243

```powershell
git fetch upstream main
```

```powershell
git cherry-pick d12349dac
```

Verwachte conflicten:

| Bestand | Oplossen |
|---|---|
| `gradle/libs.versions.toml` | Neem `rsprot = "1.0.0-ALPHA-20261211"`, `or2 = "3.0.9"` en `osrs-243-api` / `osrs-243-shared`. Laat onze andere regels staan |
| `.data/gamevals/dbrow.rscm`, `dbtable.rscm` | Houd onze eigen namen en voeg de nieuwe `didyouknow_*`, `comborune_recipe` en altaarregels toe: onze code gebruikt ze. Vijftien id's botsten met onze agility- en instellingen-rijen; die kregen 62700-62714 |
| `PrivateMapAnims.kt` | Onze versie, met de pakketwijziging van 243 erin |
| `ObjExamineVisibilityTest.kt`, `WitchsPotionRatTailTest.kt` | Bestaan bij ons niet: `git rm` |

Compileert het daarna niet, dan gebruikt onze eigen code nog een pakket dat in 243 anders heet. Kijk in
`d12349dac` hoe OpenRune dat oploste.

### 2c. De data van 243

```powershell
git cherry-pick 8151c2e97
```

Verwachte conflicten:

| Bestand | Oplossen |
|---|---|
| `.data/gamevals-binary/max-ids.toml` | Neem de versie van OpenRune |
| `README.md` | Zet de revisie op 243, houd verder onze tekst |
| `auto_doors.toml`, `auto_ladders.toml`, `auto_travel.toml` | Neem onze versie en genereer ze opnieuw: bestanden weghalen, `freshCache`, `:server:app:travelReport`, de drie bestanden uit `build/reports/travel-coverage` terugkopiëren en weer `freshCache`. Met `buildCache` verdwijnen er locs en start de server niet |
| `transports/COMMIT` | Neem de versie van OpenRune |

Zet daarna `revision: 243` in `game.yml` van de werkmap. `game.example.yml` is door 2b al aangepast;
controleer dat. Pas ook `AGENTS.md`, `deploy/unraid/game.unraid.yml` en
`deploy/server/central-config.example.yaml` aan.

## 3. De cache bouwen

Sluit eerst de gameclient en de server.

```powershell
.\gradlew :or-cache:freshCache
```

```powershell
.\gradlew :or-cache:checkGamevals
```

- [ ] Eigen id's mogen niet botsen met nieuwe id's van OSRS. Vergelijk de `gamevals.toml`-bestanden met
      `.data/gamevals-binary/max-ids.toml`. Een botsing los je op met een hoger eigen id.
- [ ] Let op: een ander **obj-** of **varp-id** raakt bestaande saves. Verander die alleen als het moet,
      en regel dan eerst hoe de saves meegaan.

## 4. Testen

```powershell
.\gradlew test integration --continue
```

- [ ] Start de server op de pc en log in met een 243-client.
- [ ] Loop na: inloggen en uitloggen, examine op NPC, object en item, een spreuk op een NPC en een
      object, items oppakken, rennen, bank, vechten, teleporteren, een ladder en een deur, en de instellingen.
      De eerste vijf raken code die in 243 is veranderd.
- [ ] Log in met een kopie van een bestaande save en controleer de bank en de skills. Gebruik hiervoor een
      testdatabase, niet de live database.

## 5. De launcher

Opnieuw bouwen is **alleen** nodig als het patchen van de nieuwe RuneLite mislukt. Geïnstalleerde
launchers lezen de RuneLite-versie bij elke start uit `https://uberon.net/launcher/launcher.json`.

In `../uber-osrs-launcher`:

- [ ] Zet in `build.gradle.kts` en `src/test/java/net/rsprox/patch/runelite/Fixtures.java` de versie
      `1.13.4` op de nieuwe versie en draai de tests. Die bewijzen dat het patchen nog werkt.
- [ ] Zet de nieuwe `runeliteCommit` in `config/launcher.home.json` en `web/launcher/launcher.json`.
- [ ] Zet 241 op 243 in `packaging/ask-server.py` (alleen voor de Linux-controle).
- [ ] Log met de **huidige, geïnstalleerde** versie of dezelfde code in op de 243-testserver.
- [ ] Werkt het patchen niet: pas de patch aan, bouw nieuwe installers en verhoog `minLauncherVersion`.
      Zie "Publishing a version" in de README van de launcher.

Zet `launcher.json` nog **niet** online.

## 6. Live zetten

Stand 28 december 2026, gecontroleerd via de openbare adressen: Central geeft al 243 door
(`param=25=243`) en `launcher.json` wijst al naar RuneLite 1.13.10, de versie voor 243. Alleen de gameserver
moet nog. Zolang die op 241 staat, kan niemand inloggen met de launcher.

1. Kopieer `build/ws243/build/unraid/dodian-game.tar.gz` van de pc naar `/mnt/user/appdata` op Unraid.
   Hernoem een oud pakket dat daar nog staat eerst.
2. Bewaar de draaiende versie en de instellingen, en bouw de nieuwe. De oude server blijft hierbij draaien:

   ```bash
   cd /mnt/user/appdata
   docker tag dodian-game:latest dodian-game:voor-243
   cp dodian-game/config/game.yml dodian-game/config/game.yml.voor-243
   rm -rf dodian-game/data
   tar xzf dodian-game.tar.gz
   cd dodian-game
   docker compose build
   ```

3. Pas de instellingen aan. Regels die er al staan blijven zoals ze zijn:

   ```bash
   sed -i 's/^revision:.*/revision: 243/' config/game.yml
   grep -q 'content.quest.mudfoot' config/game.yml || sed -i 's/^\( *\)- org\.rsmod\.content\.quest\.area *$/&\n\1- org.rsmod.content.quest.mudfoot/' config/game.yml
   grep -q '^ *trusted-proxies:' config/game.yml || sed -i 's/^\( *\)port: 8091.*/&\n\1trusted-proxies: ["172.16.0.0\/12", "192.168.0.0\/16"]/' config/game.yml
   chown 99:100 config/game.yml
   diff config/game.yml.voor-243 config/game.yml
   ```

   `diff` hoort `revision: 243`, de regel met `mudfoot` en eventueel `trusted-proxies` te tonen. Zonder
   `mudfoot` staat een nieuwe OSRS-quest aan; zonder `trusted-proxies` delen alle webspelers en
   launcherspelers samen 10 verbindingen. Laat `allowed-origins` leeg: de launcher is geen browser.
4. Stop de server (die slaat alle spelers op), maak de back-up en start de nieuwe versie:

   ```bash
   docker compose stop
   docker exec dodian-postgres pg_dump -U dodian -Fc dodian_central > ../dodian_central-voor-243.dump && ls -lh ../dodian_central-voor-243.dump
   ```

   Ga alleen verder als het back-upbestand niet leeg is:

   ```bash
   docker compose up -d
   docker logs -f dodian-game
   ```

   Goed is: `Server ready in ... | revision 243`.
5. Log in met de geïnstalleerde launcher. Controleer bank, vechten, stelen en een teleport.

### Terug naar de vorige versie

```bash
cd /mnt/user/appdata/dodian-game
docker compose stop
docker tag dodian-game:voor-243 dodian-game:latest
cp config/game.yml.voor-243 config/game.yml
docker compose up -d
```

Gebruik hier geen `--build`: dan wordt de nieuwe versie opnieuw gebouwd. Zet daarna ook Central
(`javConfig.revision`) en `launcher.json` terug naar 241. De gameserver heeft geen nieuwe databasemigratie, dus
de back-up is alleen nodig als saves beschadigd zijn of spelers items hebben die alleen in 243 bestaan. Alles
wat spelers sinds de back-up deden is dan weg.

## 7. Afronden

- [ ] Merge `merge-openrune` naar `main`. **Let op bij het pushen:** een andere revisie in `game.example.yml`
      start op GitHub de workflow "Sync OSRS Revision". Die commit zelf op `main` en publiceert een
      openbare serverrelease. Wil je dat niet, zet dan `[skip ci]` in het bericht van de laatste commit.
- [ ] De controles op pull requests hebben de release `gamevals-243` nodig. Alleen die maak je met de
      workflow "Publish Revision Gamevals".
- [ ] Bouw daarna `game.yml` en de cache in de hoofdmap ook op 243.
- [ ] Werk [overzicht.md](overzicht.md), [OVERDRACHT.md](agent-tasks/OVERDRACHT.md) en de
      [roadmap](dodian-roadmap.md) bij: daar staat nog 241.
- [ ] Verwijder de werkmap met `git worktree remove build/ws243`, niet met de Verkenner.

## Heel OpenRune samengevoegd

Uitgangspunt: wat Dodian bewust anders doet, blijft. De rest volgt OpenRune.

- **Spawns:** OSRS-spawns die Dodian weghaalde blijven weg, en nieuwe spawnbestanden van OpenRune zijn niet
  overgenomen. Nieuwe OSRS-bazen en -quests zitten dus in de code, maar staan niet in de wereld.
- **Symbolen:** Dodian-nummers zijn gelijk gebleven. Nieuwe OpenRune-nummers die al in gebruik waren kregen
  een ander nummer. Saves bewaren variabelen op naam en merken daar niets van.
- **Drops:** de verdeling van buit loopt via `LootDelivery` van OpenRune. De Dodian-meldingen voor zeldzame
  drops en eigen buit staan in `LootAnnouncer`. Met `overrides-only: true` laadt de server de OSRS-tabellen
  van NPC's nog steeds niet, maar wel die van kraampjes, kisten en zakkenrollen: thieving kan niet zonder.
- **Thieving:** het systeem van OpenRune, met de levels, XP, wachttijden en buit van Dodian voor de vijf
  kraampjes in Ardougne en de kooien.
- **Bank:** het vastzetten van vakjes komt van OpenRune. De pincode, de looting bag en "containers legen" zijn
  van ons. Nieuw: een vastgezet vakje blijft ook staan als je er los op klikt. Eerst gold dat alleen voor
  "alles storten".
- **Quests:** de nieuwe quest Mudfoot's Big Adventure staat uit via `disabled-script-packages`.
- **Fletching:** helemaal van OpenRune; onze versie was daar een eerdere kopie van.
- **Nieuwe instellingen** in `game.yml`, allemaal optioneel: `farming-growth-rate`, `auto-pickpocket`,
  `auto-stall-theft`, `clue-scrolls.base-capacity` en `level-up-popup-interval`. Zie `game.example.yml`.
