# Lokaal testen met RSProx

Een eigen server op de pc, volledig los van Unraid. Getest op 29 december 2026.

| | Lokaal | Live (Unraid) |
|---|---|---|
| Map | de hoofdmap `open-dodian` (branch `main`, revisie 243) | container `dodian-game` |
| Central en database | ingebouwd, data in `.data/postgres-lokaal` | `dodian-central` en `dodian-postgres` |
| World en poort | 255, poort 43594 | 1, poort 49594 |
| Doel in RSProx | **Uberon lokaal** (243) | - |

> **Controleer `game.yml` voor je start:** onder `central` moet `same-instance: true` staan. De oude versie, die
> naar de live Central en de live database wijst, staat in `.claude/game.yml.live-central.bak`. Gebruik die
> niet om te testen.

## Starten

1. Open een terminal in de hoofdmap en start de server:

   ```powershell
   $env:JAVA_HOME = "$env:USERPROFILE\.jdks\temurin-21.0.9"
   ```

   ```powershell
   .\gradlew run "-Popenrune.central.includeBuild=../Ub3rOn-Central-Server"
   ```

2. Wacht op `Server ready in ... | world 255 | revision 243 | port 43594`. Dat duurt ongeveer een halve
   minuut, langer als er code is gewijzigd. (Deze versie toont niet meer "Successfully initialized".)
3. Open RSProx, kies **+ New**, zet Proxy Target op **Uberon lokaal (243)** en klik op **Launch Session**.
4. Kies "Existing User" en log in. Een nieuwe naam maakt vanzelf een account aan. De testaccounts staan in
   `.claude/test-account.local`. Haal eerst de naam weg die al is ingevuld.

Controleer linksonder op het inlogscherm: daar moet **World 255** staan. Boven in de game staat
"Uberon lokaal".

## Stoppen

Log uit en druk in de terminal op `Ctrl+C`. `::reboot` logt alleen iedereen uit; de server blijft dan draaien.

## Na een wijziging

- Kotlin: server stoppen en opnieuw `.\gradlew run "-Popenrune.central.includeBuild=../Ub3rOn-Central-Server"`.
- Iets in een `-pack`, spawns of gamevals: sluit eerst de client en de server, draai
  `.\gradlew :or-cache:buildCache` (`freshCache` als er iets weggaat) en start opnieuw.

## Wat gelijk is aan live, en wat niet

Gelijk aan `deploy/unraid/game.unraid.yml`: quests uit, alleen de Dodian-droptabellen, bots uit. Volgens de
roadmap ook gelijk: start en respawn in Yanille (2606, 3102) en 1x XP. De waarden in het beheerpaneel zijn
daarmee niet vergeleken.

Bewust anders: iedereen die inlogt is administrator (`dev_mode` 1) en registreren is niet nodig.

Start altijd met `-Popenrune.central.includeBuild`: de lokale server gebruikt dan onze eigen Central uit
`../Ub3rOn-Central-Server`, en de database staat op die versie (V43). De Central van OpenRune (2.0.2) kent die
versie niet. Een kopie van vóór de overstap staat in `.data/postgres-lokaal-backup-20261229` (V28).

Lokaal verliezen admins gewoon items bij een dood (`admins-keep-items: false` in `game.yml`), anders is dat op een
dev-realm niet te testen. Op live staat dit op `true`.

De startplek, de XP-rate en het welkomstbericht staan in de tabel `realms` van de lokale database. Een lege
`.data/postgres-lokaal` begint weer in Lumbridge met 150x XP; zet dan `spawn_coord` en `respawn_coord` op
`0_40_48_46_30` en `player_xp_rate_in_hundreds` op 100, en herstart de server.

## Als het doel in RSProx ontbreekt

Kopieer in `%USERPROFILE%\.rsprox\proxy-targets.yaml`, met RSProx dicht, het blok van "open-dodian" en wijzig:
`name` naar `Uberon lokaal`, `jav_config_url` naar `https://client.blurite.io/jav_local_243.ws`, `revision` naar
`243` en `game_server_port` naar `43594`. De `modulus` blijft gelijk; die hoort bij `game.key`.

`.data/postgres` is de lokale database van voor 16 december. Die wordt niet meer gebruikt en blijft bewaard.
