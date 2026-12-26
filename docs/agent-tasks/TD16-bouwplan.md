# TD16 Implementation Plan: forum-managed ranks and Discord roles

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or
> superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`)
> syntax for tracking.

**Goal:** phpBB groups decide a player's rank in Central (and so in the game) and their roles in
the Discord server.

**Architecture:** The forum extension stores group → (rank, Discord roles), works out each user's
result and sends it signed to Central. Central stores the wanted roles per account, sets
`accounts.rights`, kicks on demotion, and its Discord bot applies only the roles the mapping
manages, now or later (on link, guild join, bot start).

**Tech Stack:** Central: Kotlin, Ktor, JDA, PostgreSQL, Flyway, JUnit 5 (`AdminTestDb`). Forum:
PHP 7.4+, phpBB 3.3 extension API.

**Spec:** `docs/agent-tasks/TD16-rollen-via-forum.md` (read it first; it is binding).

## Global Constraints

- Two repos. Tasks A1-A4: `../Ub3rOn-Central-Server`. Tasks B1-B3: `../dodian-forum`. Commit in
  the repo you changed; never push.
- Central tests run with JDK 21: `JAVA_HOME=C:/Users/Jeroen/.jdks/temurin-21.0.9`,
  `./gradlew :central-app:test`.
- Every new route sits under `/api/registration` behind the existing `RegistrationGuard`.
- Discord IDs are strings of digits on the wire and in the forum; `Long` inside Kotlin.
- The forum may send rank `NONE`, `MOD` or `ADMIN` only. Sync never adds or removes the
  `OWNER` or `DEV` tokens.
- Sync touches only accounts with `accounts.forum_user_id`.
- Roles not in `managedDiscordRoles` are never removed.
- Error body: `{"error": "...", "code": "..."}` via the existing `RegistrationFailure`/`ApiError`.
- Never log the secret, the bot token or password hashes. Code, comments, commits in English.

## Review Focus

1. A user in two mapped groups (MOD group with role X, plain group with role Y) gets MOD and both
   X and Y; leaving one group keeps the other's role. → test in B1.
2. A Discord role deleted in Discord but still in the forum mapping: apply must skip unknown role
   IDs, not fail the whole member. → test in A3.
3. The same request sent twice (forum retry after a timeout) changes nothing and does not kick a
   second time. → test in A2.
4. A user unlinks Discord (`discord_id` set empty): managed roles are removed from the old Discord
   user. → test in A3 (via the stored `applied_discord_id`).
5. A forum admin removes a group (or a role) from the mapping: that role must disappear from
   members, but it is no longer in `managedDiscordRoles`, so a plain sync would leave it. Saving
   the mapping therefore sends the union of the old and new managed roles once. → test in B3.

---

### Task A1: Storage and rank merge (Central)

**Files:**
- Create: `central-common/src/main/resources/db/migration/V37__forum_roles.sql`
- Modify: `central-app/src/main/kotlin/dev/or2/central/admin/AdminRank.kt`
- Test: `central-app/src/test/kotlin/dev/or2/central/admin/AdminRankTest.kt`,
  `central-app/src/test/kotlin/dev/or2/central/admin/AdminMigrationTest.kt`

**Interfaces:**
- Produces: table `account_discord_roles(account_id INTEGER PRIMARY KEY REFERENCES accounts(id)
  ON DELETE CASCADE, wanted TEXT[] NOT NULL DEFAULT '{}', managed TEXT[] NOT NULL DEFAULT '{}',
  applied_discord_id TEXT NULL, updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP)`.
- Produces: `fun forumRightsColumn(rank: AdminRank, current: String?): String` in `AdminRank.kt`
  (rank is PLAYER, MOD or ADMIN; throws `IllegalArgumentException` for OWNER).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun `forum rank keeps OWNER and DEV`() {
    assertEquals("MOD,OWNER,DEV", forumRightsColumn(AdminRank.MOD, "ADMINISTRATOR,OWNER,DEV"))
}
@Test fun `forum rank NONE keeps OWNER`() {
    assertEquals("OWNER", forumRightsColumn(AdminRank.PLAYER, "ADMINISTRATOR,OWNER"))
}
@Test fun `forum rank replaces MOD with ADMINISTRATOR`() {
    assertEquals("ADMINISTRATOR", forumRightsColumn(AdminRank.ADMIN, "MOD"))
}
@Test fun `forum rank refuses OWNER`() {
    assertThrows<IllegalArgumentException> { forumRightsColumn(AdminRank.OWNER, "") }
}
```

In `AdminMigrationTest`, assert `account_discord_roles` exists after migrate (follow the file's
existing table checks).

- [ ] **Step 2: Run, expect FAIL** — `./gradlew :central-app:test --tests "*AdminRankTest*"`:
  unresolved `forumRightsColumn`.
- [ ] **Step 3: Implement** the migration and `forumRightsColumn`: rank tokens from the rank, then
  `OWNER` if present in `current`, then the other non-rank tokens (as `rightsColumnFor` keeps
  them), distinct, comma-joined.
- [ ] **Step 4: Run, expect PASS** — same command plus `--tests "*AdminMigrationTest*"`.
- [ ] **Step 5: Commit** — `Central: storage for forum-managed Discord roles (TD16)`.

### Task A2: Role sync service (Central)

**Files:**
- Create: `central-app/src/main/kotlin/dev/or2/central/roles/RoleSyncService.kt`,
  `central-app/src/main/kotlin/dev/or2/central/roles/RoleModels.kt`
- Create: SQL files under `central-common/src/main/resources/sql/central/roles/` as needed
  (follow `sql/central/registration/`)
- Test: `central-app/src/test/kotlin/dev/or2/central/roles/RoleSyncServiceTest.kt`

**Interfaces:**
- Consumes: `forumRightsColumn` (A1), `RegistrationFailure` (existing).
- Produces in `RoleModels.kt`:

```kotlin
data class RoleRequest(val rank: String, val discordRoles: List<String>, val managedDiscordRoles: List<String>)
data class RoleResult(val rank: String, val discord: String)
data class RoleBatchAccount(val forumUserId: Int, val rank: String, val discordRoles: List<String>)
data class RoleBatchRequest(val managedDiscordRoles: List<String>, val accounts: List<RoleBatchAccount>)
data class RoleBatchResult(val updated: Int, val unknown: List<Int>, val discordQueued: Int)
enum class DiscordApplyStatus(val wire: String) {
    APPLIED("applied"), NOT_LINKED("not_linked"), NOT_IN_GUILD("not_in_guild"),
    BOT_OFFLINE("bot_offline"), FAILED("failed"), QUEUED("queued"),
}
data class DiscordRoleInfo(val id: String, val name: String, val assignable: Boolean)
data class DiscordRoleList(val available: Boolean, val roles: List<DiscordRoleInfo>)
interface DiscordRoleApplier {
    /** Applies now and returns the outcome; [discordUserId] null means not linked. */
    fun apply(discordUserId: Long?, wanted: Set<Long>, managed: Set<Long>, previousDiscordUserId: Long?): DiscordApplyStatus
    fun enqueue(discordUserId: Long?, wanted: Set<Long>, managed: Set<Long>, previousDiscordUserId: Long?)
    fun roles(): DiscordRoleList
}
object NoDiscordRoles : DiscordRoleApplier  // bot disabled: BOT_OFFLINE, no-op enqueue, available=false
```

- Produces in `RoleSyncService(dataSource: DataSource, applier: DiscordRoleApplier)`:
  `fun set(forumUserId: Int, request: RoleRequest): RoleResult`,
  `fun batch(request: RoleBatchRequest): RoleBatchResult`,
  `fun reapply(accountId: Long)` (enqueue stored roles; used by A3),
  `fun reapplyAll()` (enqueue every row of `account_discord_roles`).

- [ ] **Step 1: Write the failing tests** (with `AdminTestDb` and a recording fake applier,
  pattern of `RegistrationServiceTest`):
  - `set refuses OWNER and unknown ranks` → `RegistrationFailure` status 400 code `invalid_rank`.
  - `set refuses wanted roles outside managed` → 400 `invalid_roles`; also for a non-digit ID.
  - `set on unknown forum user` → 404 `unknown_account`.
  - `set MOD stores rights and roles` → `accounts.rights == "MOD"`, row in
    `account_discord_roles` with `wanted = {"1"}`, `managed = {"1","2"}`, result
    `RoleResult("MOD", "not_linked")` for an account without `discord_id`.
  - `set keeps OWNER` → rights `"ADMINISTRATOR,OWNER"` stays `"OWNER"` after rank `NONE`.
  - `demotion kicks once` → after MOD then NONE, exactly one `pg_notify` on
    `punishment_kick_events` (LISTEN on a second connection); sending NONE again sends none.
  - `promotion does not kick`.
  - `batch over 100 accounts` → 400 `batch_too_large`.
  - `batch skips unknown and queues discord` → `RoleBatchResult(updated = 1, unknown = [99],
    discordQueued = 1)` and the fake saw one `enqueue`.
- [ ] **Step 2: Run, expect FAIL** — `--tests "*RoleSyncServiceTest*"`.
- [ ] **Step 3: Implement.** One transaction per account: read `id, rights, discord_id` by
  `forum_user_id`; write rights with `forumRightsColumn`; upsert `account_discord_roles`; if the
  old rank level is higher than the new one, `SELECT pg_notify('punishment_kick_events',
  json_build_object('account_id', id::text, 'character_id', 0)::text)` (character 0 kicks every
  character of the account in the game). After commit: `set` calls `applier.apply`, `batch`
  calls `applier.enqueue`. Log one line per rank change: account id, old and new rank.
- [ ] **Step 4: Run, expect PASS.**
- [ ] **Step 5: Commit** — `Central: role sync service for forum ranks (TD16)`.

### Task A3: Discord role applier (Central)

**Files:**
- Create: `central-app/src/main/kotlin/dev/or2/central/discord/DiscordRoleSync.kt`
- Modify: `discord/DiscordRuntime.kt` (create it, add to `Components`),
  `discord/DiscordBotService.kt` (bind after `awaitReady`, then `reapplyAll`),
  `discord/DiscordGuildMembers.kt` (on join → reapply for that Discord user),
  `notify/handlers/AccountDiscordIdNotifyHandler.kt` (→ `reapply(accountId)`),
  `CentralApplication.kt` (Koin wiring; `NoDiscordRoles` when the bot is disabled)
- Test: `central-app/src/test/kotlin/dev/or2/central/discord/DiscordRoleSyncTest.kt`

**Interfaces:**
- Consumes: `DiscordRoleApplier`, models, `RoleSyncService.reapply/reapplyAll` (A2).
- Produces: `class DiscordRoleSync(guildId: Long) : DiscordRoleApplier` with `fun bind(jda: JDA)`
  and the pure
  `fun desiredRoles(current: Set<Long>, wanted: Set<Long>, managed: Set<Long>, existing: Set<Long>): Set<Long>`
  in its companion (`existing` = role IDs that exist in the guild).
- Produces: `RoleSyncService.reapplyForDiscordUser(discordUserId: Long)` (add to A2's class) for
  the join hook.

- [ ] **Step 1: Write the failing tests** for `desiredRoles`:

```kotlin
@Test fun `keeps roles outside the mapping`() =
    assertEquals(setOf(9L, 1L), desiredRoles(current = setOf(9L, 2L), wanted = setOf(1L), managed = setOf(1L, 2L), existing = setOf(1L, 2L, 9L)))
@Test fun `skips wanted roles that no longer exist`() =
    assertEquals(setOf(9L), desiredRoles(setOf(9L), setOf(5L), setOf(5L), existing = setOf(9L)))
@Test fun `empty wanted removes every managed role`() =
    assertEquals(setOf(9L), desiredRoles(setOf(1L, 2L, 9L), emptySet(), setOf(1L, 2L), setOf(1L, 2L, 9L)))
```

  Plus a service-level test in `RoleSyncServiceTest`: after `discord_id` goes from `"111"` to
  empty, `reapply` passes `previousDiscordUserId = 111` and `discordUserId = null`, and
  `applied_discord_id` is cleared.
- [ ] **Step 2: Run, expect FAIL.**
- [ ] **Step 3: Implement.** `apply`: unbound → `BOT_OFFLINE`; `discordUserId` null → remove
  managed roles from `previousDiscordUserId` if set, return `NOT_LINKED`; member not found
  (`retrieveMemberById`, 404) → `NOT_IN_GUILD`; else one `guild.modifyMemberRoles(member,
  desired roles).complete()`; any `ErrorResponseException` → log, `FAILED`. `enqueue` runs `apply`
  on a single-thread daemon executor. `roles()`: guild roles high to low without `@everyone`;
  `assignable = !role.isManaged && selfMember.canInteract(role)`. A2's service writes
  `applied_discord_id` = the account's current `discord_id` (or NULL) whenever it hands roles to
  the applier, so the next unlink knows whom to clean up.
- [ ] **Step 4: Run, expect PASS**; also the whole `:central-app:test`.
- [ ] **Step 5: Commit** — `Central: Discord bot applies forum-managed roles (TD16)`.

### Task A4: Routes, admin panel, docs (Central)

**Files:**
- Modify: `registration/http/RegistrationRoutes.kt`, `CentralApplication.kt` (pass the service)
- Modify: admin account rank editing (`admin/AccountAdminService.kt` and its route/page)
- Modify: `README.md` (registration section)
- Test: `central-app/src/test/kotlin/dev/or2/central/registration/RegistrationRoutesTest.kt`,
  `central-app/src/test/kotlin/dev/or2/central/admin/AccountAdminServiceTest.kt`

**Interfaces:**
- Consumes: `RoleSyncService`, `DiscordRoleApplier.roles()`.
- Produces routes: `GET /api/registration/discord/roles` → `DiscordRoleList`;
  `POST /api/registration/accounts/by-forum/{forumUserId}/roles` (`RoleRequest` → `RoleResult`);
  `POST /api/registration/roles/batch` (`RoleBatchRequest` → `RoleBatchResult`).

- [ ] **Step 1: Write the failing tests:** unsigned → 401 on all three; signed `roles` call
  returns 200 `{"rank":"MOD","discord":"not_linked"}`; `discord/roles` with `NoDiscordRoles`
  returns `{"available":false,"roles":[]}`; admin service refuses a rank change on an account
  with `forum_user_id` (except to or from OWNER) with a clear error, and still allows it without.
- [ ] **Step 2: Run, expect FAIL.**
- [ ] **Step 3: Implement** the routes (pattern of the existing `by-forum` routes) and the admin
  rule; the admin page shows "Managed on the forum" next to the rank of such accounts. README:
  the three routes, and that the bot needs "Manage Roles" with its own role above every role it
  gives.
- [ ] **Step 4: Run, expect PASS**; whole `:central-app:test` green.
- [ ] **Step 5: Commit** — `Central: role routes and read-only forum ranks in the admin (TD16)`.

### Task B1: Mapping table and role maths (forum)

**Files:**
- Create: `ext/dodian/gamelink/migrations/add_group_roles.php`,
  `ext/dodian/gamelink/service/role_sync.php`, `tools/role_sync_check.php`
- Modify: `ext/dodian/gamelink/config/services.yml`

**Interfaces:**
- Produces: table `{prefix}gamelink_group_roles(group_id UINT PK, game_rank VCHAR:8 default
  'NONE', discord_roles TEXT_UNI default '')`; migration depends on `add_hidden_realms`.
- Produces: service `dodian.gamelink.role_sync` (`\dodian\gamelink\service\role_sync`) with
  `public static function resolve(array $mapping, array $group_ids)` returning
  `['rank' => 'NONE'|'MOD'|'ADMIN', 'discordRoles' => string[]]` (`$mapping`: group_id =>
  `['rank' => ..., 'roles' => string[]]`), `public function mapping()`,
  `public static function managed(array $mapping)` (sorted unique string[]),
  `public function sync_user($user_id)` returning Central's status or `null` on failure,
  `public function sync_all()` returning `['updated' => int, 'unknown' => int, 'failed' => int]`.

- [ ] **Step 1: Write `tools/role_sync_check.php`** (plain PHP, exits 1 on a failed check, like
  `signature_check.php`): MOD group roles `['1']` plus plain group roles `['2']` → rank `MOD`,
  roles `['1','2']`; ADMIN beats MOD; no groups → `NONE`, `[]`; `managed` of both groups →
  `['1','2']`.
- [ ] **Step 2: Run, expect FAIL** — `php tools/role_sync_check.php`: class not found.
- [ ] **Step 3: Implement** migration and `role_sync`. `sync_user` reads the user's groups with
  `user_pending = 0`, calls `central_client::registration('POST',
  '/accounts/by-forum/{id}/roles', ...)`; status 404 counts as done; any other non-200 adds the
  user to config `gamelink_roles_dirty` (comma list) and returns `null`. `sync_all` pages all users
  except `USER_IGNORE` type and `ANONYMOUS`, 100 per `/roles/batch` request, and clears the dirty
  list on success.
- [ ] **Step 4: Run, expect PASS.**
- [ ] **Step 5: Commit** — `Forum: group role mapping and role maths (TD16)`.

### Task B2: Group events and retry (forum)

**Files:**
- Modify: `ext/dodian/gamelink/event/listener.php`, `config/services.yml`
- Create: `ext/dodian/gamelink/cron/task/role_sync.php`, migration
  `ext/dodian/gamelink/migrations/add_role_sync_cron.php` (config `gamelink_roles_dirty` '',
  `gamelink_role_sync_last_gc` 0)

**Interfaces:**
- Consumes: `role_sync::sync_user`, `sync_all` (B1).

- [ ] **Step 1: Subscribe** to `core.group_add_user_after`, `core.group_delete_user_after`,
  `core.user_set_group_attributes`, `core.user_set_default_group` → `sync_user` for each user in
  the event's `user_id_ary` (or `user_id`); `core.delete_group_after` → `sync_all`;
  `core.delete_user_after` → send rank `NONE`, no roles, for each deleted id.
- [ ] **Step 2: Cron task** every 900 seconds: `sync_user` for each id in
  `gamelink_roles_dirty`; keep the ones that fail.
- [ ] **Step 3: Check on the local test board** (see "Test"): add a user to a mapped group →
  Central log shows the rank change; stop Central, remove the user → group change succeeds and the
  user is in `gamelink_roles_dirty`; start Central, run `php bin/phpbbcli.php cron:run` → list
  empty.
- [ ] **Step 4: Commit** — `Forum: sync ranks on group changes, retry by cron (TD16)`.

### Task B3: ACP "Roles" page (forum)

**Files:**
- Modify: `ext/dodian/gamelink/acp/main_info.php` (mode `roles`, title `ACP_GAMELINK_ROLES`),
  `acp/main_module.php`, `language/en/acp_gamelink.php`, `language/en/info_acp_gamelink.php`
- Create: `ext/dodian/gamelink/adm/style/acp_gamelink_roles.html`,
  migration `ext/dodian/gamelink/migrations/add_roles_acp_mode.php`

- [ ] **Step 1: Page:** one row per group except `BOTS` and `GUESTS`: group name, select
  `NONE/MOD/ADMIN`, a checkbox per Discord role from `GET /discord/roles`. `assignable: false` →
  disabled, unchecked, with the explanation. `available: false` or no connection → rank select
  works, roles hidden, message shown. Shows the number of users in `gamelink_roles_dirty`.
- [ ] **Step 2: Save** (form key checked): store the table; send one `sync_all` whose
  `managedDiscordRoles` is the union of the managed roles before and after the save (Review Focus
  5); show the result line. Button "Resynchronise everyone" runs `sync_all` alone.
- [ ] **Step 3: Extend `tools/role_sync_check.php`:** a helper
  `role_sync::managed_for_save(array $old, array $new)` returns the union; assert removing a group
  that had role `'3'` still yields `'3'` in the managed list.
- [ ] **Step 4: Run** `php tools/role_sync_check.php`, expect PASS; check the page on the test board.
- [ ] **Step 5: Commit** — `Forum: ACP page to map groups to ranks and Discord roles (TD16)`.

### Task C: Live test (main chat)

Run the seven checks in the spec's "Test" section with the local phpBB, local Central, the client
and a Discord test server with a test bot (token only in the scratch config). Then update the
spec's status and the roadmap.
