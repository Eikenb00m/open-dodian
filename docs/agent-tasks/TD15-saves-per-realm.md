# TD15: elke realm een eigen karakterdatabase

**Model:** Sonnet (twee workers: A Central, B game-server) · **Status:** ✅ klaar (26-12-2026: live getest met realm 2 "Speed test", prefix `realm2`)

## Doel

Elke realm heeft zijn eigen saves. Wie inlogt op een world van een andere realm, heeft daar een
eigen karakter met eigen stats, inventaris, bank en positie. Realm 255 ("Dodian Alpha", de main
worlds) houdt de saves die er nu zijn. Een nieuwe realm (bijv. een speed-realm voor wedstrijden)
begint leeg. Account, wachtwoord, display name, vrienden/ignore en rang blijven gedeeld: die staan
in `public` en horen bij de persoon, niet bij een realm.

Besluit van de gebruiker (26 december 2026): altijd per realm, ongeacht de world. Worlds van
dezelfde realm delen hun saves.

## Hoe het nu werkt

- Saves staan in een schema per *world type* (`main`, of een leagues-key); zie
  `docs/world-types.md`. Elk schema krijgt dezelfde tabellen uit Centrals
  `db/world_type/V1__player_progress.sql` (`character_progress`, `character_varps`,
  `character_attrs`, inventarissen, ...). Er bestaat nu alleen schema `main`.
- De game-server kiest het schema met `worldType.key`:
  - `api/account/.../loader/AccountLoaderService.kt:200` (laden),
  - `api/account/.../saver/AccountSavingService.kt:108` (opslaan),
  - `api/realm-config/.../RealmConfigService.kt:45` (online-markeringen wissen na een crash),
  - `api/db/.../jdbc/GameDatabase.kt:53` (`migrateWorldTypeSchemas`: maakt de schema's aan met
    `FlywayMigrator.migrateWorldTypes(..., schemaNames)` uit de Central-bibliotheek; die neemt
    gewoon een lijst schemanamen).
- Central leest saves via de view `public.progress_all` (unie van elk schema met een
  `character_progress`-tabel; kolom `world_type` = schemanaam), opnieuw opgebouwd door
  `FlywayMigrator.rebuildCrossWorldTypeViews`. Presence en kicken werken daardoor al over alle
  schema's heen.
- Het beheerpaneel van Central leest en bewerkt saves vast in `main.`:
  `central-common/src/main/resources/sql/central/admin/save_*.sql`, `account_characters.sql`,
  `accounts_page.sql`, plus `SaveViewService.kt` / `SaveEditService.kt`.
- Realm van een world: `public.worlds.realm_id` → `public.realms`. De game laadt zijn realm bij
  het starten (`RealmConfigLoader`/`RealmConfigService`).

## Ontwerp

- Nieuwe kolom **`realms.save_prefix TEXT NULL`** (Central-migratie **V35**), met een CHECK op
  `^[a-z][a-z0-9_]{0,30}$` als hij niet NULL is, en UNIQUE.
  - NULL = de oude namen: schema = world-type-key (`main`). Realm 255 blijft NULL.
  - Een nieuwe realm krijgt bij het aanmaken in Central automatisch `realm<id>` (bijv.
    `realm2`). Niet te wijzigen via de API (anders raak je saves kwijt); wel tonen in het paneel.
- **Schemanaam van een save** = `save_prefix == null ? worldType.key : save_prefix + "_" +
  worldType.key`, bijv. `realm2_main`. Eén functie, op één plek per repo, met unit tests.
- De game-server bepaalt bij het opstarten zijn realm (via `worlds.realm_id` van zijn world-id),
  leest `save_prefix`, maakt de schema's voor zijn world types aan (`migrateWorldTypes` met de
  schemanamen) en gebruikt die schemanamen bij laden, opslaan en het wissen van online-markeringen.
  `accounts.active_world_type` blijft de world-type-key (het is een voorkeur, geen schemanaam).
- Central's `rebuildCrossWorldTypeViews` vindt de nieuwe schema's vanzelf; `progress_all.world_type`
  bevat dan de schemanaam (bijv. `realm2_main`). Controleer dat presence-checks en kicken over
  realms heen kloppen: één account mag maar op één world tegelijk online zijn (zoals nu).

## Worker A: Central (repo `Ub3rOn-Central-Server`)

1. `central-common/src/main/resources/db/migration/V35__realm_save_prefix.sql`: kolom, CHECK,
   UNIQUE. Bestaande realms blijven NULL.
2. Realm aanmaken (`RealmAdminService.kt`): na de insert `save_prefix = 'realm' || realm_id`
   zetten (in dezelfde transactie). Updaten raakt `save_prefix` niet. DTO's: `savePrefix` in de
   uitvoer, niet in de invoer.
3. Een helper voor de schemanaam (zelfde regel als hierboven) en `SaveViewService` /
   `SaveEditService` / de admin-SQL (`save_*.sql`, `account_characters.sql`, `accounts_page.sql`)
   laten werken op het schema van een gekozen realm in plaats van vast `main`. Routes krijgen een
   query-parameter `realmId` (default: de realm met `save_prefix IS NULL` en de laagste id, d.w.z.
   255). Schemanamen nooit uit gebruikersinvoer in SQL plakken: alleen uit de realms-tabel, en
   gevalideerd tegen de regex.
4. Paneel (`openrune-central-admin-web`): in de save-weergave van een karakter een realm-keuze
   (alleen realms waarvoor het schema bestaat); op het Realms-tabblad `savePrefix` tonen
   (read-only).
5. Tests met `AdminTestDb`: V35; nieuwe realm krijgt `realm<id>`; save lezen en bewerken in een
   tweede realm-schema raakt `main` niet; ongeldige `realmId` → 404.
6. `gradlew :central-app:test` (JAVA_HOME = JDK 21) en `npm run build` in het paneel slagen.

Niet doen: niets in andere repo's; bestaande migraties niet wijzigen; niet committen of deployen.

## Worker B: game-server (repo `open-dodian`)

1. Een kleine service (bijv. in `api/realm-config` of `api/db`) die bij het opstarten de realm van
   deze world opzoekt (`worlds.realm_id` → `realms.save_prefix`) en de schemanaam per world type
   geeft. Als de kolom `save_prefix` nog niet bestaat (Central nog niet bijgewerkt), behandel dat
   als NULL en log een waarschuwing.
2. Gebruik die schemanaam in `AccountLoaderService`, `AccountSavingService`, het wissen van
   online-markeringen in `RealmConfigService`, en in `GameDatabase.migrateWorldTypeSchemas` (let
   op de volgorde: de realm moet bekend zijn vóór die migratie; verplaats of splits dat zo nodig).
3. Zoek met grep naar andere plekken die `worldType.key` als schema gebruiken of `main.` in SQL
   hebben, en zet die ook om. `accounts.active_world_type` blijft de key.
4. Tests (AGENTS.md: alles wat items verplaatst): de schemanaamregel; met de bestaande
   test-database-opzet in `api/account/src/test` (zie `AccountSaveCoherenceTest`,
   `SaveVersionTest`): een save in realm A (`main`) en een save van hetzelfde karakter in realm B
   (`realm2_main`) zijn onafhankelijk: items, XP en positie lekken niet over.
5. Compileer en test de geraakte modules (`gradlew :api:account:test :api:realm-config:test
   :api:db:test` of wat er bestaat). Spotless (`spotlessCheck`) op de geraakte modules; bestanden
   in deze checkout zijn CRLF.

Niet doen: niets in `Ub3rOn-Central-Server`; `.data/gamevals` niet aanraken; geen cache-build;
server niet starten; niet committen. Er werkt mogelijk een andere sessie in deze checkout
(docs/agent-tasks TD4/TD5): raak hun bestanden niet aan.

## Klaar als

- [ ] Central: tests en paneel-build groen, V35 aanwezig.
- [ ] Game: geraakte modules compileren, tests groen (inclusief de nieuwe), Spotless schoon.
- [ ] Na uitrol: realm 255 laadt nog steeds de bestaande karakters uit `main`.

## Test (door de hoofdchat)

1. In het paneel een realm "Speed test" aanmaken (bijv. XP-rate 50x); `savePrefix` is `realm<id>`.
2. World 255 tijdelijk aan die realm koppelen, game-server herstarten: inloggen geeft een vers
   karakter (Tutorial/spawn van die realm), schema `realm<id>_main` bestaat.
3. World 255 terug naar realm 255, herstarten: inloggen geeft weer het main-karakter met de oude
   stats en inventaris.
4. In het paneel per realm de save van het karakter bekijken.
