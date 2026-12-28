# TD16: rollen toewijzen via het forum (game én Discord)

**Model:** Sonnet (twee workers: A, B) · **Status:** 🧪 gebouwd en in `main` (Central en
dodian-forum); lokaal getest, stap 4 en het terugzetten van een bijnaam nog niet. Bouwt voort op TD4/TD5 ([forumregistratie](TD4-TD5-forumregistratie.md)).

## Doel

Rollen worden op één plek toegewezen: de usergroepen van het phpBB-forum. Wie de beheerder op het
forum in een groep zet, krijgt daarmee vanzelf:

- de bijbehorende rang in Central, en dus in de game (mod of admin);
- de bijbehorende rollen in de Discord-server.

Haalt de beheerder iemand uit de groep, dan verdwijnen de rang en de rollen ook overal. Zo lopen
forum, game en Discord niet uit de pas: geen oud-mod die in Discord nog mod is.

Een forumgroep mag ook alleen Discord-rollen geven zonder game-rang (bijvoorbeeld "Donateur" of
"Beta-tester").

## Wat er al is

- **Forumaccount = game-account.** Elk account dat via het forum is gemaakt heeft in Central
  `accounts.forum_user_id` (TD4/TD5, `V36__forum_registration.sql`).
- **Getekende API tussen forum en Central.** `RegistrationGuard` (HMAC-SHA256 met
  `X-Gamelink-Timestamp/Nonce/Signature`, rate limits, optioneel IP-filter) beschermt
  `/api/registration/*`. De extensie `dodian/gamelink` heeft er al een client voor
  (`service/central_client.php`, `service/request_signer.php`).
- **Discord-bot in Central** (`central-app/.../discord/`, JDA, intent `GUILD_MEMBERS`). Hij
  koppelt een game-account aan een Discord-gebruiker met een code in de game; de koppeling staat
  in `accounts.discord_id` (`V25__discord_link.sql`). Een wijziging van `discord_id` geeft een
  `pg_notify` (`account_discord_id_events`, afgehandeld in `AccountDiscordIdNotifyHandler`).
  `DiscordGuildMembers` hoort het als iemand de server binnenkomt of verlaat. Rollen geven doet de
  bot nog niet.
- **Rangen in Central.** `accounts.rights` is een komma-lijst met tokens: `MOD`, `ADMINISTRATOR`,
  `OWNER` en niet-rangtokens zoals `DEV`. `AdminRank` (PLAYER, MOD, ADMIN, OWNER) en
  `rightsColumnFor(rank, current)` bouwen die kolom opnieuw op en laten `DEV` staan. Het
  adminpaneel van Central zet rangen nu met de hand (`account_update_rights.sql`).
- **De game leest de rang bij het inloggen** (LOGIN_OK stuurt `rights`). Een rang die tijdens
  het spelen verandert, merkt de game pas bij de volgende login.
- **phpBB-events voor groepen** (`includes/functions_user.php`): `core.group_add_user_after`,
  `core.group_delete_user_after`, `core.user_set_group_attributes` (goedkeuren, promoveren,
  degraderen, standaardgroep), `core.user_set_default_group`, `core.delete_group_after` en
  `core.delete_user_after`. Leden met `user_pending = 1` in `user_group` zijn nog niet
  goedgekeurd en tellen niet mee.

## Besluiten

Door de gebruiker (26 december):

- De bron van de waarheid is het forum. Central en Discord volgen.
- De beheerder koppelt in het ACP per forumgroep een game-rang en nul of meer Discord-rollen.
- De Discord-koppeling blijft zoals hij is (code in de game). Er komt geen Discord-login op het
  forum.
- De sync beheert alleen de Discord-rollen die in de koppeling staan. Andere rollen blijven
  ongemoeid.
- Er komt een knop "Alles opnieuw synchroniseren" in het ACP.
- In het adminpaneel van Central kun je de rang van een forumaccount alleen nog bekijken.

Door de hoofdchat (de gebruiker kan ze nog omgooien):

- **Het forum rekent, Central voert uit.** De koppeling (groep → rang en rollen) staat alleen in
  het forum. Per lid stuurt het forum het eindresultaat: de rang, de Discord-rollen die hij moet
  hebben, en de lijst met alle rollen die de koppeling beheert. Central hoeft de forumgroepen dus
  niet te kennen.
- **Het forum geeft hoogstens ADMIN.** `OWNER` geeft toegang tot het adminpaneel van Central en
  blijft daarom alleen in Central te zetten. De sync haalt `OWNER` ook nooit weg, net als `DEV`.
  Zo kan een overgenomen forumbeheerder niet de baas van Central worden.
- **Alleen forumaccounts.** De sync raakt alleen accounts met een `forum_user_id`. Oude accounts
  zonder forumkoppeling blijven met de hand beheerd in het adminpaneel.
- **Degradatie werkt meteen.** Gaat de rang van een speler omlaag terwijl hij online is, dan wordt
  hij uit de game gezet, zodat hij bij de volgende login de lagere rang krijgt. Een promotie gaat
  pas in bij de volgende login (geen kick).
- **Hoogste rang wint.** Zit iemand in meerdere groepen, dan geldt de hoogste game-rang, en krijgt
  hij de Discord-rollen van al die groepen samen.

## API-contract (A bouwt, B gebruikt)

Alle routes vallen onder de bestaande `RegistrationGuard` (zelfde secret, ondertekening, rate
limits en https-eis). Antwoorden zijn JSON. Fouten: `{"error": "...", "code": "..."}`.

### `GET /api/registration/discord/roles`

De rollen van de Discord-server, voor de keuzelijst in het ACP.

```json
{"available": true, "roles": [
  {"id": "123456789012345678", "name": "Moderator", "assignable": true},
  {"id": "234567890123456789", "name": "Server Booster", "assignable": false}
]}
```

- Gesorteerd van hoog naar laag zoals in Discord. Zonder `@everyone`.
- `assignable` is `false` voor rollen die de bot niet mag geven: hoger dan of gelijk aan de
  hoogste rol van de bot, of beheerd door een integratie (`isManaged`).
- Discord-ID's zijn strings (64-bit getallen passen niet in een PHP- of JSON-int).
- Staat de bot uit of is de server niet bereikbaar: `{"available": false, "roles": []}` met
  status 200.

### `POST /api/registration/accounts/by-forum/{forumUserId}/roles`

```json
{"rank": "MOD", "discordRoles": ["123456789012345678"],
 "managedDiscordRoles": ["123456789012345678", "345678901234567890"]}
```

- `rank`: `NONE`, `MOD` of `ADMIN`. Iets anders (ook `OWNER`) geeft 400 `invalid_rank`.
- `discordRoles` moet een deelverzameling zijn van `managedDiscordRoles`, anders 400
  `invalid_roles`. Elk ID is een string van cijfers.
- Onbekende `forumUserId`: 404 `unknown_account`.
- Central zet `accounts.rights` met `rightsColumnFor`, maar laat `OWNER` en `DEV` altijd staan.
  Is de nieuwe rang lager dan de oude en is de speler online, dan volgt een kick (zie Worker A).
- Central bewaart de gewenste rollen (`discordRoles` en `managedDiscordRoles`) bij het account,
  zodat hij ze later nog kan zetten (koppeling of binnenkomst in Discord, zie hieronder).
- Antwoord 200:

  ```json
  {"rank": "MOD", "discord": "applied"}
  ```

  `discord` is `applied` (rollen bijgewerkt), `not_linked` (geen `discord_id`; wordt gezet zodra
  hij koppelt), `not_in_guild` (gekoppeld, maar niet in de server; wordt gezet bij binnenkomst),
  `bot_offline` (bot uit; wordt gezet bij de volgende start) of `failed` (Discord weigerde, bijv.
  rol te hoog; staat in de log van Central).
- Het verzoek is idempotent: twee keer hetzelfde sturen verandert niets.

### `POST /api/registration/roles/batch`

Voor "Alles opnieuw synchroniseren".

```json
{"managedDiscordRoles": ["..."],
 "accounts": [{"forumUserId": 85, "rank": "NONE", "discordRoles": []}]}
```

- Hoogstens 100 accounts per verzoek; meer geeft 400 `batch_too_large`. Het forum stuurt in
  pagina's.
- Per account dezelfde regels als hierboven. Onbekende forum-ID's worden overgeslagen.
- Antwoord: `{"updated": 12, "unknown": [99], "discordQueued": 10}`.
- De Discord-wijzigingen gaan op een wachtrij en hoeven niet klaar te zijn voor het antwoord;
  mislukte wijzigingen staan in de log van Central (bouwplan, 26 december).

## Worker A: Central (repo `Ub3rOn-Central-Server`)

1. **Migratie `V37__forum_roles.sql`**: kolommen bij `accounts` (of een eigen tabel
   `account_discord_roles`, keuze van A) voor de gewenste Discord-rollen en de beheerde rollen,
   als tekst-arrays of JSON. Geen wijziging aan `rights`.
2. **Rollen-service** (`central-app/.../roles/`): zet de rang, bewaart de gewenste rollen, en
   vraagt de bot ze toe te passen. Pas `rightsColumnFor` aan of maak een variant die `OWNER`
   bewaart als de nieuwe rang van het forum komt.
3. **Bot: rollen toepassen.** Voor een lid in de server: huidige rollen min `managedDiscordRoles`,
   plus `discordRoles`, in één `modifyMemberRoles`-aanroep. Rollen die niet in
   `managedDiscordRoles` staan, blijven altijd. Wijzigingen lopen via een wachtrij, zodat de
   rate limits van Discord (JDA regelt die al per route) niet tot verlies leiden.
4. **Later toepassen.** Pas de bewaarde rollen toe wanneer:
   - `discord_id` verandert (`AccountDiscordIdNotifyHandler`); bij ontkoppelen (leeg) worden de
     beheerde rollen bij de oude Discord-gebruiker weggehaald;
   - iemand de server binnenkomt (`onGuildMemberJoin`);
   - de bot start (alle accounts met bewaarde rollen, via de wachtrij).
5. **Kick bij degradatie.** Gebruik het bestaande kick-pad: `ServerKickPacket` naar
   `broadcaster.worldsForAccount(accountId)`, zoals `PunishmentKickNotifyHandler` doet. Dat pakket
   heeft geen eigen tekst; dat is goed genoeg.
6. **Routes** uit het API-contract in `registration/http/`.
7. **Adminpaneel:** voor een account met `forum_user_id` wordt de rang alleen getoond, met de
   tekst "Managed on the forum". `OWNER` blijft daar wel te zetten. Accounts zonder forumkoppeling
   werken zoals nu.
8. **Logging:** elke rangwijziging via het forum één regel in de log (account, oude en nieuwe
   rang). Geen secrets.
9. **README:** de bot heeft in Discord de permissie "Manage Roles" nodig, en zijn eigen rol moet
   boven alle rollen staan die hij moet geven.
10. **Tests** (JUnit, zoals `RegistrationServiceTest`): rangberekening met `OWNER`/`DEV`
    behouden; `invalid_rank` en `invalid_roles`; idempotentie; de rolberekening (huidig min
    beheerd plus gewenst) met rollen buiten de koppeling die blijven; batch-limiet.

## Worker B: phpBB-extensie (`../dodian-forum/ext/dodian/gamelink`)

1. **Migratie `add_group_roles.php`**: tabel `gamelink_group_roles` (`group_id` PK, `rank`
   `NONE|MOD|ADMIN`, `discord_roles` tekst met komma-gescheiden ID's). Afhankelijk van
   `add_hidden_realms`.
2. **ACP-pagina "Roles"** (nieuwe mode in `acp/main_module.php`, eigen template):
   - een rij per forumgroep (ook de speciale groepen zoals "Global moderators" en
     "Administrators", maar niet "Bots" en "Guests"): naam, keuzelijst game-rang, en vinkjes
     voor de Discord-rollen;
   - de Discord-rollen komen live van `GET /discord/roles`; rollen met `assignable: false` staan
     grijs en uitgevinkt, met de uitleg dat de bot die niet mag geven;
   - zonder bot (`available: false`) of zonder verbinding: de rangkeuze werkt, de rollen niet, met
     een melding;
   - opslaan bewaart de tabel en start daarna dezelfde volledige sync als de knop;
   - knop "Resynchronise everyone", met het resultaat (aantal bijgewerkt, onbekend, mislukt).
     Die stuurt in pagina's van 100 alle forumgebruikers behalve bots en de gastgebruiker, ook wie
     in geen enkele gekoppelde groep zit (die krijgt `NONE` en geen rollen). Zo worden ook
     vergeten degradaties rechtgezet.
3. **Service `role_sync.php`**: rekent voor één forumgebruiker uit welke rang (hoogste) en welke
   rollen (vereniging) hij krijgt, uit zijn goedgekeurde groepen (`user_pending = 0`).
   `managedDiscordRoles` = alle rollen die in de tabel voorkomen.
4. **Listener** (`event/listener.php`): na `core.group_add_user_after`,
   `core.group_delete_user_after`, `core.user_set_group_attributes`,
   `core.user_set_default_group` en `core.delete_group_after` de betrokken gebruikers syncen. Bij
   `core.delete_user_after` rang `NONE` en geen rollen sturen (het game-account blijft bestaan).
   Het forum weet zelf niet wie een game-account heeft (alleen Central kent `forum_user_id`): het
   stuurt voor elke betrokken gebruiker, en 404 `unknown_account` is geen fout.
5. **Storing:** is Central niet bereikbaar, dan mag de groepswijziging op het forum gewoon
   doorgaan. Zet de gebruiker in config `gamelink_roles_dirty` (komma-lijst) en sync die bij de
   volgende ACP-opslag, de knop, of via een phpBB-cron-taak (`cron/task/role_sync.php`, elke
   15 minuten). Toon in het ACP hoeveel er nog wachten.
6. **Taal** in `language/en/`, zoals de rest van de extensie.

## Klaar als

- `:central-app:test` slaagt met de nieuwe tests.
- In het ACP koppel je een groep aan MOD en een Discord-rol; een lid in die groep wordt bij de
  volgende login mod in de game en krijgt de rol in Discord.
- Uit de groep halen: de rol verdwijnt in Discord, en een online speler wordt uit de game gezet en
  is daarna geen mod meer.
- Een rol die niet in de koppeling staat, blijft na elke sync staan.
- `OWNER` en `DEV` blijven na elke sync staan.

## Test (door de hoofdchat)

Lokaal zoals bij TD4/TD5: test-phpBB, lokale Central, de client. Voor Discord een eigen
testserver met een testbot (token in de testconfig, nooit in git). Te testen:

1. Groep → MOD + rol: lid krijgt beide (rol meteen, rang bij login).
2. Lid uit de groep terwijl hij online is: kick, rol weg, geen mod meer.
3. Lid zonder Discord-koppeling: `not_linked`; daarna in de game koppelen → rol verschijnt.
4. Lid verlaat de Discord-server en komt terug: rol verschijnt weer.
5. Rol boven de bot: grijs in het ACP; via een handgemaakt verzoek wordt hij overgeslagen met een
   logregel en komt de rest wel aan (besluit 8).
6. Central uit tijdens een groepswijziging: forum werkt door, "1 waiting" in het ACP, sync na
   herstart.
7. Account met `OWNER`: na sync nog steeds `OWNER`.

## Open vragen voor de gebruiker

- Geen: de keuzes hierboven onder "Door de hoofdchat" kun je bij het nalezen omgooien.

## Besluiten tijdens de bouw (26 december, hoofdchat)

Deze gelden boven het bouwplan. Tussen haakjes: wat het kost als het besluit fout blijkt.

1. Het forum rekent alleen een 404 met code `unknown_account` als klaar. Elke andere fout zet de
   gebruiker op de wachtlijst (wat onnodige nieuwe pogingen).
2. Een owner houdt altijd `ADMINISTRATOR`, wat het forum ook stuurt; anders verliest hij zijn
   admin in de game (een owner is via het forum niet als gewone mod te tonen).
3. Een kick volgt alleen als de rang in de game daalt (`Rights`-niveau), niet bij een wijziging
   in het adminpaneel-niveau (geen bekend nadeel).
4. Bij herkoppelen (111 → 222) haalt de bot de beheerde rollen ook bij de oude gebruiker weg
   (geen).
5. `applied_discord_id` verandert pas na een gelukte toepassing; bij een storing blijft de oude
   staan, zodat die later nog wordt opgeruimd (soms één overbodige poging).
6. De Discord-code gooit geen fouten naar boven; een fout wordt "failed" en Central gaat door met
   de rest (geen).
7. Discord-werk loopt per Discord-gebruiker op één thread en leest steeds de actuele database.
   Zo kan een oude taak geen ingetrokken rol teruggeven, en krijgen twee game-accounts op één
   Discord-gebruiker samen de vereniging van hun rollen (iets meer databasewerk).
8. Een rol die de bot niet mag geven wordt overgeslagen (met een logregel); de rest komt wel aan
   (stille gedeeltelijke toepassing, wel gelogd).
9. Central houdt per account `strip_roles` bij: rollen die uit de koppeling verdwenen en nog
   weggehaald moeten worden. Alleen voor accounts met een Discord-koppeling (één extra kolom).
10. De wachtlijst van het forum staat in `config_text` (geen limiet van 255 tekens) (geen).
11. Rollen die bij het opslaan uit de koppeling verdwijnen, stuurt het forum mee als beheerd tot
    een volledige sync zonder fouten slaagt (ze blijven iets langer "beheerd").
12. Een volledige sync die faalt, zet een vlag; de cron-taak probeert het elke 15 minuten opnieuw
    (één snelle mislukte poging per cron-run zolang Central plat ligt).
13. De controle op een echt testforum zit in de live test van de hoofdchat, omdat daar
    testgeheimen voor nodig zijn (fouten in de groepsevents komen pas daar boven).
14. Bij een groepswijziging of het verwijderen van leden: na de eerste mislukte aanroep, bij meer
    dan 10 leden, of na 15 seconden gaat de rest naar de wachtlijst (grote wijzigingen kunnen tot
    15 minuten later doorkomen).
15. Na het koppelen van een nieuw account synct het forum meteen, zodat rollen op standaardgroepen
    direct aankomen (één extra aanroep per registratie).
16. Een mislukte Discord-wijziging probeert Central opnieuw na 1, 5, 15 en 60 minuten, daarna elk
    uur. `set` wacht 2 seconden op Discord. Zonder de permissie "Manage Roles" is alles "failed"
    en wordt het elk uur opnieuw geprobeerd.

Bewust gelaten (kleine randgevallen, herstellen bij de volgende sync of zijn zichtbaar): een owner
die in het adminpaneel lager wordt gezet, houdt die rang tot de volgende forum-sync; na een
herverbinding van de bot volgt geen volledige herhaling tot de volgende start; een rol die in
Discord is verwijderd, blijft in de koppeling staan; een opgeslagen rol die de bot niet mag geven,
staat in het ACP uitgevinkt maar blijft gekoppeld; een paar zeer smalle races bij herkoppelen
tijdens een lopende taak.

## Aanvulling: bijnamen gelijk aan de gamenaam (26 december)

**Waarom:** op Discord moet je zien wie wie is in de game. Het forum is de plek voor namen (forumnaam
= gamenaam), dus de bot neemt de naam over, net als de rollen.

**Wat de gebruiker ziet:** een lid dat zijn game-account aan Discord koppelde, krijgt op de
Discord-server als bijnaam zijn gamenaam. Verandert hij zelf zijn bijnaam, dan zet de bot hem binnen
een paar seconden terug. Ontkoppelt hij, dan verdwijnt de bijnaam weer.

**Regels**

- Alleen accounts die de forumsync al kent (met een rij in `account_discord_roles`), net als de
  rollen. Leden zonder koppeling en hun bijnamen blijven onaangeroerd.
- De naam is de `display_name` van het character van het account (bij meerdere characters: het
  laagste character-id). Zijn er meerdere accounts aan één Discord-gebruiker gekoppeld, dan telt het
  account met de hoogste rang (`Rights.fromRightsColumn`), bij gelijke rang het laagste account-id.
- Wanneer: in dezelfde taak per Discord-gebruiker als de rollen, dus bij koppelen, elke rollensync,
  de start van de bot en iemand die op de server komt; daarnaast bij een wijziging van de gamenaam
  (`character_display_name_events`) en wanneer iemand zijn bijnaam op Discord verandert.
- Ontkoppelen of verhuizen naar een andere Discord-gebruiker: de bot haalt de bijnaam bij de oude
  gebruiker alleen weg als die nog gelijk is aan de gamenaam van dat account (hoofdletters negeren).
  Een bijnaam die iemand anders instelde blijft staan.
- Is de bijnaam al goed, dan doet de bot niets (geen extra Discord-aanroep, geen eindeloze lus door
  zijn eigen wijziging).
- Overslaan met een logregel, zonder dat de rollen daardoor mislukken: de servereigenaar, leden met
  een rol boven de bot, en wanneer de bot "Manage Nicknames" niet heeft. Een overgeslagen of
  mislukte bijnaam maakt de taak niet `failed` (geen herhaling elk uur).
- Discord-permissie voor de bot: naast "Manage Roles" ook "Manage Nicknames".
- Alleen Central verandert; het forum niet.

**Test (bij de live test):** koppelen → bijnaam gezet; zelf bijnaam veranderen → teruggezet;
gamenaam veranderen in het adminpaneel → bijnaam volgt; ontkoppelen → bijnaam weg; servereigenaar
→ overgeslagen met logregel.

**Kleine keuzes bij de bouw:** een account zonder character telt niet mee voor de naam, ook niet
als het de hoogste rang heeft. Wordt de gamenaam gewijzigd terwijl het account tegelijk naar een
andere Discord-gebruiker verhuist, dan houdt de oude gebruiker zijn oude bijnaam. Om de melding van
een zelf gewijzigde bijnaam te krijgen houdt de bot alle leden in zijn geheugen
(`MemberCachePolicy.ALL`).

## Live test (26 december, lokaal met de testbot)

Geslaagd: 1 (groep → MOD en Discord-rol Moderator), 2 (uit de groep → NONE, rol weg, kick),
3 (eerst niet gekoppeld, na koppelen komt de rol), 5 (Owner/Administrator grijs, handgemaakt
verzoek → overgeslagen met logregel), 6 (Central uit → wachtrij, sync na herstart), 7 (OWNER blijft).
Bijnamen: servereigenaar overgeslagen met logregel; een wijziging van de gamenaam en een zelf
gewijzigde bijnaam starten allebei de taak.

Niet getest, omdat alleen het eigenaarsaccount beschikbaar was: 4 (server verlaten en terugkomen)
en een bijnaam die echt verandert of wordt teruggezet. Koppelen ging voor de test direct in de
database; koppelen via het forum (OAuth2) is een vervolgtaak.
