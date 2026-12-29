# TD23 Droplijst: bouwplan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Een forumpagina met de Dodian-drops en item-iconen, zonder dat een gameworld of Central er iets voor doet.

**Architecture:** Een Gradle-taak in `or-cache` leest de Dodian-TOML's en de cache en schrijft `droplist/drops.json` plus PNG's. Een nginx-container deelt die map uit via de Cloudflare Tunnel. Een losse phpBB-extensie haalt de JSON op, bewaart een kopie en toont de pagina; de browser laadt de iconen rechtstreeks.

**Tech Stack:** Kotlin, Jackson TOML en `dev.or2:tools` (`ItemSpriteFactory`); nginx in Docker; PHP 7.4+, phpBB 3.3, Twig.

**Spec:** [TD23-droplijst.md](TD23-droplijst.md)

## Global Constraints

- Nergens in `drops.json` een kans, gewicht, noemer of totaal. Ook geen volgorde die iets verraadt: zeldzaamheid, dan naam, dan aantal.
- Grenzen: `always` = gegarandeerd; `common` ≥ 1/25; `uncommon` ≥ 1/100; `rare` ≥ 1/1000; `very_rare` < 1/1000. Vergelijk met een marge van `1e-12`.
- Iconen: PNG, 36x32, doorzichtige achtergrond, bestandsnaam `<item-id>.png`.
- Alleen tabellen uit `content/drops/src/main/resources/drops/tables/overrides/`.
- Gamevals staan voluit in de code. Code, comments, forumteksten en commits zijn Engels.
- PHP 7.4 en phpBB 3.3.0 of nieuwer. phpBB-templates escapen niet zelf: escape elke waarde uit de JSON of de URL in de controller.
- open-dodian heeft niet-gecommit werk van de gebruiker. Commit alleen de eigen bestanden, op pad. Push niet zonder akkoord.

## Gegevensvorm

```json
{
  "version": "3fa9c1d2e4b5",
  "monsters": [
    {
      "key": "black_dragon", "name": "Black dragon", "level": 227,
      "drops": [
        { "item": 536, "name": "Dragon bones", "count": "1", "rarity": "always", "condition": null }
      ]
    }
  ]
}
```

- `key` is de naam van het TOML-bestand. `level` en `item` mogen `null` zijn (`item` is `null` voor "Rare drop table").
- `version`: eerste 12 tekens van de SHA-256 over de monsters-JSON en alle PNG's op volgorde van id.

## Review Focus

- Een antwoord met status 200 dat geen droplijst is (foutpagina van Cloudflare, half geüpload bestand): de bewaarde kopie blijft staan. → Taak 4
- Zoektekst of naam met `<`, `"` of `&`: komt als tekst op de pagina, niet als HTML. → Taak 5
- Twee tabellen met monsters die hetzelfde heten: twee aparte regels, uit elkaar te houden aan het level. → Taak 2
- Hetzelfde item met verschillende aantallen of voorwaarden: aparte regels, niet samengevoegd. → Taak 2
- Zoeken zonder resultaat of een onbekend monster in het adres: een nette melding, en 404 bij een onbekend monster. → Taak 5

## Bestanden

| Repo | Bestand | Verantwoordelijk voor |
|---|---|---|
| open-dodian | `or-cache/src/main/kotlin/dev/openrune/tools/droplist/DropListBuilder.kt` | TOML naar monsters en drops; geen cache |
| open-dodian | `or-cache/src/main/kotlin/dev/openrune/tools/droplist/DropListExport.kt` | Namen en iconen uit de cache, bestanden schrijven |
| open-dodian | `or-cache/src/test/kotlin/dev/openrune/tools/droplist/DropListBuilderTest.kt` | Tests van de builder |
| open-dodian | `or-cache/src/main/kotlin/dev/openrune/CacheTools.kt`, `or-cache/build.gradle.kts` | Commando `EXPORT_DROP_LIST`, taak `exportDropList` |
| open-dodian | `deploy/unraid/droplist/{docker-compose.yml,nginx.conf,README.md}` | De container |
| open-dodian | `tools/scripts/package_unraid.sh` | Pakket `dodian-droplist.tar.gz` |
| dodian-forum | `ext/dodian/droplist/**` | De extensie |
| dodian-forum | `tools/droplist_check.php` | Tests van de extensie |

---

### Task 1: Iconen uit onze cache

Eerst, omdat dit het enige onbewezen deel is. Mislukt het, stop dan en overleg.

**Files:**
- Create: `or-cache/src/main/kotlin/dev/openrune/tools/droplist/DropListExport.kt`
- Modify: `or-cache/src/main/kotlin/dev/openrune/CacheTools.kt`, `or-cache/build.gradle.kts`

**Interfaces:**
- Produces: `internal fun writeIcons(liveCache: Cache, revision: Int, items: Set<Int>, directory: File)`; gooit een `IllegalStateException` met alle mislukte item-ids.

- [ ] **Step 1:** Schrijf `writeIcons`. Gebruik `ItemSpriteFactory.fromCache(liveCache, revision)` met `dumpItemSprites`, `naming = SpriteNaming.ID` en `overwrite = true`. Laat `border` en `shadowColor` zoals de client ze in de inventory tekent (zwarte rand 1, schaduw `0x302020`). Is de uitvoer geen 36x32, gebruik dan `factory.item(id)` en `createSprite` per item.
- [ ] **Step 2:** Registreer `exportDropList` zoals `exportSaveCatalog`, met `args = listOf("EXPORT_DROP_LIST", out)` en standaard `build/droplist`. Laat het commando voorlopig alleen deze proefitems tekenen: `obj.dragon_bones`, `obj.coins`, `obj.dragon_2h_sword`, `obj.hundred_gauntlets_level_10`, `obj.adamant_pickaxe`, `obj.league_clue_box_elite`.
- [ ] **Step 3:** Run: `gradlew :or-cache:exportDropList`. Expected: zes PNG's van 36x32 in `or-cache/build/droplist/icons`, met doorzichtige achtergrond.
- [ ] **Step 4:** Bekijk de zes PNG's en laat ze de gebruiker zien naast de iconen in de client. Ga pas verder als ze kloppen.
- [ ] **Step 5:** Commit: `Export item icons from the cache (TD23)`

### Task 2: Droptabellen omzetten

**Files:**
- Create: `or-cache/src/main/kotlin/dev/openrune/tools/droplist/DropListBuilder.kt`
- Test: `or-cache/src/test/kotlin/dev/openrune/tools/droplist/DropListBuilderTest.kt`

**Interfaces:**
- Produces:

```kotlin
internal enum class Rarity(val key: String) { Always("always"), Common("common"), Uncommon("uncommon"), Rare("rare"), VeryRare("very_rare") }
internal data class ItemInfo(val iconItem: Int, val name: String)
internal data class NpcInfo(val name: String, val level: Int?)
internal data class DropLine(val item: Int?, val name: String, val count: String, val rarity: Rarity, val condition: String?)
internal data class Monster(val key: String, val name: String, val level: Int?, val drops: List<DropLine>)

internal fun rarityOf(chance: Double): Rarity // never returns Always
internal class DropListBuilder(private val item: (String) -> ItemInfo, private val npc: (String) -> NpcInfo) {
    fun monster(key: String, toml: String): Monster
    fun sort(monsters: List<Monster>): List<Monster> // by name ignoring case, then level, then key
}
```

Regels:

| In de TOML | In de lijst |
|---|---|
| `[[guaranteed]]` | `Always` |
| `[[main.entries]]` | kans = `weight / total`; zonder `total` de som van de gewichten |
| `[[main.separate_rolls]]`, `[[pre_roll_separate_rolls]]` | `numerator / denominator` × gewicht / som van de gewichten in die roll |
| `[[pre_roll]]`, `[[tertiary]]` | `numerator / denominator` |
| `nothing = true`, gewicht 0 | geen regel |
| `shared = "rareDrop"` | `item = null`, naam "Rare drop table", aantal "1"; elke andere `shared` geeft een fout |
| `clue = "elite"` | naam "Clue scroll (elite)", icoon van `obj.league_clue_box_elite` (alle zes de niveaus voluit) |
| `brimstone_key_roll = true`, op elke plek in het bestand | `obj.konar_key`, `Uncommon`, "Only on a Konar task" |
| `require_ring_of_wealth` / `exclude_ring_of_wealth` | "Only with a ring of wealth" / "Only without a ring of wealth" |
| `require_wilderness`, `should_drop_looting_bag` | "Only in the Wilderness" |
| `should_drop_brimstone_key` | "Only on a Konar task" |
| `quest` | fout: komt nu niet voor en heeft een eigen tekst nodig |
| aantal `400..800`, `count_min`/`count_max`, `1;2;3`, ontbreekt | `400-800`, `400-800`, `1, 2 or 3`, `1` |

Regels met hetzelfde item, aantal en dezelfde voorwaarde worden één regel met opgetelde kans; is er een gegarandeerde bij, dan `Always`. De monsternaam is de verzameling verschillende NPC-namen, met " / " ertussen; het level is dat van de eerste NPC met een level boven 0.

- [ ] **Step 1: Schrijf de falende tests**, met nepfuncties voor `item` en `npc`:

```kotlin
@Test fun `rarity limits are inclusive`() {
    assertEquals(Rarity.Common, rarityOf(1.0 / 25))
    assertEquals(Rarity.Uncommon, rarityOf(1.0 / 26))
    assertEquals(Rarity.Uncommon, rarityOf(1.0 / 100))
    assertEquals(Rarity.Rare, rarityOf(1.0 / 101))
    assertEquals(Rarity.Rare, rarityOf(1.0 / 1000))
    assertEquals(Rarity.VeryRare, rarityOf(1.0 / 1001))
}
```

  En één test per naam, elk met een korte TOML en een `assertEquals` op de hele `drops`-lijst:
  - `equal lines merge and add their chances`: twee keer gewicht 30 van 1000 met aantal 1 → één regel, `Common`.
  - `different counts or conditions stay apart`: zelfde item met 1 en 5, plus met en zonder ring of wealth → vier regels.
  - `a separate roll multiplies both chances`: 1/9 met gewichten 1 en 9 → 1/90 en 1/10: `Uncommon` en `Common`.
  - `nothing and zero weight give no line`.
  - `drops sort by rarity, name and count`: twee `Common`-items waarvan het zeldzaamste alfabetisch eerst komt → alfabetisch.
  - `brimstone key flag counts below a main entry`.
  - `an unknown shared table fails`: `assertThrows<IllegalStateException>`.
  - `monsters with one name stay apart`: twee keer "Guard", level 21 en 40 → twee monsters, 21 eerst.
- [ ] **Step 2:** Run: `gradlew :or-cache:test --tests "*DropListBuilderTest"`. Expected: FAIL (onbekende klassen).
- [ ] **Step 3:** Schrijf `DropListBuilder.kt`, met `ObjectMapper(TomlFactory())` en `readTree`.
- [ ] **Step 4:** Run hetzelfde commando. Expected: PASS.
- [ ] **Step 5:** Commit: `Turn Dodian drop tables into a public drop list (TD23)`

### Task 3: Export, container en pakket

**Files:**
- Modify: `DropListExport.kt`, `CacheTools.kt`, `tools/scripts/package_unraid.sh`
- Create: `deploy/unraid/droplist/docker-compose.yml`, `nginx.conf`, `README.md`
- Modify: `deploy/unraid/tunnel/docker-compose.yml`, `deploy/unraid/tunnel/README.md`

**Interfaces:**
- Consumes: `writeIcons` (taak 1), `DropListBuilder` (taak 2).
- Produces: `DropListExport.export(liveCache: Cache, serverCache: Cache, revision: Int, tables: File, output: File)`; de map `droplist/` volgens "Gegevensvorm"; de adressen `/droplist/drops.json` en `/droplist/icons/<id>.png`.

- [ ] **Step 1:** Vervang de proefitems door de echte export: elke `*.toml` onder `overrides/`, namen via `ItemDecoder` en `NpcDecoder` op de SERVER-cache, iconen uit LIVE. Een noted item krijgt het icoon en de naam van `certlink`, plus " (noted)". Een onbekend symbool of lege naam stopt de export, met het bestand in de melding. Maak de uitvoermap eerst leeg, maar alleen als hij leeg is of een `drops.json` bevat.
- [ ] **Step 2:** Run: `gradlew :or-cache:exportDropList`. Expected: "Wrote 63 monsters" en een icoon voor elk uniek item.
- [ ] **Step 3:** Controleer met een los script in de scratchpad: elk `item` heeft een PNG van 36x32, geen PNG te veel, en de sleutels in de JSON zijn alleen `version, monsters, key, name, level, drops, item, count, rarity, condition`. Twee keer draaien geeft dezelfde `version`.
- [ ] **Step 4:** Maak de container:
  - Image `nginx:1.28-alpine`, `container_name: dodian-droplist`, `restart: unless-stopped`, `read_only: true` met `tmpfs` voor `/var/cache/nginx` en `/var/run`, `mem_limit: 64m`, dezelfde logging als de tunnel, geen `ports`.
  - Volumes, beide `:ro`: `./nginx.conf` naar `/etc/nginx/conf.d/default.conf` en `./public` naar `/usr/share/nginx/html`. De lijst staat in `public/droplist`, zodat je die map kunt omwisselen zonder herstart.
  - Het netwerk heet `dodian-droplist` en wordt door dit project gemaakt. De tunnel krijgt het erbij als `external: true`.
  - nginx: `/droplist/drops.json` met `Cache-Control: public, max-age=300`; `/droplist/icons/<cijfers>.png` met `public, max-age=31536000, immutable`; al het andere `return 404`; alleen GET en HEAD; `server_tokens off`.
- [ ] **Step 5:** Laat `package_unraid.sh` na het gamepakket `build/unraid/dodian-droplist.tar.gz` maken: compose, `nginx.conf` en `public/droplist`. Het script draait `./gradlew :or-cache:exportDropList` zelf.
- [ ] **Step 6:** Schrijf de README in het Nederlands:
  - Eerste keer: container starten, daarna de tunnel met het extra netwerk opnieuw starten. Zeg erbij dat de webclient en `api.uberon.net` dan even weg zijn.
  - Regel in Cloudflare: subdomain `api`, path `^/droplist/`, service `HTTP`, `dodian-droplist:80`.
  - Bijwerken: nieuwe map als `public/droplist.new` neerzetten en dan de mappen omwisselen.
  - Controle van buiten: `drops.json` geeft 200, een icoon geeft 200, `/droplist/` geeft 404, `/api/admin` geeft nog steeds 404.
- [ ] **Step 7:** Run: `bash tools/scripts/package_unraid.sh`. Expected: beide pakketten; `tar -tzf` toont geen sleutels, `.env` of `game.yml`. Docker staat niet op deze pc, dus de container zelf wordt pas op Unraid getest.
- [ ] **Step 8:** Commit: `Serve the drop list from its own container (TD23)`

### Task 4: Forumextensie, ophalen en bewaren

**Files (dodian-forum):**
- Create: `ext/dodian/droplist/composer.json`, `ext.php`, `config/services.yml`, `migrations/install.php`, `service/source.php`
- Test: `tools/droplist_check.php`

**Interfaces:**
- Produces: `dodian\droplist\service\source` met
  - `get(): ?array` → `['list' => array, 'stale' => bool]`, of `null` zonder kopie;
  - `static normalise_url(string $url): ?string` → https-adres met pad, zonder `/` aan het eind, of `null`;
  - `static valid($data): bool`;
  - `protected fetch(string $url): array` → `['status' => int, 'body' => string]`, te vervangen in tests.
- Config: `droplist_url`, standaard `https://api.uberon.net/droplist`.

- [ ] **Step 1:** Schrijf `tools/droplist_check.php` in de stijl van `players_online_check.php`, met deze controles:
  - Een geldig antwoord komt terug met `stale = false`; een tweede aanroep binnen 600 seconden haalt niets op.
  - Status 500, status 200 met HTML en status 200 met `{"version":"x"}`: de oude kopie blijft en `stale = true`.
  - Zonder kopie en met een storing: `null`, en binnen 60 seconden geen nieuwe poging.
  - `valid()` weigert een onbekende `rarity`, een `item` dat geen geheel getal of `null` is, en een lege `monsters`.
  - `normalise_url` weigert `http://`, een gebruikersnaam in het adres, en een query.
- [ ] **Step 2:** Run: `/c/xampp/php/php.exe tools/droplist_check.php`. Expected: FAIL (bestand ontbreekt).
- [ ] **Step 3:** Schrijf de service. Kopie 30 dagen in `cache.driver`; de sleutel bevat het adres. cURL met dezelfde veilige opties als `central_client`, 5 seconden, en hoogstens 2 MB.
- [ ] **Step 4:** Run hetzelfde commando. Expected: alleen `ok`.
- [ ] **Step 5:** Commit: `Droplist extension: fetch and keep the list (TD23)`

### Task 5: De pagina

**Files (dodian-forum):**
- Create: `config/routing.yml`, `controller/page.php`, `service/finder.php`, `event/listener.php`, `language/en/common.php`, `styles/all/template/droplist.html`, `styles/all/template/event/overall_header_navigation_append.html`, `styles/all/theme/droplist.css`
- Create: `acp/main_info.php`, `acp/main_module.php`, `adm/style/acp_droplist.html`, `language/en/info_acp_droplist.php`, `language/en/acp_droplist.php`
- Modify: `migrations/install.php`, `config/services.yml`, `tools/droplist_check.php`, `README.md`

**Interfaces:**
- Consumes: `source::get()`.
- Produces: route `dodian_droplist` op `/droplist`; `finder::monsters(array $list, string $query): array`, `finder::droppers(array $list, string $query): array` (item met de monsters die het droppen) en `finder::monster(array $list, string $key): ?array`.

- [ ] **Step 1:** Voeg controles toe voor `finder`: zoeken negeert hoofdletters en spaties aan de randen; "bone" vindt Dragon bones met alle droppers; een lege zoektekst geeft alle monsters en geen items; een onbekende sleutel geeft `null`. En voor de controller: een naam en een zoektekst met `<b>"&` komen als `&lt;b&gt;&quot;&amp;` in de templatewaarden.
- [ ] **Step 2:** Run de controles. Expected: FAIL.
- [ ] **Step 3:** Bouw de pagina, zonder JavaScript:
  - Zonder parameters: het zoekveld en alle monsters met hun level.
  - `?q=`: passende monsters, daaronder passende items met wie ze dropt en hoe zeldzaam. Hoogstens 50 tekens. Niets gevonden: "No monsters or items found."
  - `?monster=<key>`: de tabel met icoon, naam, aantal, zeldzaamheid en voorwaarde. Onbekend: phpBB-fout met status 404.
  - Icoon: `<adres>/icons/<item>.png?v=<version>`, 36x32, `loading="lazy"`, `alt=""`. Labels: Always, Common, Uncommon, Rare, Very rare, elk met een eigen kleur naast de tekst.
  - `null` uit de service: "The drop list is temporarily unavailable." met status 503.
- [ ] **Step 4:** Voeg de menulink "Drop list" toe zoals bij de highscores, en een ACP-pagina met alleen het adres, gecontroleerd met `normalise_url` en het formuliertoken.
- [ ] **Step 5:** Run: `/c/xampp/php/php.exe tools/droplist_check.php` en `php -l` op elk nieuw PHP-bestand. Expected: alleen `ok` en geen syntaxfouten.
- [ ] **Step 6:** Beschrijf in de README het uploaden, aanzetten en legen van de cache.
- [ ] **Step 7:** Commit: `Droplist extension: page, search and settings (TD23)`

### Task 6: Live zetten en controleren

De gebruiker doet de stappen op Unraid, in Cloudflare en op de webhost.

- [ ] **Step 1:** Container en tunnel volgens de README; controleer de vier adressen van buiten het thuisnetwerk.
- [ ] **Step 2:** Extensie uploaden en aanzetten. Vergelijk Black dragon, Head Mourner en Kalphite Queen met hun TOML-bestanden.
- [ ] **Step 3:** Bekijk de pagina als gast, ook op een telefoon.
- [ ] **Step 4:** Stop de container en laad de pagina opnieuw: de lijst blijft staan. Start hem weer.
- [ ] **Step 5:** Werk `docs/overzicht.md` bij (container, adres, "Iets wijzigen") en zet TD23 op klaar.
