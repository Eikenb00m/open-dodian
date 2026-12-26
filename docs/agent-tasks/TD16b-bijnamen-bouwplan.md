# TD16b Discord nicknames Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The Central Discord bot keeps a linked member's server nickname equal to their game name.

**Architecture:** The nickname rides along in the existing per-Discord-user role job
(`RoleSyncService.sync`): the job works out one `NicknameTarget` per Discord user from the rows it
already reads, and `DiscordRoleSync.applyToUser` applies it after the roles. Two new triggers
(game-name change, member changes own nickname) schedule the same job.

**Tech Stack:** Kotlin, JDA 5, PostgreSQL, JUnit 5 with the embedded test database.

**Spec:** `docs/agent-tasks/TD16-rollen-via-forum.md`, section "Aanvulling: bijnamen gelijk aan de
gamenaam" (open-dodian repo). Repo for all code: `../Ub3rOn-Central-Server`, branch
`td16-forum-roles`.

## Global Constraints

- Only accounts with a row in `account_discord_roles` take part (same set as the role sync).
- Name = `display_name` of the account's character with the lowest `account_characters.id`.
- Several accounts on one Discord user: highest `Rights.fromRightsColumn(rights).level`
  (`dev.or2.central.account.Rights` in central-common); tie → lowest account id.
- Old user (account unlinked or moved): clear the nickname only if it equals that account's game
  name, case-insensitive. Never touch other nicknames; never touch members without a linked account.
- Nickname already correct → no Discord call.
- Skip with one log line, never FAILED, never a retry: guild owner, member above the bot
  (`!selfMember.canInteract(member)`), bot without `Permission.NICKNAME_MANAGE`, or a Discord error
  while setting the nickname. Roles still apply and the job status is decided by roles only.
- Forum is not changed. Comments: English, minimal (AGENTS.md style of the Central repo).
- Tests: `export JAVA_HOME="C:/Users/Jeroen/.jdks/temurin-21.0.9"`, focused with
  `./gradlew :central-app:test --tests '<Class>'`; full `./gradlew :central-app:test` once at the
  end of each task (~7 min).

## Review Focus

1. Bot's own nickname change fires the nickname event → job → must be a no-op, not a loop
   (Task 1 test `unchanged nickname makes no call`).
2. Member whose nickname differs only in case from the game name → treated as correct, no call
   (Task 1 test `case-only difference is kept`).
3. Relink 111 → 222: 222 gets the name, 111 is cleared only when still equal (Task 1 service test).
4. Missing Manage Nicknames must not turn the role apply into FAILED (Task 1 test
   `nickname refusal keeps roles applied`).
5. Account without any character row → no nickname set, roles unaffected (Task 1 service test).

---

### Task N1: Nickname in the role job

**Files:**
- Modify: `central-common/src/main/resources/sql/central/roles/roles_by_discord.sql`
- Modify: `central-app/src/main/kotlin/dev/or2/central/roles/RoleModels.kt`
- Modify: `central-app/src/main/kotlin/dev/or2/central/roles/RoleSyncService.kt`
- Modify: `central-app/src/main/kotlin/dev/or2/central/discord/DiscordRoleSync.kt`
- Test: `central-app/src/test/kotlin/dev/or2/central/discord/DiscordRoleSyncTest.kt`
- Test: `central-app/src/test/kotlin/dev/or2/central/roles/RoleSyncServiceTest.kt`

**Interfaces:**
- Produces in `RoleModels.kt`:
  - `data class NicknameTarget(val name: String?, val clearIfEquals: Set<String>)` with
    `companion object { val NONE = NicknameTarget(null, emptySet()) }`.
  - `DiscordRoleApplier.applyToUser(discordUserId: Long, wanted: Set<Long>, managed: Set<Long>, nickname: NicknameTarget = NicknameTarget.NONE): DiscordApplyStatus`
- Produces in `DiscordRoleSync.kt`:
  - `RoleMember` gains `val nickname: String?`, `val nicknameBlocker: String?` (null when the bot may
    change it, otherwise a short reason: `"guild owner"`, `"above the bot"`,
    `"missing Manage Nicknames"`), `fun setNickname(value: String?)`.
  - `companion object` pure function
    `fun nicknameChange(current: String?, target: NicknameTarget): NicknameAction`
    with `sealed interface NicknameAction { data object Keep : NicknameAction; data class Change(val value: String?) : NicknameAction }`.
    Rules: `target.name != null` → Keep if `current.equals(name, ignoreCase = true)`, else
    Change(name). `target.name == null` → Change(null) if current matches any of `clearIfEquals`
    ignoring case, else Keep.

- [ ] **Step 1: Write failing tests in `DiscordRoleSyncTest`** (extend `FakeMember` with
  `nickname`, `nicknameBlocker`, recorded `setNickname` calls)
  - `nicknameChange sets the game name` — current `"bob"`, target `NicknameTarget("Jeroen G", emptySet())` → `Change("Jeroen G")`.
  - `case-only difference is kept` — current `"jeroen g"`, same target → `Keep`.
  - `old name is cleared` — current `"Jeroen G"`, `NicknameTarget(null, setOf("jeroen g"))` → `Change(null)`.
  - `foreign nickname is left alone` — current `"Captain"`, `NicknameTarget(null, setOf("Jeroen G"))` → `Keep`.
  - `unchanged nickname makes no call` — applyToUser with member nickname `"Jeroen G"` and target name `"Jeroen G"` → `setNickname` never called, status `APPLIED`.
  - `nickname refusal keeps roles applied` — member with `nicknameBlocker = "missing Manage Nicknames"` → roles replaced, no `setNickname`, status `APPLIED`.
  - `nickname error keeps roles applied` — `setNickname` throws → status `APPLIED`.
- [ ] **Step 2: Run** `./gradlew :central-app:test --tests 'dev.or2.central.discord.DiscordRoleSyncTest'` — expect compile failure / FAIL.
- [ ] **Step 3: Implement** `NicknameTarget`, the new `applyToUser` parameter (update
  `NoDiscordRoles` and the test `FakeDiscord`), `nicknameChange`, and in `DiscordRoleSync.applyToUser`
  apply the nickname after `replaceRoles`, inside its own try/catch, logging a skip with
  `nicknameBlocker` or the error. In `JdaRoleGuild.member` fill the new members from the retrieved
  `Member`: `nickname = member.nickname`; blocker order: `member.isOwner` → `"guild owner"`,
  `!guild.selfMember.hasPermission(Permission.NICKNAME_MANAGE)` → `"missing Manage Nicknames"`,
  `!guild.selfMember.canInteract(member)` → `"above the bot"`;
  `setNickname` = `guild.modifyNickname(member, value).complete()`.
- [ ] **Step 4: Run** the same test class — PASS.
- [ ] **Step 5: Service side.** `roles_by_discord.sql` adds two columns after `updated_at`:
  `a.rights` and
  `(SELECT c.display_name FROM account_characters c WHERE c.account_id = a.id ORDER BY c.id LIMIT 1)`.
  `SyncRow` gains `rights: String` and `displayName: String?`. In `sync()`, per Discord user build
  the target with a private function `nicknameFor(user: Long, rows: List<SyncRow>): NicknameTarget`:
  name = displayName of the linked row (`discordId == user`) with the highest
  `Rights.fromRightsColumn(rights).level`, tie lowest `accountId`,
  skipping rows whose displayName is null/blank; clearIfEquals = non-blank displayNames of rows
  with `appliedDiscordId == user && discordId != user`. Pass it to `applyToUser`.
- [ ] **Step 6: Failing service tests in `RoleSyncServiceTest`** (FakeDiscord records the
  `NicknameTarget` per user):
  - `linked user gets the game name` — account with character `"Jeroen G"` linked to 111 → target for 111 is `NicknameTarget("Jeroen G", emptySet())`.
  - `relink clears the old user only by name` — account moves 111 → 222 → 222 gets `"Jeroen G"`, 111 gets `NicknameTarget(null, setOf("Jeroen G"))`.
  - `highest rank names a shared Discord user` — two accounts on 111, MOD `"Modder"` and none `"Player"` → `"Modder"`; equal ranks → lower account id's name.
  - `account without character sets no name` — no character row → `NicknameTarget(null, emptySet())`, roles still applied.
- [ ] **Step 7: Run** `./gradlew :central-app:test --tests 'dev.or2.central.roles.RoleSyncServiceTest'` — PASS; then the full suite — all pass.
- [ ] **Step 8: Commit** (by path) `Central: Discord nicknames follow the game name (TD16)`.

### Task N2: Triggers for name changes

**Files:**
- Modify: `central-app/src/main/kotlin/dev/or2/central/notify/handlers/CharacterDisplayNameNotifyHandler.kt`
- Modify: `central-app/src/main/kotlin/dev/or2/central/CentralApplication.kt` (Koin wiring line `single { CharacterDisplayNameNotifyHandler(get(), get()) }`)
- Modify: `central-app/src/main/kotlin/dev/or2/central/discord/DiscordGuildMembers.kt`
- Modify: `central-app/src/main/kotlin/dev/or2/central/discord/DiscordRuntime.kt`
- Modify: `README.md` (Discord permissions: add "Manage Nicknames" next to "Manage Roles"; one line on nicknames)
- Test: a new `central-app/src/test/kotlin/dev/or2/central/notify/handlers/CharacterDisplayNameNotifyHandlerTest.kt` if the handler's collaborators can be faked cheaply; otherwise none (straight wiring, AGENTS rule).

**Interfaces:**
- Consumes: `RoleSyncService.reapply(accountId: Long)` and `reapplyForDiscordUser(discordUserId: Long)` (existing).
- Produces: `CharacterDisplayNameNotifyHandler(broadcaster, socialService, roleSync: RoleSyncService)`;
  `DiscordGuildMembers(guildId, onJoin: (Long) -> Unit, onNicknameChanged: (Long) -> Unit)`.

- [ ] **Step 1:** `CharacterDisplayNameNotifyHandler.handle` calls `roleSync.reapply(accountId)` after the
  existing work, in its own `runCatching` that logs a warning (a Discord problem must never stop
  the world-link name sync). Wire the third `get()` in `CentralApplication`.
- [ ] **Step 2:** `DiscordGuildMembers.onGuildMemberUpdateNickname` keeps `register(event.member)` and
  then calls `onNicknameChanged(event.member.idLong)` in `runCatching` with a warning log, like the
  join handler. `DiscordRuntime` passes `{ roleSyncService().reapplyForDiscordUser(it) }`.
- [ ] **Step 3:** README permission line.
- [ ] **Step 4:** Full suite `./gradlew :central-app:test` — all pass.
- [ ] **Step 5: Commit** (by path) `Central: resync Discord nicknames on name changes (TD16)`.

### Task C: Live test (main chat)

The spec's nickname test list plus the TD16 Discord checks, with the local test board, local
Central, the client and the Discord test bot.
