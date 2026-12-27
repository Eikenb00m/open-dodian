# TD16c Implementation Plan: link Discord only via the forum

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`)
> syntax for tracking.

**Goal:** Players link their Discord account in the forum UCP through Discord OAuth2; Central
stores the link (one Discord account per game account), and the in-game `::discordlink` flow
with its bot DMs is removed.

**Architecture:** The forum does the OAuth2 dance (scope `identify`), gets the Discord user id and
sends it to Central over the existing signed registration API. Central writes
`accounts.discord_id`; the existing `account_discord_id_events` trigger and the TD16 role job then
apply roles and nickname. A unique index makes a second link of the same Discord id fail with 409.

**Tech Stack:** Central: Kotlin, Ktor, JDA, PostgreSQL, Flyway, JUnit 5 (`AdminTestDb`). Forum:
PHP 7.4+, phpBB 3.3 extension API, curl. Game: Kotlin (open-dodian).

**Spec:** `docs/agent-tasks/TD16c-discord-via-forum.md` (binding; read it first).

## Global Constraints

- Three repos. Tasks C1-C2: `../Ub3rOn-Central-Server`, branch `td16-forum-roles`. Tasks F1-F2:
  `../dodian-forum`, branch `td16-forum-roles`. Task G1: `open-dodian`, new branch
  `td16c-discord-forum` from `main`. Commit per task; never push.
- Central tests: `export JAVA_HOME="C:/Users/Jeroen/.jdks/temurin-21.0.9"; ./gradlew :central-app:test`
  (about 7 minutes; use `--tests` while iterating, the whole suite before the commit).
- Forum checks: plain PHP script `tools/discord_link_check.php`, run with
  `/c/xampp/php/php tools/discord_link_check.php` from the forum repo root, in the style of
  `tools/role_sync_check.php`.
- Discord ids are strings of digits on the wire and in the forum (`^[0-9]{17,20}$`), `Long` in Kotlin.
- Spec copy, verbatim (forum language file, English keys, Dutch board is not required):
  "This Discord account is already linked to another account." for the 409 case. Other messages
  in English, short, in `language/en/common.php` / `ucp_gamelink.php`.
- OAuth2: authorize `https://discord.com/oauth2/authorize`, token
  `https://discord.com/api/oauth2/token`, user `https://discord.com/api/users/@me`, scope
  `identify` only, `response_type=code`, `prompt=consent` not set.
- The Discord access token is never stored or logged. The client secret lives in `config_text`
  key `gamelink_discord_secret` and is never echoed back in the ACP.
- No comments that narrate the change; follow AGENTS.md comment rules in each repo.

## Review Focus

1. Two forum accounts linking the same Discord id at the same moment: exactly one wins, the
   other gets 409 (unique index, not a read-then-write check). → test in C1.
2. Replacing a link with another Discord id: the old Discord user loses roles and nickname. The
   existing trigger plus `RoleSyncService.reapply` schedules both `discord_id` and
   `applied_discord_id`, but only when an `account_discord_roles` row exists → F2 calls
   `role_sync->sync_user` after every successful link and unlink so the row exists; C1 tests
   that reapply is triggered after link/unlink.
3. A callback replayed (browser back, refresh) or with a foreign `state`: refused, nothing linked;
   state is single-use and bound to the session. → check in F1.
4. Discord returns an error (`error=access_denied`) or the token exchange fails: a message on the
   UCP tab, no PHP warning, no link. → check in F1 (pure parse helpers) and live test.
5. Existing duplicate links in a live database when the migration runs: the migration must not
   fail; the lowest account id keeps the link. → test in C1.

---

### Task C1: Central link and unlink API

**Files:**
- Create: `central-common/src/main/resources/db/migration/V39__discord_link_unique.sql`
- Create: `central-app/src/main/kotlin/dev/or2/central/discord/DiscordAccountLinks.kt`
- Create: SQL resources under `central-common/src/main/resources/sql/central/discord/`:
  `link_by_forum.sql`, `unlink_by_forum.sql`, `account_by_forum.sql` (names may differ; one
  statement each, like the existing files there)
- Modify: `central-app/src/main/kotlin/dev/or2/central/registration/http/RegistrationRoutes.kt`,
  `CentralApplication.kt` (Koin wiring)
- Test: `central-app/src/test/kotlin/dev/or2/central/discord/DiscordAccountLinksTest.kt`,
  `central-app/src/test/kotlin/dev/or2/central/registration/RegistrationRoutesTest.kt`,
  `central-app/src/test/kotlin/dev/or2/central/admin/AdminMigrationTest.kt`

**Interfaces:**
- Produces: `class DiscordAccountLinks(dataSource: DataSource)` with
  `fun link(forumUserId: Int, discordUserId: String)` and `fun unlink(forumUserId: Int)`. Both throw
  `RegistrationFailure` for: 400 `invalid_request` (id not `^[0-9]{17,20}$`), 404 `not_found`
  (no account with that `forum_user_id`), 409 `discord_in_use` (unique violation, SQLState
  `23505`). Linking the same id again is a no-op success; unlinking with no link is a success.
- Produces routes (inside the signed `/api/registration` block, on `Dispatchers.IO`):
  `PUT /accounts/by-forum/{forumUserId}/discord` body `{"discordUserId":"..."}` → 204;
  `DELETE /accounts/by-forum/{forumUserId}/discord` → 204. Errors as `ApiError` like the other
  routes.
- Roles and nickname are NOT applied by the route; the trigger `account_discord_id_events` and
  `AccountDiscordIdNotifyHandler` already do that.

- [ ] **Step 1: Write the failing tests**

`DiscordAccountLinksTest` (with `AdminTestDb`, accounts created like `RegistrationServiceTest`):
- `links a forum account` → `accounts.discord_id` = `"197046182801965057"`.
- `linking the same id twice is fine`.
- `second account with the same id gets discord_in_use` → `RegistrationFailure` status 409,
  code `discord_in_use`; first account unchanged.
- `relinking replaces the old id`.
- `unlink clears the id` and `unlink without link succeeds`.
- `unknown forum user is not_found` (404) and `bad id is invalid_request` for `"abc"`, `"123"`,
  `"1".repeat(21)`.
- `concurrent links of one id leave exactly one owner`: two threads, two accounts, same id,
  started together with a latch; one success, one 409.

`AdminMigrationTest`: seed two accounts with the same `discord_id` before V39 (follow the file's
pattern for running migrations up to a version), migrate, assert the lower id keeps it and the
other is `NULL`, and that a duplicate insert now fails.

`RegistrationRoutesTest`: PUT returns 204, a second account with the same id returns 409 with
code `discord_in_use`, DELETE returns 204, unsigned PUT is rejected like the other routes.

- [ ] **Step 2: Run, expect FAIL** — `--tests "*DiscordAccountLinksTest*" --tests "*AdminMigrationTest*" --tests "*RegistrationRoutesTest*"`: unresolved `DiscordAccountLinks`.

- [ ] **Step 3: Implement.** V39: clear duplicates keeping `MIN(id)` per `discord_id`
  (`RAISE NOTICE` the count), drop `idx_accounts_discord_id`, create
  `CREATE UNIQUE INDEX uq_accounts_discord_id ON accounts (discord_id) WHERE discord_id IS NOT NULL AND discord_id <> ''`.
  `DiscordAccountLinks` maps SQLState `23505` to the 409 failure. Wire it into
  `registrationRoutes(...)` as a new parameter.

- [ ] **Step 4: Run, expect PASS**; then the whole `:central-app:test`.

- [ ] **Step 5: Commit** — `Central: link Discord accounts through the forum API (TD16c)`.

### Task C2: Remove the in-game link flow from Central

**Files:**
- Delete: `central-app/.../worldlink/handlers/DiscordLinkHandler.kt`,
  `central-app/.../discord/DiscordLinkMessenger.kt`, `central-app/.../discord/DiscordLinkService.kt`,
  the `pending_*` SQL files under `sql/central/discord/` and any tests only covering them.
- Modify: `DiscordInteractionListener.kt` (remove the code buttons; delete the file if nothing is
  left and unregister it), `WorldLinkHandler.kt`, `DiscordPackets.kt` (keep only
  `ServerDiscordIdSyncPacket`), `WorldOpcodes.kt` (remove opcodes 88-92 and the
  `GAME_DISCORD_LINK_*` constants; leave one line `// 88-92: retired Discord link packets, do not reuse`),
  `PacketCatalog.kt`, `DiscordRuntime.kt`, `DiscordBotService.kt`, `DiscordRuntimeConfig.kt`
  (drop `pendingTtlMinutes` / `codeButtonCount` and their config keys; unknown keys in old config
  files must still load), `CentralApplication.kt`, README if it documents `::discordlink`.
- Create: `central-common/src/main/resources/db/migration/V40__drop_discord_link_pending.sql`
  (`DROP TABLE IF EXISTS discord_link_pending`).

**Interfaces:**
- Consumes: nothing from C1.
- Keeps: `ServerDiscordIdSyncPacket`, `AccountDiscordIdNotifyHandler`, `find_discord_id_by_account.sql`
  and `update_discord_id.sql` only if something still uses them (delete otherwise).

- [ ] **Step 1:** Remove the code; `grep -rn "DiscordLink\|discord_link_pending\|DISCORD_LINK" central-*/src`
  returns only the retired-opcodes line and V25.
- [ ] **Step 2:** `AdminMigrationTest`: `discord_link_pending` no longer exists after migrate.
- [ ] **Step 3: Run** the whole `:central-app:test` and `./gradlew build -x test`, expect PASS.
- [ ] **Step 4: Commit** — `Central: remove the in-game Discord link flow (TD16c)`.

### Task G1: Remove `::discordlink` from the game

**Files (open-dodian, branch `td16c-discord-forum`):**
- Delete: `content/other/discord/` module (and its entry in `settings.gradle.kts` or wherever
  content modules are listed).
- Modify: `api/net/src/main/kotlin/org/rsmod/api/net/central/CentralDiscordWorldLink.kt`,
  `WorldLinkFrameSpecs.kt`, `WorldLinkPacketDsl.kt`: drop the link-pending / invalidate packets
  (opcodes 88-92); keep handling of the server Discord id sync packet.

- [ ] **Step 1:** Remove the code; `grep -rn "discordlink\|DISCORD_LINK\|DiscordLinkPending" --include=*.kt --include=*.kts .`
  (excluding `build/`) returns nothing.
- [ ] **Step 2: Run** `gradlew build -x test` and `gradlew :api:net:test`, expect PASS.
- [ ] **Step 3: Commit** — `Game: remove ::discordlink, Discord is linked on the forum (TD16c)`.

### Task F1: Forum OAuth2 plumbing and settings

**Files (dodian-forum):**
- Create: `ext/dodian/gamelink/service/discord_oauth.php`
- Create: `ext/dodian/gamelink/migrations/add_discord_link.php` (config `gamelink_discord_client_id`
  = `''`; config_text `gamelink_discord_secret` = `''`; columns on the users table
  `gamelink_discord_id` VARCHAR(20) default `''` and `gamelink_discord_name` VARCHAR(64) default `''`;
  depends on the latest existing gamelink migration)
- Modify: ACP settings page (`acp/main_module.php`, `adm/style/acp_gamelink.html`,
  `language/en/acp_gamelink.php`): Client ID text field, Client secret password field (empty =
  unchanged, never prefilled), read-only redirect URL =
  absolute URL of route `dodian_gamelink_discord_callback`.
- Modify: `config/services.yml`
- Create: `tools/discord_link_check.php`

**Interfaces:**
- Produces `class discord_oauth` (service `dodian.gamelink.discord_oauth`) with:
  - `public function enabled(): bool` — client id and secret both set.
  - `public function authorize_url(string $state, string $redirect_uri): string`
  - `public static function new_state(): string` — 32 hex chars from `random_bytes(16)`.
  - `public static function state_matches(?string $expected, ?string $given): bool` —
    `hash_equals`, false when either is empty.
  - `public function fetch_user(string $code, string $redirect_uri): array` — returns
    `['id' => '...', 'name' => '...']` (`name` = `global_name` if set, else `username`), or
    `['error' => '<language key>']` on any failure (HTTP status, curl error, bad JSON, id not
    matching `^[0-9]{17,20}$`). Token is a local variable only.
  - `public static function parse_user(string $json): ?array` — the JSON → array step of
    `fetch_user`, pure, so it can be checked without network.
  - `public function link(int $forum_user_id, string $discord_id): string` and
    `public function unlink(int $forum_user_id): string` — call Central via
    `central_client->registration('PUT'|'DELETE', '/accounts/by-forum/{id}/discord', ...)`;
    return `'ok'`, `'in_use'` (HTTP 409) or `'error'`.

- [ ] **Step 1: Write** `tools/discord_link_check.php` asserting: `new_state()` is 32 hex and
  differs between calls; `state_matches('abc','abc')` true, `('abc','abd')`, `('', '')`,
  `(null,'x')` false; `authorize_url` contains `scope=identify`, `response_type=code`, the
  urlencoded redirect and the state; `parse_user` on `{"id":"197046182801965057","username":"a","global_name":"B"}`
  gives name `B`, with `global_name` null gives `a`, on `{"id":"12"}` and on `not json` gives null.
- [ ] **Step 2: Run, expect FAIL** (class not found).
- [ ] **Step 3: Implement** the service, migration and ACP fields.
- [ ] **Step 4: Run, expect PASS**; install the migration on the test board
  (`php bin/phpbbcli.php db:migrate`) and see the ACP fields.
- [ ] **Step 5: Commit** — `Forum: Discord OAuth2 service and settings (TD16c)`.

### Task F2: Forum UCP tab and callback

**Files (dodian-forum):**
- Create: `ext/dodian/gamelink/ucp/discord_info.php`, `ucp/discord_module.php`,
  `styles/prosilver/template/ucp_gamelink_discord.html`, `language/en/ucp_gamelink.php`,
  `controller/discord.php`, `migrations/add_discord_ucp_module.php` (UCP category
  `UCP_PROFILE`, mode `discord`, title `UCP_GAMELINK_DISCORD`).
- Modify: `config/routing.yml` (`dodian_gamelink_discord_start` `/gamelink/discord/start`,
  `dodian_gamelink_discord_callback` `/gamelink/discord/callback`), `config/services.yml`.

**Interfaces:**
- Consumes: `discord_oauth` (F1), `role_sync->sync_user($user_id)` (exists).
- Session state: store the state in the phpBB session-bound storage the extension can reach
  (e.g. a `gamelink_discord_state` cookie set with `$user->set_cookie` plus the session id, or a
  row keyed by `session_id`); must be single-use: cleared on every callback, valid or not.

Behaviour (spec "Wat de speler ziet"):
- Start: logged-in, activated user with a game account only; else back to the UCP tab with a
  message. Disabled (no client id/secret): tab text says linking is not available yet, no button.
- Callback: `error` param → message, no change. State mismatch → message, no change. Otherwise
  `fetch_user`, then `link`. `in_use` → "This Discord account is already linked to another
  account." `ok` → store `gamelink_discord_id`/`_name` on the user, call `role_sync->sync_user`,
  message "Linked to <name>". Always redirect to the UCP tab (no Discord data in the URL).
- Unlink: POST with form key and phpBB `confirm_box`; on `ok` clear both columns and call
  `role_sync->sync_user`.

- [ ] **Step 1:** Extend `tools/discord_link_check.php` only for any new pure helper.
- [ ] **Step 2: Implement** module, template, controller, routes, language.
- [ ] **Step 3: Run** `tools/discord_link_check.php` (PASS) and `db:migrate` on the test board; the
  UCP shows the Discord tab with the not-available text while no client id is set.
- [ ] **Step 4: Commit** — `Forum: Discord tab in the UCP with OAuth2 link and unlink (TD16c)`.

### Task L: Live test (main chat)

Spec "Testen" 1-8 with the local board, Central, game and the Uberon test app (its Client ID and
secret; the redirect URL added in the Developer Portal). Test 1-4 and 6 need a second Discord
account that is not the server owner.
