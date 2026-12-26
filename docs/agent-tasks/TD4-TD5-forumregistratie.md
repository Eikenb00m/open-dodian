# TD4 + TD5: accounts beheren via het phpBB-forum

**Model:** Sonnet (twee workers: A, B) · **Status:** 📄 uitgewerkt. A kan starten (Central is
schoon); de test met de client wacht op TD3 (forum) en het tunneldomein.

## Doel

Het forum (phpBB 3.3) draait op een gewone webhost: PHP en MySQL, geen Docker, geen eigen
processen, geen toegang tot het netwerk thuis. Daar doet een speler alles wat met zijn account te
maken heeft:

- een account maken (en de e-mail bevestigen);
- het wachtwoord wijzigen, ook via "wachtwoord vergeten";
- het e-mailadres wijzigen;
- de highscores bekijken (deel 2, onderaan: elke skill, totaal level en een skillerlijst).

Daarna logt hij met dezelfde naam en hetzelfde wachtwoord in de game in. Een onbekende naam in de
game geeft een melding met de link naar het forum, en Central maakt dan niet meer zelf een
account aan. Central blijft de enige plek die bij het inloggen wachtwoorden controleert: de game
werkt door als het forum of de webhost plat ligt.

## Wat er al is

- **Login loopt via Central** (`../Ub3rOn-Central-Server`). `SessionService.login`
  (`central-app/.../session/SessionService.kt:87-96`) maakt een onbekende naam bij de eerste login
  meteen aan met het opgegeven wachtwoord (`AccountRepository.insertIfAbsent`).
- **`realms.require_registration`** bestaat (migratie V01, standaard 1, op realm 255 nu 0) en staat
  in het beheerpaneel (`RealmAdminService`), maar niets bij het inloggen leest hem.
  `sql/central/world/find_for_auth.sql` haalt alleen `dev_mode` uit de realm op; `HelloHandler`
  zet die op `WorldConnection.realmDevMode`. Daar komt `requireRegistration` bij.
- **Namen:** `AccountNameAuthPolicy` (central-common) kent de regels: `canonicalize`,
  `collisionKey`, `validateCanonical` (max 12 tekens, geen "mod" of misleidende stukken, geen
  scheldwoorden) en `policyScriptLines` voor de melding.
- **Wachtwoorden:** `CompositePasswordHasher` (bcrypt standaard, cost 12) met
  `AccountRepository.updatePasswordHash`. `verify` kent `$2…` (bcrypt) en `$argon2…`, maar
  controleert argon2 altijd als argon2i (`Argon2Factory.create()`, argon2-jvm 2.12), zodat een
  argon2id-hash uit PHP nu nooit klopt. Dat lost Worker A op.
- **E-mail:** `accounts.email` bestaat al (V03) en is nu leeg.
- **Melding in de game:** `LOGIN_FAIL_WORLD_ACCESS` (12) met drie regels tekst wordt in de
  gameserver al getoond als `LoginResponse.DisallowedByScript`
  (`OpenRuneCentralWorldLink.mapLoginFail`, codes 12-15). De gameserver hoeft dus niet te
  veranderen. Na een goedgekeurde login maakt hij zelf de lokale save aan
  (`ConnectionHandler.kt:150`, `loadOrCreate`), en `Realm.requireRegistration` wordt daar wel
  geladen (`RealmConfigLoader.kt:41`) maar nergens gebruikt. Zo laten: Central beslist.
- **HTTP in Central:** Ktor op poort 8080 in de container (8070 op de host). Publieke routes in
  `central-app/.../http/CentralHttpRoutes.kt`, admin-routes in `admin/http/` met
  `AdminRoutes.kt`. `http.trustProxy` staat aan; `request.origin.scheme` geeft dan het schema van
  de bezoeker (zie `AdminHttpSupport.setSessionCookie`). Audit via `AdminAuditRepository`. Tests
  met embedded Postgres: `AdminTestDb.kt`.
- **Bereikbaarheid nu:** Central (10.0.0.46) is alleen in het LAN te bereiken, zonder https.
- **Migraties:** de laatste is `V35__realm_save_prefix.sql` (TD15). Deze taak
  gebruikt **V36**.

## Besluiten

- **Het forum roept een API van Central aan** (push). Central leest de forumdatabase niet en
  vraagt het forum niets: de webhost hoeft alleen uitgaande https-aanvragen te kunnen doen (PHP
  cURL, poort 443).
- **Central wordt van buitenaf bereikbaar, maar alleen `/api/registration`**, via https op poort
  443 met een eigen (sub)domein. Hoe dat op de Unraid-server komt, is open vraag 1. Het
  beheerpaneel en `/api/admin` blijven alleen in het LAN.
- **Een wachtwoord verlaat de webhost nooit.** De extensie maakt op de webhost zelf een hash van
  het nieuwe wachtwoord met PHP `password_hash` (argon2id, of bcrypt `$2y$` als argon2id op de
  host ontbreekt) en stuurt alleen die hash. Central slaat de hash ongewijzigd op in
  `accounts.password_hash` en controleert er bij het inloggen mee. Wie het verkeer onderschept,
  krijgt hooguit een trage hash, waarmee je niet kunt inloggen. Let op: Cloudflare ontsleutelt het
  verkeer in de tunnel, dus Cloudflare zou de hash ook kunnen zien. Daarom zit er nooit een
  wachtwoord in.
- **Elke aanvraag is ondertekend** met HMAC-SHA256 en een gedeeld geheim, met een tijdstempel
  en een eenmalige nonce (zie "Beveiliging"). Het geheim zelf gaat nooit over de lijn. Een
  onderschepte aanvraag is dus niet te wijzigen en niet opnieuw af te spelen.
- **Central komt via een Cloudflare Tunnel naar buiten** (gekozen 26 december), en de tunnel
  stuurt alleen `/api/registration/*` door. Daarnaast weigert Central die routes als ze niet
  via https binnenkwamen (`request.origin.scheme`), behalve met `registration.allowHttp: true`
  voor lokaal testen.
- **Central maakt van een forumhash geen nieuwe hash.** `maybeScheduleDevPasswordRehash` en
  `shouldUpgrade` slaan accounts met een `forum_user_id` over, zodat de opgeslagen hash altijd
  die van het forum is.
- **Grens van deze taak:** bij het inloggen in de game gaat het wachtwoord van de client naar de
  gameserver (RSA-versleuteld door het OSRS-protocol) en van de gameserver over de world-link naar
  Central. Dat blijft binnen het LAN en verandert hier niet. Gaat de world-link ooit over internet,
  dan is dat een aparte taak.
- **Central eerst, dan het forum.** Bij registreren, wachtwoord wijzigen en e-mail wijzigen roept
  het forum Central aan voordat phpBB de wijziging opslaat. Weigert Central of is Central niet
  bereikbaar, dan krijgt de gebruiker een fout en verandert er op het forum ook niets. Zo lopen
  forum en game nooit uit de pas, en hoeft het forum nooit een wachtwoord te bewaren om het later
  opnieuw te proberen.
- **Status per account:** nieuwe kolom `accounts.registration_state`:
  - `NULL`: account van voor de registratie (zoals `claudetest`). Blijft gewoon inloggen.
  - `pending`: aangemaakt via het forum, e-mail nog niet bevestigd. Inloggen geweigerd.
  - `active`: mag inloggen.
- **Koppeling:** nieuwe kolom `accounts.forum_user_id` (uniek, mag leeg). Het forum stuurt die na
  het aanmaken van de forumgebruiker.
- **Weesaccounts:** een `pending`-account zonder `forum_user_id` dat ouder is dan 24 uur, is een
  registratie die halverwege misging. Central ruimt die op (bij het starten en daarna elk uur), en
  de naam is dan weer vrij.
- **Eén naam overal** (besloten 26 december): forumnaam = inlognaam in de game = display name.
  - De gameserver geeft een nieuw character als display name de inlognaam met een hoofdletter
    per woord (`AccountLoadResponseHook.toDisplayName`, als `auto_assign_display_names` aan staat;
    op realm 255 staat hij aan en dat blijft zo). De forumnaam krijgt precies diezelfde vorm:
    Central geeft bij `check-name` en `POST /accounts` een `displayName` terug, en het forum slaat
    de gebruiker onder die naam op.
  - Wijkt de ingevulde naam alleen in hoofdletters af ("jeroen g"), dan neemt het forum stil
    `displayName` over ("Jeroen G"). Haalt het opschonen er tekens uit ("jeroen_g!" → "Jeroeng",
    want `_` en `!` verdwijnen zonder spatie) of verandert het spaties, dan weigert het forum de naam en stelt `displayName` voor.
  - Naamwijziging op het forum mag niet (phpBB-recht "Can change username" uit voor alle
    groepen, ook beheerders in het ACP: de extensie weigert een gewijzigde naam).
  - Het beheerpaneel van Central mag de display name van een account met `forum_user_id` niet
    wijzigen (409 "Display name follows the forum name."). Een nieuwe naam is een nieuw account.
- **Bans en locks** blijven in het beheerpaneel van Central. Het forum synchroniseert die niet
  (later, als het nodig is).
- **Een wachtwoord dat in het beheerpaneel van Central wordt gezet**, gaat niet terug naar het
  forum: de webhost is van buitenaf niet aan te roepen. Staff zet een wachtwoord daarom in het
  ACP van het forum; het paneel blijft voor noodgevallen.
- **Bestaande accounts** (`registration_state` `NULL`) worden niet aan een forumaccount
  gekoppeld en kunnen er ook geen claimen (besloten 26 december). Na de overstap naar de schone
  database zijn dat alleen test- en staffaccounts (`claudetest`, `claudetest2`); die blijven
  gewoon inloggen. Spelers krijgen hun account alleen via het forum.
- **E-mailactivatie staat aan** (besloten 26 december): phpBB "Account activation" op "By user
  (email verification)". Een account is pas in de game te gebruiken na het bevestigen van de
  e-mail.
- **De extensie krijgt een eigen repo** `dodian-forum` (besloten 26 december), lokaal in
  `../dodian-forum`. De hoofdchat maakt de repo aan; Worker B schrijft alleen in die map.

## API-contract (A bouwt, B gebruikt)

Alle routes onder `/api/registration`, alleen JSON, alleen via https, elke aanvraag ondertekend
(zie "Beveiliging"). Een ontbrekende of foute handtekening: 401. Fouten als
`{ "error": "...", "code": "..." }`.

| Methode en pad | Body | Antwoord |
|---|---|---|
| `POST /check-name` | `{ username }` | 200 `{ ok: true, canonical, displayName }` of 200 `{ ok: false, code, message, displayName? }` |
| `POST /accounts` | `{ username, passwordHash, email }` | 201 `{ accountId, canonical, displayName }`; 409 `name_taken`; 400 `invalid_name` / `invalid_hash` / `invalid_email` |
| `POST /accounts/{accountId}/link` | `{ forumUserId }` | 204; 404; 409 als het account of de forumgebruiker al gekoppeld is |
| `POST /accounts/by-forum/{forumUserId}/activate` | - | 204 (ook als het al `active` was); 404 |
| `POST /accounts/by-forum/{forumUserId}/password` | `{ passwordHash }` | 204; 404; 400 `invalid_hash` |
| `POST /accounts/by-forum/{forumUserId}/email` | `{ email }` | 204; 404; 400 `invalid_email` |
| `DELETE /accounts/{accountId}` | - | 204, alleen als het account nog `pending` is en geen `forum_user_id` heeft (terugdraaien als phpBB faalt); anders 409 |

- `code` bij `check-name` en `invalid_name`: `empty`, `too_long`, `contains_mod`, `deceptive`,
  `profanity`, `illegal_characters`, `taken`. `message` is de Engelse tekst uit
  `policyScriptLines` (de regels achter elkaar), zodat het forum hem kan tonen.
- `taken` geldt ook voor een `collisionKey` die al bestaat ("Jeroen 1" tegen "jeroen1").
- `displayName` is `canonical` met een hoofdletter aan het begin van elk woord, precies zoals
  `toDisplayName` in de gameserver (`AccountLoadResponseHook.kt`). Extra `code` `cleaned`: de
  naam is geldig, maar het opschonen haalt er tekens uit of verandert spaties; dan staat het
  voorstel in `displayName`. `POST /accounts` slaat `displayName` op als `account_name`.
- `passwordHash` wordt alleen geaccepteerd als het een van deze vormen is, anders 400
  `invalid_hash`:
  - argon2id uit PHP: `$argon2id$v=19$m=<geheugen>,t=<tijd>,p=<threads>$<salt>$<hash>`, met
    m tussen 19456 en 262144 KiB, t tussen 2 en 10 en p tussen 1 en 4 (te zwak geweigerd, te
    zwaar ook, want Central rekent hem bij elke login na);
  - bcrypt uit PHP: `$2y$<cost>$...` met cost tussen 10 en 14.
  Een `$argon2i$`-, `$H$`- of andere hash wordt geweigerd.
- Wachtwoord: 5-20 tekens, zoals in OSRS. Dat controleert phpBB ("Password length"); Central
  ziet het wachtwoord niet en kan het niet controleren.
- `POST /accounts` maakt het account aan met `registration_state = 'pending'` en dezelfde
  standaardrechten als de login nu (`insertIfAbsent`), en schrijft een regel in het logboek
  (`registration.create`, actor "forum").
- Activeren, wachtwoord, e-mail, koppelen en terugdraaien komen ook in het logboek
  (`registration.activate`, `registration.password`, `registration.email`, `registration.link`,
  `registration.rollback`), zonder de hash.
- Na een wachtwoordwijziging worden de bestaande sessies van dat account niet beëindigd.
- Alle aanroepen zijn veilig om te herhalen (een tweede `activate`, `password` of `email` met
  dezelfde waarde geeft gewoon 204), omdat een webhost een aanvraag na een timeout kan herhalen.

### Afspraken uit de gebouwde extensie (26 december, bindend voor Worker A)

De extensie in `../dodian-forum/ext/dodian/gamelink` is gebouwd. Central moet hierop aansluiten:

- **HMAC-sleutel:** de bytes van het geheim zoals het is ingevoerd (UTF-8), niet hex- of
  base64-gedecodeerd.
- **Testvector** (`../dodian-forum/tools/signature_check.php`, ook met Python nagerekend): geheim
  `test-secret-0123456789abcdef`, `POST`, pad `/api/registration/check-name`, tijdstempel
  `1750000000`, nonce `000102030405060708090a0b0c0d0e0f`, body `{"username":"Jeroen G"}`.
  SHA-256 van de body: `51e535375269d5feeabbbceca01dae96a020ca296cab4a3f29178c771aa20848`.
  Handtekening: `31c188e8312a82a09555275fdf4145461648b448155cbc1829f432df13e46e07`. Neem deze
  vector als test op.
- **"Bestaat niet" is een JSON-404** met `code` (bijvoorbeeld `{"error":"Account not found",
  "code":"not_found"}`) op alle `/accounts/by-forum/...`-routes. De extensie behandelt een kale
  404 (zonder JSON) als een storing, niet als "niet gekoppeld", zodat een verkeerd ingestelde
  URL geen gebruikers vrijlaat.
- **`/api/highscores/player/{name}`:** `skills` begint met `overall` (rang, totaal level en
  totaal XP), daarna de skills in volgorde.
- **De Central-URL is een origin** (`https://host`, zonder pad), dus `/api/...` staat direct
  onder de root van de tunnel.
- `POST /accounts` geeft `displayName` terug, en het forum slaat de gebruiker onder die naam op.

### Beveiliging

- **Handtekening.** Elke aanvraag heeft drie headers:
  - `X-Gamelink-Timestamp`: Unix-tijd in seconden;
  - `X-Gamelink-Nonce`: 16 willekeurige bytes, hex (PHP `random_bytes`);
  - `X-Gamelink-Signature`: hex HMAC-SHA256 met het gedeelde geheim over
    `METHODE + "\n" + pad + "\n" + timestamp + "\n" + nonce + "\n" + hex SHA-256 van de body`
    (pad zonder host, met de `/api/registration`-prefix; lege body = SHA-256 van niets).
  Central weigert (401) bij een tijdstempel die meer dan 300 seconden afwijkt, een nonce die hij
  in de laatste 10 minuten al zag (in geheugen bijhouden is genoeg: na een herstart beschermt de
  tijdstempel), of een handtekening die niet klopt (`constantTimeEquals`). De body wordt pas
  gelezen als JSON nadat de handtekening klopt.
- **Het geheim**: 32 willekeurige bytes. Central heeft het echte geheim nodig om te controleren,
  dus het staat in `central-config.yaml` als `registration.secret`, met een `@ConfigAlias` voor
  een omgevingsvariabele, zoals de andere instellingen in `CentralConfig.kt`. Het komt nooit in
  een log of in de foutmelding bij het starten. Leeg = de hele `/api/registration` geeft 404
  (staat uit). Op het forum staat het in de phpBB-config (`config_text`), alleen in te stellen in
  het ACP en niet terug te lezen.
- Alleen https (zie Besluiten). Over http: 403 `https_required`.
- De antwoorden van Central bevatten nooit een hash.
- Optioneel `registration.allowedIps`: lijst met IP-adressen van de webhost. Leeg = elk adres.
  Een gedeelde webhost kan van uitgaand IP wisselen, dus standaard leeg.
- Rate limits: alle aanvragen komen van één webhost, dus een limiet per IP-adres zou gewone
  registraties blokkeren. Daarom:
  - mislukte handtekeningen: na 10 foute binnen een minuut van één IP-adres weigert Central dat
    adres 15 minuten (429). Achter de tunnel is dat het adres uit `CF-Connecting-IP`, alleen als
    `http.trustProxy` aan staat;
  - totaal: 120 aanvragen per minuut, 30 `POST /accounts` per uur. Daarboven 429.
  - Spam bij registratie houdt phpBB zelf tegen (CAPTCHA/Q&A, e-mailactivatie).
- De Cloudflare Tunnel stuurt alleen `/api/registration/*` en `/api/highscores/*` (deel 2) door
  naar `dodian-central:8080`; al het andere geeft daar 404. Dat staat in de README van Central
  (zie de hoofdchat).

### Login met registratie aan

In `SessionService.login`, als `account == null`:

- `requireRegistration` uit: zoals nu (meteen aanmaken).
- `requireRegistration` aan: niet aanmaken. Antwoord `LOGIN_FAIL_WORLD_ACCESS` met de regels
  `"No account exists with that name."`, `"Create one on the forum first:"` en de forum-URL uit
  `registration.forumUrl` in `central-config.yaml`.

Als het account bestaat en `registration_state = 'pending'`: na een goed wachtwoord
`LOGIN_FAIL_WORLD_ACCESS` met `"Your account is not activated yet."`,
`"Check your e-mail and activate your"` en `"forum account, then try again."`. Bij een fout
wachtwoord gewoon `LOGIN_FAIL_INVALID`, zodat niemand zo kan nagaan welke namen in afwachting zijn.

**De gameserver moet hetzelfde doen** (gevonden bij de lokale test op 26 december). De game
maakt een onbekende naam zelf aan (`AccountManager.loadOrCreate`) voordat hij Central vraagt,
waardoor Central het account al vindt. Met `RealmConfig.requireRegistration` aan laadt
`ConnectionHandler` daarom alleen bestaande accounts (`AccountManager.load`), en een onbekende naam
krijgt in `AccountLoadResponseHook` dezelfde drie regels, met de link uit `links.register` in
`game.yml`. Die moet bij de uitrol op de forum-URL staan.

## Worker A: Central (repo `Ub3rOn-Central-Server`)

Begin pas als `git status` in Central schoon is (TD14 en TD15 zijn gecommit). Zo niet, stop dan
en meld het.

1. `central-common/src/main/resources/db/migration/V36__forum_registration.sql`:
   `ALTER TABLE accounts ADD COLUMN IF NOT EXISTS registration_state TEXT` (check:
   `NULL`, `pending` of `active`), `forum_user_id INTEGER` met een unieke index waar het niet leeg
   is. Idempotent.
2. `find_for_auth.sql` + `WorldAuthRow` + `HelloHandler` + `WorldConnection`:
   `requireRegistration` erbij, naast `realmDevMode`.
3. `SessionService.login`: de regels uit "Login met registratie aan". De melding als constante
   regels; de forum-URL uit de config.
4. `CentralConfig.kt`: blok `registration` met `secret`, `forumUrl`, `allowHttp`
   (standaard false), `allowedIps` en de rate limits. Zorg dat `secret` net als de andere
   geheimen wordt weggelaten waar de config gelogd of getoond wordt.
4a. `CompositePasswordHasher` (central-common): `verify` kiest het argon2-type uit het voorvoegsel
   (`$argon2id$` → `Argon2Types.ARGON2id`, `$argon2i$` → `ARGON2i`). Nu gebruikt hij altijd
   `Argon2Factory.create()` (argon2i), waardoor een argon2id-hash van PHP nooit klopt. Voeg een
   functie toe die controleert of een hash een toegestane forumhash is (de regels uit het
   API-contract). Test met vaste hashes die met PHP `password_hash` zijn gemaakt (argon2id en
   `$2y$`); zet de PHP-opdracht waarmee ze gemaakt zijn als commentaar bij de test.
4b. `SessionService.maybeScheduleDevPasswordRehash`: niets doen voor een account met
   `forum_user_id`.
5. `registration/RegistrationService.kt` (JDBC zoals `AccountAdminService`, SQL in
   `central-common/src/main/resources/sql/central/registration/`) en
   `registration/http/RegistrationRoutes.kt`; inhaken waar de Ktor-routes worden opgezet, alleen
   als `secret` gezet is. De handtekening controleren in één Ktor-plugin of -intercept voor alle
   routes, vóór het lezen van de JSON. E-mail: eenvoudige controle (één `@`, max 254 tekens), opslaan in
   `accounts.email`.
5a. `AccountAdminService` (wijzigen van de display name): 409 "Display name follows the forum
   name." voor een account met `forum_user_id`. Test erbij.
6. Het opruimen van weesaccounts (24 uur), bij het starten en elk uur, met een regel in het
   logboek per verwijderd account.
7. Tests met de embedded Postgres van `AdminTestDb`:
   - V36 draait twee keer zonder fout.
   - `check-name`: elke `code` (ook `cleaned`), plus een `collisionKey`-botsing; `displayName`
     van "jeroen g" is "Jeroen G", gelijk aan wat `toDisplayName` in de gameserver maakt.
   - `POST /accounts` → login met goed wachtwoord geweigerd (pending) → `link` → `activate` →
     login slaagt. Login met fout wachtwoord op een pending account geeft `LOGIN_FAIL_INVALID`.
   - Wachtwoord wijzigen met een PHP-hash: het oude wachtwoord werkt niet meer, het nieuwe wel.
     Twee keer hetzelfde verzoek geeft twee keer 204.
   - Een argon2id-hash en een `$2y$`-hash uit PHP: inloggen met het juiste wachtwoord lukt.
     `$argon2i$`, `$H$`, te zwakke en te zware parameters: 400 `invalid_hash`.
   - Handtekening: klopt → 200; één byte anders in de body, het pad of de tijdstempel → 401;
     tijdstempel 301 seconden oud → 401; dezelfde nonce twee keer → de tweede 401.
   - Een forumaccount in een realm met `dev_mode` aan: de hash blijft na het inloggen gelijk.
   - E-mail wijzigen komt in `accounts.email`; een ongeldig adres geeft 400.
   - `requireRegistration` aan: onbekende naam geeft code 12 met de drie regels, en er staat
     geen account in de tabel. Uit: het oude gedrag.
   - Een account met `registration_state` `NULL` blijft inloggen als registratie aan staat.
   - Zonder handtekening of met een fout geheim: 401; na 10 foute pogingen 429. Met leeg
     `secret`: 404.
   - Over http zonder `allowHttp`: 403. Met `allowedIps` gezet: een ander adres krijgt 403.
   - Twee keer tegelijk `POST /accounts` met dezelfde naam: één 201, één 409.
   - `DELETE` werkt alleen op een niet-gekoppeld pending account.
   - Opruimen: een ongekoppeld pending account van 25 uur oud verdwijnt, een van 23 uur blijft.
   - De hash en het geheim staan nergens in het logboek, de logs of een antwoord.
8. Werk de README van Central bij: het configblok, en dat alleen `/api/registration/*` via https
   naar buiten mag. Draai `gradlew :central-app:test`.

Niet doen: niets in `openrune-central-admin-web/`, geen bestaande migraties wijzigen, niet
committen, niet deployen, niets aan de server, router of DNS veranderen, `realms` op de server
niet aanpassen.

## Worker B: phpBB-extensie (nieuwe map `../dodian-forum/ext/dodian/gamelink`)

phpBB 3.3. De extensie moet werken op een gewone webhost: PHP 7.4 tot en met 8.3, alleen de
extensies die phpBB zelf al nodig heeft plus cURL, geen Composer-pakketten, geen shell-aanroepen,
geen achtergrondprocessen. Installeren is de map uploaden (FTP) en in het ACP aanzetten.

Controleer elke eventnaam hieronder in de officiële lijst voor 3.3
(<https://area51.phpbb.com/docs/dev/3.3.x/extensions/events_list.html>) en neem bij een
afwijking de juiste; zet dat in je samenvatting. Het principe blijft: Central aanroepen in een
event **voordat** phpBB opslaat, en bij een fout de foutmelding toevoegen zodat phpBB niets
opslaat.

1. Opzet: `composer.json` (alleen de metadata die phpBB vraagt), `ext.php` (weigert aanzetten
   zonder cURL), `config/services.yml`, `event/listener.php`, `service/central_client.php`
   (cURL, https verplicht, certificaat controleren, timeout 5 seconden, elke aanvraag ondertekend
   zoals in "Beveiliging"; `hash_hmac`, `hash_equals`, `random_bytes`) en taalbestanden
   `language/en/common.php` (Engels).
   Daarnaast `service/password_hasher.php`: `password_hash($wachtwoord, PASSWORD_ARGON2ID,
   ['memory_cost' => 65536, 'time_cost' => 4, 'threads' => 1])` als `PASSWORD_ARGON2ID`
   bestaat, anders `PASSWORD_BCRYPT` met cost 12. Het wachtwoord gaat nooit naar
   `central_client`, een log of een foutmelding: alleen de hash.
2. Instellingen in het ACP (een eigen module): Central-URL (moet met `https://` beginnen) en het
   geheim. Het geheim wordt niet teruggetoond. Het ACP toont welke hash de host maakt (argon2id
   of bcrypt). Een knop "Test connection" die `check-name` met
   een vaste naam aanroept en het resultaat toont.
3. Registratie (`ucp_register`):
   - Bij het controleren van het formulier (`core.ucp_register_data_after`): `check-name`
     aanroepen; bij `ok: false` de `message` als fout tonen (bij `cleaned` met het voorstel
     `displayName`). Bij `ok: true` de gebruikersnaam vervangen door `displayName`. Is Central niet bereikbaar, dan de
     fout "Registration is temporarily unavailable, please try again later."
   - Vlak voor het aanmaken (`core.ucp_register_user_row_after`): `POST /accounts` met de naam,
     de hash van het wachtwoord en het e-mailadres uit het formulier. Bij een fout de registratie stoppen met
     die fout.
   - Na het aanmaken (`core.ucp_register_register_after` of het event dat de nieuwe `user_id`
     heeft): `link`. Mislukt het aanmaken in phpBB na een geslaagde `POST /accounts`, dan
     `DELETE /accounts/{accountId}`.
   - De extensie weigert aan te zetten als "Account activation" niet op e-mailbevestiging staat,
     en toont dat in het ACP. Een beheerder die een gebruiker handmatig activeert, loopt via
     stap 4.
4. Activatie: bij het activeren van de gebruiker door e-mail of door een beheerder
   (`core.user_active_flip_after`, alleen bij activeren) `activate` aanroepen. Mislukt dat, dan
   een melding in het phpBB-foutenlog; de gebruiker kan het opnieuw proberen met de "Resend
   activation"-link, of een beheerder activeert opnieuw.
5. Wachtwoord wijzigen, op elke plek waar dat kan, steeds vóór het opslaan:
   - UCP "Edit account settings" (`core.ucp_profile_reg_details_validate`);
   - "Wachtwoord vergeten": de reset-controller van 3.3 (`phpbb\ucp\controller\reset_password`,
     het event vlak voor het bijwerken van het wachtwoord);
   - ACP, beheerder zet een wachtwoord (`core.acp_users_overview_modify_data` of het event dat
     het nieuwe wachtwoord vóór het opslaan heeft).
   Steeds: hash maken met `password_hasher`, `password` aanroepen, en bij een fout van Central de
   fout tonen en niet opslaan.
6. E-mail wijzigen: in de UCP en het ACP, op dezelfde manier (`email` aanroepen vóór het
   opslaan). Een e-mailwijziging die phpBB eerst laat bevestigen, stuurt pas na de bevestiging.
7. Een forumgebruiker zonder koppeling (bijvoorbeeld de beheerder die phpBB installeerde, of een
   account van voor de extensie): de extensie slaat de aanroepen over en logt één keer een
   waarschuwing. Ze blokkeert die gebruikers niet.
8. `README.md` in de map: uploaden en aanzetten, de instellingen in het ACP, en deze
   phpBB-instellingen:
   - Username length 1-12, "Alphanumeric and spacers"; recht "Can change username" uit voor
     alle groepen.
   - Password length 5-20.
   - Account activation "By user (email verification)" (verplicht).
   - Een naamwijziging in het ACP weigert de extensie voor gekoppelde gebruikers.
   - Een anti-spammodule aan (Q&A of reCAPTCHA).

Niet doen: niets in `Ub3rOn-Central-Server` of `open-dodian`, phpBB-kernbestanden niet
aanpassen, niet committen, niets op een server of webhost installeren.

## Deel 2: highscores op het forum (T42)

Toegevoegd 26 december. Dezelfde workers bouwen dit erbij: A in Central, B in de extensie.

### Wat de gebruiker wil

- Een ranglijst per skill, plus een ranglijst "Overall" op totaal level.
- Een aparte ranglijst voor **skillers**: characters met combat level 3, die geen combat
  trainen.
- **Per realm een eigen lijst** (toegevoegd 26 december): elke realm heeft sinds TD15 eigen
  saves, dus ook eigen highscores. Bovenaan de pagina kies je de realm.
- Een spelerspagina met al zijn skills, en twee spelers naast elkaar. Daar verwijst
  `::highscores [naam] [naam2]` naar (T32: `?player1=naam&player2=naam`).

### Wat er al is

- De stats staan in de database van Central: tabel `stats` in elk save-schema (`main` en de andere
  spelmodi), kolommen `character_id`, `stat_id`, `base_level`, `fine_xp` (XP × 10) en
  `updated_at`. `FlywayMigrator.rebuildCrossWorldTypeViews` maakt de view `public.stats_all` met
  een kolom `world_type`. De naam staat in `account_characters.display_name`, het account in
  `account_characters.account_id`.
- Realms (TD15): `public.realms` met `realm_id`, `name` en `save_prefix`. Het save-schema van een
  realm is `SaveSchema.of(save_prefix, "main").name`: `main` voor realm 255 ("Dodian Alpha",
  prefix NULL), `realm2_main` voor realm 2 ("Speed test"). In `stats_all.world_type` staat die
  schemanaam.
- De gameserver schrijft de stats bij elke save (periodiek en bij uitloggen). De highscores lopen
  dus hooguit een save-interval achter; dat is goed genoeg.
- Stat-id's (`.data/gamevals/stat.rscm`): 0 attack, 1 defence, 2 strength, 3 hitpoints,
  4 ranged, 5 prayer, 6 magic, 7 cooking, 8 woodcutting, 9 fletching, 10 fishing, 11 firemaking,
  12 crafting, 13 smithing, 14 mining, 15 herblore, 16 agility, 17 thieving, 18 slayer,
  19 farming, 20 runecrafting, 21 hunter, 22 construction, 23 sailing. 24 (`unreleased`) telt
  niet mee.

### Besluiten

- **Per realm, alleen de hoofdmodus.** Een realm-lijst leest alleen het schema
  `SaveSchema.of(save_prefix, "main").name` van die realm (gelijk vergelijken met
  `stats_all.world_type`, geen patroon). Andere modi (leagues, ironman) krijgen later eigen
  lijsten als dat nodig is. Een character staat dus alleen in de lijst van de realm waar hij
  speelt; dezelfde naam kan in twee realms staan, met verschillende stats.
- **Welke realms:** elke realm met minstens één character in zijn lijst, gesorteerd op
  `realm_id`, met de standaardrealm (`highscores.defaultRealm`, standaard 255) voorop. Een
  lege of nieuwe realm verschijnt pas als er iemand in staat. De naam is `realms.name`.
- **Skills:** de 24 skills hierboven (0-23), sailing inbegrepen (besloten 26 december, ook al is
  sailing in de game nog op slot), in de volgorde van de OSRS-highscores. De lijst staat in de
  config van Central (`highscores.skills`).
- **Overall:** gerangschikt op totaal level (som van `base_level`), dan op totaal XP, dan op het
  character dat het eerst is aangemaakt (`account_characters.created_at`).
- **Per skill:** gerangschikt op XP, dan op `created_at`. Alleen characters met meer XP dan het
  begin (hitpoints: meer dan 1154 XP, de rest: meer dan 0) staan in de lijst van die skill.
- **Skiller:** combat level 3, dus `base_level` 1 voor attack, strength, defence, ranged, magic
  en prayer, en 10 voor hitpoints. Wie één van die zeven omhoog krijgt, valt uit de skillerlijst
  (en staat gewoon nog in de normale lijsten). De skillerlijst heeft een Overall en een lijst per
  niet-combatskill; de zeven combatskills hebben geen skillerlijst. Een skiller staat ook in de
  normale lijsten.
- **Wie er niet in staat:** accounts met een ban of lock die nu geldt, en accounts met de rechten
  uit `highscores.excludeRights` (standaard `ADMINISTRATOR` en `OWNER`). Moderators staan er wel
  in (besloten 26 december). Characters zonder display name ook niet.
- **Central berekent de lijsten één keer per minuut** in het geheugen (de `main`-stats van alle
  realms in één query, daarna per realm gesplitst) en beantwoordt aanvragen uit die momentopname. Bij een paar duizend characters is dat
  klein; er komt geen aparte tabel.
- **Publiek en zonder handtekening:** highscores zijn openbaar. De routes onder
  `/api/highscores` zijn alleen-lezen, geven geen account-id's of andere gegevens dan naam, rang,
  level en XP, en hebben `Cache-Control: public, max-age=60`. De tunnel stuurt ook
  `/api/highscores/*` door.
- **Het forum haalt de lijsten op de server op** (PHP), niet in de browser, en bewaart ze 60
  seconden in de cache van phpBB. Valt Central weg, dan toont de pagina de laatste lijst met de
  tijd van ophalen erbij, en bezoekers belasten Central niet.

### API-contract

Alle routes onder `/api/highscores`, `GET`, JSON. `mode` is `normal` (standaard) of `skiller`.
`realm` is een `realm_id` (standaard `highscores.defaultRealm`). Een onbekende skill, mode of
realm, of een realm zonder lijst: 404 met `code` (`unknown_skill`, `unknown_mode`,
`unknown_realm`). Een combatskill met `mode=skiller`: 404.

| Pad | Query | Antwoord |
|---|---|---|
| `/realms` | - | `[{ id, name, default }]` in de volgorde uit "Besluiten" |
| `/skills` | - | `[{ id, key, name }]` in volgorde, beginnend met `{ id: -1, key: "overall", name: "Overall" }` |
| `/table/{skill}` | `realm`, `mode`, `page` (vanaf 1), `size` (max 50, standaard 25) | `{ realm, skill, mode, page, size, total, generatedAt, rows: [{ rank, name, level, xp }] }` |
| `/table/{skill}/rank` | `realm`, `mode`, `name` | `{ rank, page }` of 404: de pagina waarop een speler staat |
| `/player/{name}` | `realm`, `mode` | `{ realm, name, mode, skiller, generatedAt, skills: [{ key, rank, level, xp }] }`; rank `null` als hij niet in die lijst staat; 404 als het character niet bestaat of niet getoond wordt |

- `{skill}` is de `key` (`overall`, `attack`, ...). `xp` is hele XP (`fine_xp / 10`), Overall
  geeft totaal XP.
- `name` wordt opgezocht zoals bij inloggen: zonder verschil in hoofdletters en met
  `AccountNameAuthPolicy.collisionKey`, zodat "jeroen_g" uit `::highscores` "Jeroen G" vindt.
- Rate limit per IP-adres (`CF-Connecting-IP`): 120 aanvragen per minuut, daarboven 429. Het
  forum komt hier ruim onder door zijn cache.

### Worker A erbij (Central)

1. `highscores/HighscoreService.kt`: de momentopname per minuut (bij het starten meteen één),
   met de regels uit "Besluiten". SQL in `central-common/src/main/resources/sql/central/
   highscores/`. Config-blok `highscores` in `CentralConfig.kt` (`enabled`, `skills`,
   `excludeRights`, `refreshSeconds`, `defaultRealm`). Het schema per realm komt uit
   `SaveSchema.of`; zelf geen schemanamen bouwen.
2. `highscores/http/HighscoreRoutes.kt` met het contract hierboven, ingehaakt naast de andere
   publieke routes (`CentralHttpRoutes.kt`).
3. Tests met de embedded Postgres (characters en stats direct in een `main`-schema zetten):
   - Overall: volgorde op totaal level, gelijkspel op XP, daarna `created_at`.
   - Per skill: volgorde op XP; een character met 0 XP staat er niet in; hitpoints met 1154 XP
     ook niet.
   - Skiller: een character met alles op 1 en hitpoints 10 staat in de skillerlijst; na attack
     level 2 niet meer, maar wel in de normale lijst. `mode=skiller` voor attack geeft 404.
   - Realms: een character in `realm2_main` staat in de lijst van realm 2 en niet in die van
     255, en andersom. `/realms` geeft 255 eerst met `default: true`, en geen realm zonder
     characters. `realm=999`: 404 `unknown_realm`. Zonder `realm`: de lijst van 255.
   - Uitgesloten: gebande en gelockte accounts, rechten uit `excludeRights`, geen display name,
     een ander schema dan `<realm>_main`/`main` (bijv. `realm2_2_main` of een leagues-schema),
     stat 24. Een `MOD`-account staat er wel in; sailing heeft een
     eigen lijst.
   - Paginering (`page`, `size`, `total`) en `/rank` geven de juiste pagina.
   - `/player/jeroen_g` vindt "Jeroen G"; een onbekende naam 404.
   - Geen account-id of e-mail in een antwoord.
   - Na een wijziging in de stats en een nieuwe momentopname kloppen de lijsten.

### Worker B erbij (extensie)

1. Een pagina `/app.php/highscores` (phpBB-controller, `config/routing.yml`), met een link in de
   navigatiebalk van het forum.
2. Bovenaan een keuze voor de realm (uit `/realms`; alleen tonen als er meer dan één is) en
   Normal / Skiller. De realm gaat als `?realm=<id>` mee in elke link van de pagina (skills,
   pagina's, zoeken, spelers); zonder `realm` de standaardrealm. De titel noemt de realm
   ("Highscores - Speed test"). In het ACP ("Game link", blok "Highscores per realm") kan de
   beheerder per realm "Hide" aanvinken (config `gamelink_hidden_realms`, besloten 26 december);
   een verborgen realm staat niet in de keuze en `?realm=<id>` valt dan terug op de standaard of
   de eerste zichtbare realm. Alleen het forum verbergt hem; Centrals API blijft hem tonen.
   Daarnaast links de skills (Overall eerst; in skillermodus zonder de
   combatskills), in het midden de tabel met rang, naam, level en XP (XP met
   duizendtalscheiding), onderaan pagina's.
3. Een zoekveld "Search player": naar de pagina waar die speler staat (`/rank`), met zijn rij
   gemarkeerd.
4. `?player1=naam` toont de spelerspagina (alle skills met rang, level en XP). `?player1=a&player2=b`
   toont beide naast elkaar, met per skill de hoogste vetgedrukt. Underscores in de naam worden
   spaties. Beide spelers komen uit dezelfde realm. Het profiel van een forumgebruiker krijgt
   een link naar zijn spelerspagina in de standaardrealm.
5. Ophalen via `central_client` (zonder handtekening voor deze routes), resultaat 60 seconden in
   de phpBB-cache. Bij een fout de laatste lijst uit de cache, met "Last updated <tijd>"; zonder
   cache de melding "Highscores are temporarily unavailable."
6. Templates in de stijl van de standaard phpBB-stijl (prosilver), Engels, zonder eigen
   JavaScript-bibliotheken.
7. Skill-iconen van de OSRS Wiki
   ([Category:Skill_icons](https://oldschool.runescape.wiki/w/Category:Skill_icons), gekozen
   door de gebruiker): de kleine "`<Skill> icon.png`"-varianten, de iconen van de officiële
   highscores. Bestanden: `Attack icon.png`, `Defence icon.png`, `Strength icon.png`,
   `Hitpoints icon.png`, `Ranged icon.png`, `Prayer icon.png`, `Magic icon.png`,
   `Cooking icon.png`, `Woodcutting icon.png`, `Fletching icon.png`, `Fishing icon.png`,
   `Firemaking icon.png`, `Crafting icon.png`, `Smithing icon.png`, `Mining icon.png`,
   `Herblore icon.png`, `Agility icon.png`, `Thieving icon.png`, `Slayer icon.png`,
   `Farming icon.png`, `Runecraft icon.png`, `Hunter icon.png`, `Construction icon.png`.
   Sailing heeft alleen `Sailing.png` (geen "icon"-variant); gebruik die, verkleind naar dezelfde
   hoogte als de andere. Overall: `Stats icon.png` als die op de wiki bestaat, anders geen icoon.
   - Eén keer downloaden via `https://oldschool.runescape.wiki/images/<naam met _ voor spaties>`
     (bijvoorbeeld `Attack_icon.png`), met een eigen User-Agent zoals de wiki vraagt (geen
     generieke "curl"), en opslaan in de extensie onder
     `styles/all/theme/images/skills/<key>.png` (`attack.png`, ..., `sailing.png`,
     `overall.png`). De pagina laadt ze nooit rechtstreeks van de wiki.
   - Bron in de README van de extensie: iconen van de OSRS Wiki, © Jagex.
   - Elk icoon in de lijst met skills, in de kop van de tabel en op de spelerspagina, met de
     naam van de skill als `alt`.

### Test erbij (hoofdchat)

1. Met twee testcharacters: XP verdienen in de game, uitloggen, binnen twee minuten staat de
   nieuwe XP op het forum.
2. Een nieuw character dat alleen niet-combatskills traint, staat in de skillerlijst; na één
   attack-level niet meer.
3. `::highscores` en `::highscores naam naam2` in de game openen de goede pagina (T32: zet de
   URL in `links.highscores` van `game.yml`). De opdracht zet er `realm=<id>` bij, de realm van
   de world waarop je speelt; op een world van realm 2 opent hij dus de lijst van realm 2. (De
   linkopdrachten van T32 lezen `links` nog nergens uit; wie ze bouwt, neemt dit mee.)
4. Een staffaccount (`claudetest`, eigenaar) staat er niet in; een gebande speler ook niet.
5. Op een world van realm 2 XP verdienen: de speler staat in de lijst van realm 2, niet in die
   van realm 255.

## Hoofdchat daarna

- Vóór Worker B: de repo `dodian-forum` aanmaken (lokaal `../dodian-forum`, `git init`; een
  remote op GitHub pas na akkoord van de gebruiker).
- Reviewen, Central bouwen en testen, committen.
- Met de gebruiker: Central via https naar buiten brengen voor alleen `/api/registration`
  (open vraag 1), en testen dat `/api/admin` en `/` van buitenaf 404 geven.
- Met de gebruiker: phpBB op de webhost installeren (TD3) en de extensie uploaden.
- Uitrollen na akkoord van de gebruiker: Central-jar, `registration.secret` en
  `registration.forumUrl` in `central-config.yaml`, hetzelfde geheim in het ACP van phpBB. Het
  geheim maakt de gebruiker zelf aan en voert het zelf in; het komt niet in de chat of in git.
- Pas na de test hieronder `require_registration` van realm 255 op 1 zetten (beheerpaneel) en de
  gameserver herstarten.
- `docs/dodian-roadmap.md` (4.7, 5 en de realmtabel) en `BUGS_TODO.md` (TD4, TD5) bijwerken.

## Klaar als

- [ ] `gradlew :central-app:test` groen, met de nieuwe tests (ook die van de highscores).
- [ ] De highscorespagina werkt op het forum, ook als Central even weg is (laatste lijst).
- [ ] De extensie zet zich aan in phpBB 3.3 op PHP 7.4 en op PHP 8.3 zonder fouten of
      waarschuwingen in het foutenlog.
- [ ] Na uitrol: Flyway meldt V36 toegepast, en "Test connection" in het ACP slaagt vanaf de
      webhost.

## Test (door de hoofdchat, met de client en het forum op de webhost)

1. Registratie aan, onbekende naam: de game toont de drie regels met de forumlink.
2. Op het forum registreren met e-mailactivatie; in de game inloggen voordat de e-mail bevestigd
   is: "Your account is not activated yet". Na activatie: inloggen lukt, nieuw character.
3. Een naam die de game weigert ("Mod Jeroen", 13 tekens, een bestaande naam met andere
   spaties) geeft een fout in het forumformulier, en er wordt niets aangemaakt.
4. Wachtwoord wijzigen in de UCP: het oude werkt niet meer in de game, het nieuwe wel. Hetzelfde
   via "wachtwoord vergeten" en via het ACP.
5. E-mail wijzigen op het forum: het nieuwe adres staat in het beheerpaneel van Central.
6. Central stoppen: registreren en wachtwoord wijzigen geven een nette fout, er staat geen half
   forumaccount, en het oude wachtwoord werkt nog op het forum én in de game.
7. Van buitenaf: `/api/admin` en het beheerpaneel zijn niet bereikbaar; `/api/registration` over
   http geeft geen antwoord of 403; een aanvraag zonder handtekening geeft 401.
8. In de opgeslagen hash van een nieuw account staat `$argon2id$` (of `$2y$`), en nergens in de
   logs van Central of de webhost staat een wachtwoord.
9. Registreren als "jeroen g": het forum toont "Jeroen G", en in de game heet het character
   ook "Jeroen G" (boven het hoofd, in de vriendenlijst van een ander). "jeroen_g!" wordt
   geweigerd met het voorstel "Jeroeng" (`_` wordt geen spatie).
10. In het beheerpaneel de display name van dat account wijzigen: geweigerd.
11. `claudetest` (account van voor de registratie) kan nog inloggen.

## Open vragen voor de gebruiker

1. Welk (sub)domein krijgt de tunnel naar Central? (Cloudflare Tunnel is gekozen; het domein
   is pas bij de uitrol nodig.)
