# TD14: nieuws en polls beheren in Central

**Model:** Sonnet (drie workers: A, B, C) · **Status:** ✅ klaar (26 december 2026, uitgerold op 10.0.0.46)

## Doel

Staff beheert nieuws en polls in het beheerpaneel van Central (`http://10.0.0.46:8071/`) met het
eigen game-account, rang-checks en een regel in het logboek per wijziging. Het portaal
(`uber-osrs-portal`) doet dat niet meer en heeft daarna geen database meer nodig: het blijft het
lokale hulpmiddel voor TOML-bestanden in de checkout (drops, spawns, NPC-stats, gebieden, slayer,
branding).

## Wat er al is

- **De data:** schema `dodian` in `dodian_central` (Postgres 18, 10.0.0.46:5433), gemaakt door de
  portaalmigraties `uber-osrs-portal/server/migrations/001_polls.sql` en `002_news.sql` (met
  `{{schema}}` = `dodian`). Tabellen `news`, `polls`, `poll_questions`, `poll_options`,
  `poll_votes`, `poll_vote_answers`, views `poll_list` en `poll_results`, functie
  `cast_poll_vote(...)` en `NOTIFY`-triggers. Op de server staan testpost #1 en testpoll #1.
- **De game-server** (open-dodian) leest alleen: `content/other/welcome-news` (`NewsRepository`) en
  `content/other/poll-booth` (`PollRepository`, stemt via `dodian.cast_poll_vote`). Die code
  verandert niet; schema en kolommen blijven gelijk.
- **Het portaal** is de huidige beheerkant: `server/services/news.js`, `server/services/polls.js`,
  routes in `server/app.js` (`/api/news...`, `/api/polls...`), pagina's `web/src/pages/News.jsx` en
  `Polls.jsx`, tests `test/news.test.js` en `test/polls.test.js`. Dat is de bron voor gedrag en
  validatie.
- **Central-fork** `Ub3rOn-Central-Server` (branch `main`):
  - Admin-API in `central-app/src/main/kotlin/dev/or2/central/admin/` (services) en `admin/http/`
    (routes). Het voorbeeld om na te doen: `RealmAdminService.kt` + `realmRoutes` (CRUD met
    `AdminPolicy` en `AdminAuditRepository`), aangesloten in `AdminRoutes.kt` (`AdminRouteDeps`).
  - Rangen in `AdminRank.kt` (`PLAYER`, `MOD`, `ADMIN`, `OWNER`); rechten in `AdminPolicy.kt`.
  - Flyway-migraties in `central-common/src/main/resources/db/migration/` (laatste: `V33`).
  - Tests met embedded Postgres: `central-app/src/test/kotlin/dev/or2/central/admin/`
    (`AdminTestDb.kt`, `AdminMigrationTest.kt`, `*ServiceTest.kt`).
  - Paneel: `openrune-central-admin-web/` (React + TS, Vite), tabbladen in `src/admin/*Tab.tsx`,
    ingehaakt in `src/admin/AdminShell.tsx`, API-aanroepen in `src/adminApi.ts`. Engels.

## Besluiten

- Het schema blijft `dodian`, zodat de game-server niets hoeft te veranderen.
- Central wordt eigenaar van de DDL via Flyway-migratie **V34**. Die is idempotent (alles
  `IF NOT EXISTS` / `CREATE OR REPLACE`), zodat hij slaagt op de serverdatabase waar het schema
  al bestaat, en de testdata blijft staan. De tabel `dodian.portal_migrations` laat V34 met rust.
- Rechten: **MOD** mag nieuws en polls bekijken (met uitslagen), **ADMIN** en hoger mag maken,
  wijzigen, publiceren, openen/sluiten, verwijderen, stemmen wissen en een teststem uitbrengen.
- Elke schrijfactie komt in het logboek (`AdminAuditRepository`), met het id en de titel.
- De API volgt de portaal-API zo dicht mogelijk (zelfde JSON-velden in camelCase), onder
  `/api/admin`, zodat het paneel de portaalpagina's kan nadoen.

## API-contract (A bouwt, B gebruikt)

Alle routes onder `/api/admin`, met sessiecookie zoals de andere admin-routes. Fouten als
`{ "error": "..." }` met status 400 (validatie), 403 (rang), 404 (bestaat niet), 409 (conflict).

Nieuws:

| Methode en pad | Rang | Body | Antwoord |
|---|---|---|---|
| `GET /news` | MOD | - | `{ posts: NewsPost[], latest: NewsPost \| null }` |
| `GET /news/{id}` | MOD | - | `NewsPost` |
| `POST /news` | ADMIN | `{ title, body }` | 201, `NewsPost` (status `draft`) |
| `PUT /news/{id}` | ADMIN | `{ title, body }` | `NewsPost` |
| `POST /news/{id}/publish` | ADMIN | `{ publishedAt? }` (ISO; leeg = nu) | `NewsPost` |
| `POST /news/{id}/unpublish` | ADMIN | - | `NewsPost` |
| `DELETE /news/{id}` | ADMIN | - | `{ ok: true }` |

`NewsPost` = `{ id, title, body, status: "draft"|"published", publishedAt, createdAt, updatedAt }`
(tijden als ISO-8601). `latest` is de post die de game toont: de query uit `002_news.sql`.

Polls:

| Methode en pad | Rang | Body | Antwoord |
|---|---|---|---|
| `GET /polls` | MOD | - | `PollSummary[]` (zoals `polls.list()` in het portaal, met `effectiveStatus` en `votes`) |
| `GET /polls/{id}` | MOD | - | `PollDetail` met vragen, opties en stemmen per optie, plus `recentVotes` |
| `POST /polls` | ADMIN | `{ title, description, closesAt?, questions: [{ text, options: [text] }] }` | 201, `{ id }` |
| `PUT /polls/{id}` | ADMIN | zelfde body | `PollDetail`; vragen en opties alleen te wijzigen zolang er geen stemmen zijn (anders 409) |
| `POST /polls/{id}/status` | ADMIN | `{ status: "draft"\|"open"\|"closed" }` | `PollDetail` |
| `DELETE /polls/{id}` | ADMIN | - | `{ ok: true }` |
| `DELETE /polls/{id}/votes` | ADMIN | - | `{ removed: n }` |
| `POST /polls/{id}/test-vote` | ADMIN | `{ voterName, answers: [optionPosition per vraag] }` | `PollDetail` |

Exacte velden, statusovergangen en foutmeldingen: neem ze over uit `polls.js`, `news.js` en de
routes in `server/app.js` van het portaal. Limieten: max 4 vragen, max 15 opties, titel 1-80,
vraag 1-200, optie 1-80 tekens. Een teststem gaat via `dodian.cast_poll_vote(...)`.

## Worker A: Central-backend (repo `Ub3rOn-Central-Server`)

1. `central-common/src/main/resources/db/migration/V34__dodian_news_polls.sql`: begint met
   `CREATE SCHEMA IF NOT EXISTS dodian;`, daarna de inhoud van portaal-`001_polls.sql` en
   `002_news.sql` met `{{schema}}` vervangen door `dodian`. Niets weglaten.
2. `AdminPolicy.kt`: acties `ViewContent` (MOD) en `EditContent` (ADMIN), met tests in
   `AdminPolicyTest.kt`.
3. `admin/NewsAdminService.kt` en `admin/PollAdminService.kt` (JDBC zoals `RealmAdminService`),
   DTO's in `AdminDtos.kt` of naast de service, met audit bij elke schrijfactie.
4. `admin/http/ContentRoutes.kt` met `newsRoutes(deps)` en `pollRoutes(deps)`; aanhaken in
   `AdminRoutes.kt` en `AdminRouteDeps`.
5. Tests met `AdminTestDb`: V34 draait twee keer achter elkaar zonder fout (idempotent); nieuws
   maken/publiceren/`latest`/depubliceren; poll maken, openen, teststem, dubbele stem geweigerd,
   wijzigen met stemmen geeft 409, stemmen wissen; MOD krijgt 403 op schrijfacties.
6. Draai `gradlew :central-app:test` (en wat de repo verder nodig heeft om te compileren).

Niet doen: niets in `openrune-central-admin-web/`, niets in andere repo's, niet committen, niet
deployen, geen bestaande migraties wijzigen.

## Worker B: paneel (map `Ub3rOn-Central-Server/openrune-central-admin-web`)

1. `src/adminApi.ts`: functies en types voor het contract hierboven.
2. `src/admin/NewsTab.tsx` en `src/admin/PollsTab.tsx`, in de stijl van de bestaande tabbladen
   (`RealmsTab.tsx`, `ui.tsx`); functioneel gelijk aan portaal-`News.jsx` en `Polls.jsx`
   (lijst, bewerken, publiceren met datum, openen/sluiten, uitslagen per optie, recente stemmen,
   teststem, stemmen wissen, verwijderen met bevestiging). Engels.
3. Inhaken in `AdminShell.tsx`: tabbladen "News" en "Polls", zichtbaar vanaf MOD; knoppen voor
   schrijfacties alleen vanaf ADMIN (de API weigert het toch, maar verberg ze).
4. `npm run build` (en `npm run lint` als die bestaat) slaagt.

Niet doen: niets onder `central-app/` of `central-common/`, niet committen, niet deployen.

## Worker C: portaal loslaten (repo `uber-osrs-portal`)

Let op: in deze repo staan niet-gecommitte wijzigingen van de gebruiker (branding:
`server/app.js`, `server/repo/images.js`, `test/files.test.js`, `web/src/pages/Branding.jsx`,
`web/src/styles.css`) en een kleine wijziging van de hoofdchat in de "players online"-query. Laat
de branding-wijzigingen intact; werk eromheen.

1. Verwijder nieuws, polls en alles wat de database gebruikt: `server/services/news.js`,
   `server/services/polls.js`, de routes in `server/app.js`, `server/db.js`, `server/migrate.js`,
   `server/migrations/`, het `migrate`-script in `package.json`, de pagina's `News.jsx` en
   `Polls.jsx` met hun menu-items, `test/news.test.js`, `test/polls.test.js`, en de
   database-onderdelen van dashboard en statuspagina (open polls, spelers online, "Schema
   dodian"). Verwijder de `pg`-dependency als niets hem meer gebruikt.
2. De configuratie: `database`-blok en `PORTAL_DB_*` / `DATABASE_URL` weg uit `config.js`,
   `portal.config.example.json` (of hoe het voorbeeld heet) en de README. De Central-healthcheck
   blijft; zet de standaard-URL en de README op `http://10.0.0.46:8070`.
3. README: de tabel en "Why a separate app" bijwerken: nieuws en polls staan nu in het
   beheerpaneel van Central; het portaal bewerkt alleen bestanden in de checkout.
4. `npm test` en `npm run build` slagen.

Niet doen: geen branding-code wijzigen, `portal.config.json` (lokale config van de gebruiker) niet
aanraken, niet committen.

## Hoofdchat daarna

- Reviewen, alles bouwen en testen; per repo committen.
- KDoc in `NewsRepository.kt` en `PollRepository.kt` (open-dodian): "written by the Uber OSRS
  portal" wordt "managed in the Central admin panel".
- Uitrollen op 10.0.0.46 (nieuwe Central-jar en paneel-image), na akkoord van de gebruiker.
- `docs/dodian-roadmap.md` bijwerken.

## Klaar als

- [ ] `gradlew :central-app:test` groen, met de nieuwe tests.
- [ ] Paneel: `npm run build` groen.
- [ ] Portaal: `npm test` en `npm run build` groen, geen databasecode meer.
- [ ] Na uitrol: Flyway meldt V34 toegepast, de testpost en testpoll staan nog in het paneel.

## Test (door de hoofdchat)

1. In het paneel als eigenaar: nieuwe post maken en publiceren; binnen een minuut staat hij op het
   welkomstscherm van de game (de server ververst elke minuut).
2. Poll maken en openen; in de game is hij te zien bij de poll booth; stemmen; de stem verschijnt
   in het paneel.
3. Als moderator: nieuws en polls te zien, geen schrijfknoppen, en de API geeft 403.
4. Het logboek toont elke wijziging.
