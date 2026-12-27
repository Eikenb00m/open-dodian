# TD18 Spelers online: bouwplan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Een portalblok op het forum met het totale aantal spelers in de game.

**Architecture:** `central_client` krijgt een methode die `/worlds.js` leest. Een nieuwe service telt
de spelers op en bewaart het getal kort. Een Board3-module toont het als zijblok.

**Tech Stack:** PHP 7.4 tot 8.3, phpBB 3.3, Board3 Portal 2.4.1, Twig.

**Spec:** [TD18-spelers-online.md](TD18-spelers-online.md)

## Global Constraints

- Repo: `C:\Users\Jeroen\Documents\GitHub\dodian-forum`. Wijzig alleen bestanden die hieronder staan.
- `README.md` in de root, `pages_play.html` en `play.css` hebben wijzigingen van de gebruiker die
  nog niet gecommit zijn: niet aanraken en niet meecommitten. Commit altijd op pad, en push niet.
- Code, commentaar en teksten in het Engels. Tabs, stijl van de bestaande extensie.
- Cache 60 seconden, time-out 2 seconden, na een fout 30 seconden niet opnieuw proberen.
- Tekst bij storing, exact: `Currently unavailable`. Titel, exact: `Players online`.
- Geen wijziging aan Central, geen instellingen, geen JavaScript.

## Review Focus

- 0 spelers toont `0`, niet de storingstekst.
- Een antwoord met status 200 zonder geldige `worlds` telt als storing, niet als 0.
- Bij een storing met een verlopen getal in de cache toont het blok geen oud getal.
- Tijdens een storing doet niet elke paginaweergave een nieuw verzoek.
- Gamelink werkt met Board3 Portal uit (handmatig, Task 3).

---

### Task 1: Aantal ophalen en bewaren

**Files:**
- Create: `ext/dodian/gamelink/service/players_online.php`
- Modify: `ext/dodian/gamelink/service/central_client.php`, `ext/dodian/gamelink/config/services.yml`
- Test: `tools/players_online_check.php`

**Interfaces:**
- Produces: `central_client::worlds(): array`, zelfde vorm als `highscores()`:
  `['status' => int, 'data' => array|null, 'error' => string]`
- Produces: `players_online::total(): int|null` (null = niet beschikbaar), service
  `dodian.gamelink.players_online`, constructor
  `(central_client $client, \phpbb\cache\driver\driver_interface $cache)`

- [x] **Step 1: Schrijf de falende test** `tools/players_online_check.php`, met dezelfde `check()` en
  exitcode als `tools/role_sync_check.php`. Definieer vooraf via `eval` een lege interface
  `phpbb\cache\driver\driver_interface`. Gebruik een nepcache (`get($key)` geeft `false` als de
  sleutel ontbreekt, `put($key, $value, $ttl)`, en onthoudt de ttl per sleutel) en een
  `central_client`-subklasse met lege constructor die een vast antwoord geeft en `$calls` telt.

```php
// answer($status, $data) builds a new service with an empty cache; total() is called once
check('adds up all worlds', 12, answer(200, ['worlds' => [['players' => 9], ['players' => 3]]]));
check('nobody online is zero', 0, answer(200, ['worlds' => [['players' => 0]]]));
check('no enabled worlds is zero', 0, answer(200, ['worlds' => []]));
check('missing worlds is unavailable', null, answer(200, []));
check('worlds that is not a list is unavailable', null, answer(200, ['worlds' => 'x']));
check('a world without a count is unavailable', null, answer(200, ['worlds' => [['id' => 1]]]));
check('no json is unavailable', null, answer(200, null));
check('not found is unavailable', null, answer(404, null));
check('no connection is unavailable', null, answer(0, null));
```

  En met één service en gedeelde cache:

```php
check('second view uses the cache', [12, 12, 1], $two_views_ok);      // [total, total, $calls]
check('zero is cached too', [0, 0, 1], $two_views_zero);
check('an outage is not retried on every view', [null, null, 1], $two_views_down);
check('the total is kept for a minute', 60, $ttl_after_success);
check('an outage is remembered for 30 seconds', 30, $ttl_after_failure);
```

- [x] **Step 2: Draai de test.** Run: `php tools/players_online_check.php`.
  Expected: fout, `players_online.php` bestaat niet.

- [x] **Step 3: Breid `central_client` uit.** `send(...)` krijgt als laatste parameter
  `$timeout = self::TIMEOUT`, gebruikt voor `CURLOPT_CONNECTTIMEOUT` en `CURLOPT_TIMEOUT`. Nieuw:
  `const WORLDS_TIMEOUT = 2;` en `public function worlds()`: `GET /worlds.js` zonder handtekening,
  met dezelfde "not configured"-controle als `highscores()`.

- [x] **Step 4: Maak `players_online`** met `FRESH_SECONDS = 60` en `RETRY_SECONDS = 30`. Bewaar
  beide uitkomsten onder één sleutel, `'_gamelink_online_' . md5($client->url())`, als
  `['total' => int|null]`, met 60 seconden bij succes en 30 bij een storing. Doordat de storing het
  getal overschrijft, kan er geen oud getal verschijnen. Laat de nepclient `url()` ook invullen.
  Registreer de service naast `dodian.gamelink.highscores`, met dezelfde twee argumenten.

- [x] **Step 5: Draai alle controles.** Run elk apart: `php tools/players_online_check.php`,
  `php tools/role_sync_check.php`, `php tools/discord_link_check.php`,
  `php tools/signature_check.php`. Expected: alleen `ok`, exitcode 0. Draai `php -l` op de
  gewijzigde PHP-bestanden.

- [x] **Step 6: Commit** deze vier bestanden: `Forum: read the number of players online from Central (TD18)`

### Task 2: Portalblok

**Files:**
- Create: `ext/dodian/gamelink/portal/players_online.php`,
  `ext/dodian/gamelink/styles/all/template/portal_players_online.html`,
  `ext/dodian/gamelink/styles/all/theme/portal_players_online.css`
- Modify: `ext/dodian/gamelink/config/services.yml`, `ext/dodian/gamelink/language/en/common.php`,
  `ext/dodian/gamelink/README.md`

**Interfaces:**
- Consumes: `dodian.gamelink.players_online`, `total(): int|null`
- Produces: service `dodian.gamelink.portal.players_online` met tag `board3.portal.module`

- [x] **Step 1: Maak de module** `dodian\gamelink\portal\players_online extends
  \board3\portal\modules\module_base`, naar het voorbeeld van
  `ext/dodian/portaltopics/module/topic_list.php`:
  - `$columns = 10` (links en rechts), `$name = 'GAMELINK_PLAYERS_ONLINE'`,
    `$image_src = 'portal_recent.png'`, `$language = ['file' => 'common', 'vendor' => 'dodian/gamelink']`.
  - Constructor: `players_online $players`, `\phpbb\template\template $template`,
    `\phpbb\db\driver\driver_interface $db`, `$modules_table` (`%core.table_prefix%portal_modules`).
  - `get_template_side($module_id)`: zet `S_GAMELINK_ONLINE` (bool, `total() !== null`) en
    `GAMELINK_ONLINE_TOTAL` (int) en geeft `'@dodian_gamelink/portal_players_online.html'` terug.
  - `get_template_acp($module_id)`: `['title' => $this->name, 'vars' => []]`.
  - `install($module_id)` zet `module_fa_icon` op `fa-users`, zoals `topic_list`;
    `uninstall($module_id, $db)` geeft `true`.

- [x] **Step 2: Maak het template.** Neem de kop en de voet (`LR_BLOCK_*`, icoon, titel) over van
  `portal_topic_list.html`. Inhoud:

```twig
{% if S_GAMELINK_ONLINE %}
<p class="gamelink-online">{{ GAMELINK_ONLINE_TOTAL }}</p>
{% else %}
<p class="gamelink-online-down">{{ lang('GAMELINK_ONLINE_UNAVAILABLE') }}</p>
{% endif %}
```

  CSS: beide gecentreerd, het getal vet en `2em`; geen eigen kleuren, zodat de forumstijl geldt.

- [x] **Step 3: Voeg de teksten toe:** `GAMELINK_PLAYERS_ONLINE` = `Players online`,
  `GAMELINK_ONLINE_UNAVAILABLE` = `Currently unavailable`.

- [x] **Step 4: Vul de README van gamelink aan** met een kop "Players online block": Board3 Portal is
  alleen hiervoor nodig, de tunnel moet `/worlds.js` doorgeven, blok toevoegen via ACP > Extensions >
  Portal > Portal Modules, en het gedrag van 60 seconden en bij storing.

- [x] **Step 5: Controleer.** `php -l` op de PHP-bestanden: `No syntax errors detected`. Draai
  `php tools/players_online_check.php` opnieuw: alleen `ok`.

- [x] **Step 6: Commit** deze zes bestanden: `Forum: portal block with the players online (TD18)`

### Task 3: Livegang

Wacht per stap op de gebruiker: dit wijzigt de tunnel en het forum.

- [x] **Step 1:** Laat de Cloudflare Tunnel `api.uberon.net` precies het pad `/worlds.js` doorgeven.
  Controle: `curl https://api.uberon.net/worlds.js` geeft 200 met `{"worlds":[...]}`;
  `https://api.uberon.net/api/admin/setup` mag van buiten geen 200 geven.
- [x] **Step 2:** Upload `ext/dodian/gamelink` en leeg de cache in het ACP. Er is geen migratie.
- [x] **Step 3:** Voeg het blok "Players online" toe in de portal. Vergelijk het getal met de som van
  de kolom Online in het beheerpaneel van Central; log een speler in en kijk na 2 minuten opnieuw
  (Central ververst elke 45 seconden, het forum elke 60).
- [x] **Step 4:** Bekijk het blok ook op een gewone forumpagina en op een smal scherm.
- [ ] **Step 5 (overgeslagen op verzoek van de gebruiker, 28 december 2026):** Zet op een rustig moment Board3 Portal kort uit: het forum, de highscores en het
  Discord-tabblad blijven werken. Zet de portal weer aan en kijk of het blok er nog staat.
