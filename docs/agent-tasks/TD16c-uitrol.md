# Uitrol TD16 + TD16b + TD16c (rollen, bijnamen, Discord via het forum)

> **Stand 28 december 2026:** alles zit in `main` van de drie repo's; zie het [overzicht](../overzicht.md)
> voor wat er gepusht is. De branches in de tabel zijn de oude namen.

Lokaal getest: TD16 en TD16b (rollen, triggers).
TD16c (koppelen via het forum) is alleen met unit-tests en controlescripts getest; de echte test
gebeurt live met een tweede persoon.

## Wat er uitgerold wordt

| Repo | Branch | Inhoud |
|---|---|---|
| Ub3rOn-Central-Server | `td16-forum-roles` (12 commits) | rollen, bijnamen, koppel-API, oude koppelflow weg, migraties V37-V40 |
| dodian-forum | `td16-forum-roles` (16 commits) | gamelink: rollen-pagina, Discord-tab. **Let op:** deze branch bevat ook portal-, stijl- en menumanager-commits van een andere sessie |
| open-dodian | `td16c-discord-forum` (1 commit) | `::discordlink` weg |

## Volgorde

1. **Back-up van de live Central-database.** V39 wist dubbele Discord-koppelingen (laagste
   account-id houdt hem) en V40 verwijdert de tabel met wachtende koppelingen.
2. **Discord Developer Portal** (app van de live bot):
   - Bot: Server Members Intent aan.
   - OAuth2 → Redirects: `https://<forumdomein>/app.php/gamelink/discord/callback`
     (precies zoals het ACP hem toont na stap 5). Client ID en Client Secret noteren.
3. **Discord-server:** de botrol staat boven Moderator/Donator/Member en heeft Rollen beheren en
   Bijnamen beheren.
4. **Central en spel samen uitrollen** (Central eerst, dan direct de gameserver). Een oude
   gameserver die nog `::discordlink` stuurt krijgt anders een foutantwoord.
5. **Forum:** extensie `ext/dodian/gamelink` uploaden, in het ACP uit- en weer aanzetten of
   `db:migrate` draaien, cache legen. Dan in het ACP:
   - Gamelink-instellingen: Discord Client ID en Client secret invullen; de redirect-URL die daar
     staat moet gelijk zijn aan die in de Developer Portal.
   - Rollen-pagina: groepen koppelen aan rang en Discord-rollen.
6. De forum-URL-instellingen (server-protocol, domein) moeten kloppen met het adres dat spelers
   gebruiken, anders komt de terugkeer van Discord zonder sessie binnen ("ongeldige state").

## Live testen (met een tweede persoon)

1. Speler A koppelt via UCP → Discord: tab toont de naam, rollen en bijnaam komen binnen enkele
   seconden.
2. Speler B probeert hetzelfde Discord-account: foutmelding, A blijft gekoppeld.
3. A ontkoppelt: rollen weg, bijnaam terug.
4. A koppelt een ander Discord-account: het oude verliest rollen en bijnaam.
5. Annuleren bij Discord: melding, niets gekoppeld.
6. `::discordlink` bestaat niet meer in het spel.
7. A verandert van groep op het forum: rol in Discord volgt.

## Terug als het misgaat

Central en spel terugzetten op de vorige versie en de database-back-up terugzetten (V39/V40 zijn
niet omkeerbaar zonder back-up). De forumextensie kan blijven staan; zonder werkende Central
meldt de Discord-tab dat koppelen niet lukt.
