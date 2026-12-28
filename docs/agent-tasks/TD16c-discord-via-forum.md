# TD16c - Discord koppelen alleen via het forum

Aanvulling op TD16 (rollen via het forum) en TD16b (bijnamen). Zit sinds
28 december 2026 in `main` van `Ub3rOn-Central-Server`, `dodian-forum` en open-dodian.

## Waarom

Het forum is de enige plek waar accounts en rollen beheerd worden. Discord koppelen hoort
daar ook: een speler koppelt op het forum, en rang, Discord-rollen en bijnaam volgen
vanzelf via de bestaande rollensync. Het koppelen in het spel (`::discordlink` met de
DM-knoppen van de bot) verdwijnt.

## Wat de speler ziet

Op het forum, in het gebruikerspaneel (UCP), een tab **Discord**:

- Niet gekoppeld: uitleg in een zin en de knop **Koppel Discord**. De knop stuurt naar
  Discord, de speler keurt goed, en komt terug op de tab met "Gekoppeld aan <naam>".
- Gekoppeld: "Gekoppeld aan <Discord-naam>" en de knop **Ontkoppelen** (met bevestiging).
- Is dat Discord-account al aan een ander account gekoppeld: foutmelding "Dit
  Discord-account is al aan een ander account gekoppeld." Er verandert niets.
- Annuleert de speler bij Discord, of gaat er iets mis: melding op de tab, er verandert
  niets.
- Staat Discord-koppelen uit in het ACP (geen Client ID of secret): de tab zegt dat
  koppelen nog niet beschikbaar is.

Na koppelen krijgt de speler binnen enkele seconden de rollen van zijn forumgroepen en
zijn gamenaam als bijnaam (als de bot dat mag). Na ontkoppelen haalt de bot de beheerde
rollen weg en zet de bijnaam terug, zoals TD16b al doet.

## Regels

1. **Een Discord-account hoort bij hooguit een account.** Een tweede koppeling geeft de
   foutmelding hierboven. Een account heeft hooguit een Discord-account; opnieuw koppelen
   met een ander Discord-account vervangt het oude (het oude verliest rollen en bijnaam).
2. Alleen een geactiveerd forumaccount met een gekoppeld game-account kan koppelen.
3. Het forum vraagt Discord alleen de scope `identify`. Geen e-mail, geen guilds, geen
   `guilds.join`: wie nog niet op de server zit, krijgt zijn rollen bij binnenkomst
   (bestaande member-join trigger).
4. De OAuth2-stap is beveiligd met een `state`-waarde die aan de forumsessie hangt en
   eenmalig is (CSRF). Zonder geldige state: foutmelding, niets gekoppeld.
5. Het Discord-token wordt alleen gebruikt om `GET /users/@me` te doen en daarna
   weggegooid. Het wordt nergens opgeslagen.
6. Het Client secret staat in `config_text` (zoals `gamelink_secret`), wordt in het ACP
   nooit teruggetoond (leeg wachtwoordveld; leeg laten = ongewijzigd).

## Forum (`dodian-forum`, extensie `dodian/gamelink`)

- **ACP, instellingen:** Discord Client ID, Discord Client secret, en de redirect-URL die
  de beheerder in de Discord Developer Portal plakt (alleen-lezen, berekend uit de
  forum-URL).
- **UCP-module** `Discord` met de tab hierboven.
- **Routes:** `/gamelink/discord/start` (maakt state, stuurt door naar
  `https://discord.com/oauth2/authorize`) en `/gamelink/discord/callback` (controleert
  state, wisselt de code bij `https://discord.com/api/oauth2/token`, haalt
  `/users/@me`, roept Central aan, stuurt terug naar de UCP-tab met een melding).
  Ontkoppelen is een POST vanuit de UCP met form-key.
- **Opslag:** het forum bewaart per gebruiker de Discord-id en weergavenaam, alleen om de
  tab te tonen. Central is de bron: bij het openen van de tab mag het forum het
  ververst halen, maar dat is niet nodig voor de eerste versie.

## Central (`Ub3rOn-Central-Server`)

- **Nieuwe routes** onder `/api/registration` (ondertekend, zoals de andere):
  - `PUT by-forum/{forumId}/discord` met `{"discordUserId": "..."}`: koppelt.
    Antwoorden: `204` gekoppeld (ook als het al zo was), `409 {"error":"discord_in_use"}`
    als een ander account dat Discord-id heeft, `404` onbekend forumaccount.
  - `DELETE by-forum/{forumId}/discord`: ontkoppelt. `204`, ook als er niets gekoppeld
    was.
  - Discord-id is een snowflake: alleen cijfers, 17 tot 20 lang; anders `400`.
- Beide schrijven `accounts.discord_id`. De bestaande `account_discord_id_events` notify
  start daarna de rollensync voor het nieuwe en het oude Discord-id, dus rollen en
  bijnaam lopen via de bestaande code. Controleer dat het oude id na ontkoppelen of
  vervangen ook gesynct wordt; zo niet, dan roept de route dat zelf aan.
- **Migratie:** unieke index op `accounts(discord_id)` waar `discord_id` niet leeg is
  (vervangt de gewone index uit V25). Staan er al dubbele koppelingen in de database,
  dan houdt het laagste account-id de koppeling en worden de andere leeggemaakt; de
  migratie logt hoeveel. De 409 komt uit deze index, zodat twee gelijktijdige
  koppelpogingen niet allebei slagen.
- **Weghalen:** het koppelen via het spel en de bot-DM's: `DiscordLinkHandler`,
  `DiscordLinkMessenger`, de knoppen in `DiscordInteractionListener`, het
  koppel-deel van `DiscordLinkService`, de link-pakketten in `DiscordPackets` /
  `PacketCatalog` (pakket-id's niet hergebruiken), en de bijbehorende SQL en tests.

## Spel (`open-dodian`)

- `content/other/discord` (`::discordlink`) gaat weg, samen met de worldlink-pakketten
  die het gebruikte. Spel en Central worden samen uitgerold.

## Niet in deze taak

- Discord-id of rollen tonen op het profiel of in de ledenlijst.
- Koppelen afdwingen (verplicht Discord).
- De speler automatisch op de Discord-server zetten (`guilds.join`).
- Ontkoppelen of koppelen door een beheerder in het ACP of het adminpaneel.
- Wat er gebeurt als een forumaccount verwijderd wordt.

## Testen

1. Koppelen met een nieuw Discord-account: tab toont de naam, rollen en bijnaam komen.
2. Hetzelfde Discord-account op een tweede forumaccount: foutmelding, eerste blijft.
3. Ontkoppelen: tab leeg, rollen weg, bijnaam terug.
4. Opnieuw koppelen met een ander Discord-account: oude verliest rollen, nieuwe krijgt ze.
5. Callback met verkeerde of hergebruikte state: foutmelding, niets gekoppeld.
6. Annuleren bij Discord: melding, niets gekoppeld.
7. `::discordlink` bestaat niet meer; de bot stuurt geen koppel-DM's meer.
8. Migratie op een database met dubbele koppelingen: laagste account-id houdt hem.

Unit-tests in Central voor: de routes (200, 409, 404, 400, ontkoppelen zonder koppeling),
de migratie met dubbelen, en de state-controle in het forum waar dat zonder phpBB kan.
Test 1-4 en 6 live, met een tweede Discord-account (niet de eigenaar, want de bot kan de
bijnaam van de eigenaar niet zetten).
