# Todo: eerste online test met echte spelers

Opgesteld op 26 december 2026. Uitgangspunt: een **besloten test met 3 tot 10 bekende spelers**. Een
open test vraagt ook het forum en de launcher (stap 6 en de lijst onderaan).

Wie: **C** = Claude, **J** = Jeroen, **S** = samen.

## 1. Gameserver op Unraid

- [x] Container, instellingen en pakketscript: [`deploy/unraid`](../deploy/unraid/README.md). (C)
- [x] De server maakt zelf een nieuwe databaseverbinding als de oude wegvalt (TD11). Zonder dit kon
      na een rustige nacht niemand meer inloggen. (C)
- [x] Volledige testsuite groen en alles gecommit (26 december). (C)
- [ ] Uitrollen op Unraid volgens de README. (S; de sleutel en het wachtwoord zet J zelf neer)
- [ ] Inloggen vanaf het thuisnetwerk, iets doen, uitloggen, container herstarten, en controleren
      dat alles bewaard is. (S)
- [ ] De server een nacht laten staan en 's ochtends inloggen. (J)

## 2. Moet klaar zijn voordat iemand van buiten erin kan

- [ ] **`dev_mode` van realm 255 op 0.** Nu wordt iedereen die inlogt administrator. Daarna de
      gameserver herstarten en met een nieuw account controleren dat `::item` niet werkt. (S)
- [ ] De eigen accounts hun rang geven in het beheerpaneel (owner, administrator, moderator). (J)
- [ ] **Back-up van de database**, elke nacht, bewaard op `/mnt/disk1` en liefst ook buiten Unraid.
      Eén keer terugzetten in een lege database als proef. Op 25 december ging alles verloren omdat
      Postgres op `/mnt/cache` (RAM) stond. (S)
- [ ] Controleren dat de data van Postgres nu echt op schijf staat. (C, bij het uitrollen)
- [ ] Beslissen of de karakters van nu blijven of dat iedereen schoon begint. Met `dev_mode` aan
      kon iedereen items maken. (J)

## 3. Bereikbaar van buiten

- [ ] Kiezen hoe de game naar buiten gaat. (J)
  - Port-forward op de router: TCP 49594 naar `10.0.0.46`. Het snelst; spelers zien het
    thuisadres, en een aanval raakt de thuisverbinding.
  - Een kleine VPS die TCP doorstuurt via WireGuard. Kost een paar euro per maand en verbergt het
    thuisadres.
  - De Cloudflare Tunnel die voor het forum is gekozen, werkt hier niet: die geeft spelers geen
    gewone TCP-poort.
- [ ] Een (sub)domein voor de game, zodat het adres later kan wijzigen. (J)
- [ ] World 255 in het beheerpaneel op dat adres zetten. Nu staat er `192.168.226.4`, de pc. (S)
- [ ] In `central-config.yaml` de jav_config aanpassen: `codebase` (nu `http://127.0.0.1/`) en
      `param=17` (de wereldlijst) naar het publieke adres. (S)
- [ ] Van Central alleen `/jav_config.ws` en `/worldslist.ws` naar buiten brengen. (S)
- [ ] Van buitenaf nagaan dat 5433 (Postgres), 9071 (world-link), 8071 (beheerpaneel) en
      `/api/admin` dicht zijn. (C)

## 4. Wat de testers nodig hebben

- [ ] Een client. Voor deze groep: RSProx met een korte handleiding en een ingevuld
      `proxy-targets.yaml` (alleen de publieke sleutel). (C)
- [ ] De handleiding proberen op een pc buiten het thuisnetwerk. (S)
- [ ] Accounts. Zolang `require_registration` op 0 staat, maakt de eerste login met een nieuwe naam
      het account aan. Goed genoeg voor bekenden, niet voor een open test. (geen werk)
- [ ] Een plek voor meldingen (Discord) en korte regels; de links `rules` en `bug` in
      `config/game.yml`. (J)
- [ ] Een lijst met wat de testers moeten proberen: starten in Yanille, bank, winkels, elke skill
      kort, slayer, bosses, dood binnen en buiten de Wilderness, duel, trade, random events. (C)

## 5. Generale repetitie en de test

- [ ] Met twee mensen van buiten een half uur spelen: trade, duel, vrienden, chat, verbinding laten
      wegvallen en terugkomen. (S)
- [ ] Mute, kick en ban vanuit het beheerpaneel proberen op een testaccount. (J)
- [ ] Tijdens de test `docker logs -f dodian-game` en `docker stats dodian-game` volgen. (C/J)
- [ ] Tijdstip afspreken, back-up maken, testers uitnodigen. (J)

## 6. Forum, registratie en highscores

Kan naast stap 1 tot en met 5 lopen. De phpBB-extensie (`../dodian-forum`) en de API in Central zijn
gebouwd en staan op `main`; het geheel is nog nooit samen op een echt forum getest. Uitleg:
[TD4/TD5](agent-tasks/TD4-TD5-forumregistratie.md).

- [x] Besloten: het forum komt op het hoofddomein (`uberon.net`), op PHP 8.3. De DNS staat bij Cloudflare.
- [ ] Op de webhost: PHP 8.3 met cURL, een lege MySQL-database en https voor het hoofddomein. Staat
      daar al een website, maak dan eerst een back-up. (J)
- [ ] `www` doorsturen naar het hoofddomein, zodat het forum één adres heeft. (J)
- [ ] Een subdomein voor de Cloudflare Tunnel naar Central, bijvoorbeeld `api.<domein>`. (J)
- [x] phpBB 3.3 geïnstalleerd, met het Dodian-thema. Registreren staat dicht tot de koppeling werkt.
- [ ] Uitgaande mail via SMTP vanaf `noreply@uberon.net`, met een testmail. (J)
- [ ] Always Use HTTPS aanzetten in Cloudflare. (J)
- [ ] Het echte bezoekersadres laten doorgeven door de webhost (`CF-Connecting-IP`). De IP-controle
      van phpBB staat uit omdat het forum nu alleen adressen van Cloudflare ziet. (J)
- [ ] Vlak voor de extensie: accountactivatie op "By user (email verification)". (J)
- [ ] Boards maken: nieuws, regels, bugs, suggesties, algemeen. (J)
- [x] Central met de highscore-API draait al op Unraid (gecontroleerd 26 december).
- [ ] In Central het geheim en het forumadres instellen (`OPENRUNE_REGISTRATION_SECRET` en
      `OPENRUNE_REGISTRATION_FORUM_URL`). (J vult het geheim in)
- [ ] De tunnel maken die alleen de registratie- en highscore-API doorlaat
      ([stappen](../deploy/unraid/tunnel/README.md)). Van buitenaf nagaan dat
      `/api/admin` en het beheerpaneel dicht zijn. (S)
- [ ] De extensie uploaden en aanzetten; hetzelfde geheim invullen in Central en in het ACP, en
      "Test connection" laten slagen. (J vult het geheim in)
- [ ] De elf teststappen onderaan TD4/TD5 doorlopen: registreren, e-mail bevestigen, inloggen,
      wachtwoord en e-mail wijzigen, Central even uit. (S)
- [ ] Highscores op het forum nakijken; administrators en testrealms horen er niet in. (S)
- [ ] Links in `config/game.yml` naar het forum: `register`, `rules`, `news`, `bug`, `suggest` en
      `highscores`. (C)
- [ ] Pas daarna `require_registration` van realm 255 op 1 en de gameserver herstarten. Bestaande
      accounts kunnen blijven inloggen, maar krijgen geen forumaccount. (S)
- [ ] Privacyverklaring en regels op het forum, want het bewaart e-mailadressen. (J)
- [ ] Rangen en Discord-rollen via forumgroepen
      ([TD16](agent-tasks/TD16-rollen-via-forum.md)): wordt nu gebouwd, uitrollen kan later. (C)

## Niet nodig voor deze test, wel voor een open test

- [ ] Eigen launcher ([TD8](agent-tasks/TD8-eigen-launcher.md)): het ontwerp wacht op akkoord.
- [ ] Forum en registratie: stap 6.
- [ ] 2FA op het forum en in de game, zelf gebouwd (TD17). Voor een open test in elk geval voor staff.
- [ ] Melding als de server of Central plat ligt.
- [ ] Belastingtest met veel spelers tegelijk.
