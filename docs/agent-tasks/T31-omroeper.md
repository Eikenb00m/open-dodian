# T31: Omroeper voor het spelersaantal

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Zoals op Dodian staat er in Edgeville een NPC die vertelt hoeveel spelers er in de Wilderness en
in Edgeville zijn.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/PopulationAnnouncer.kt`:

- NPC 3306 op 3086, 3506 (Edgeville), kijkt naar het noorden.
- Talk-to (optie 1): de NPC zegt in één dialoogvenster (emote "calm talk"):
  - "There is currently N player(s) in the wild!"
  - "There is N player(s) in Edgeville!"
  met "player" enkelvoud bij 1 en "players" anders. Wie in de Wilderness staat, telt niet mee voor
  Edgeville.

## Wat er al is

- Spawns: `.data/raw-cache/map/npcs/edgeville.toml` (kijk of NPC 3306 al geïmporteerd is en als welke
  OSRS-NPC; NPC-examines staan in `.data/raw-cache/examines/npcs.csv`).
- Dialogen: zie een NPC-script met `startDialogue` en `chatNpc`, bijvoorbeeld
  `content/areas/city/rimmington/.../npcs/MakeoverMageScript.kt`.
- Spelers online: `PlayerList` (zie `content/other/yell/YellScript.kt`).
- Of iemand in de Wilderness staat: zoek naar de bestaande wilderness-check (`varbit.inside_wilderness`
  of een area-check in `api/area-checker`). Voor Edgeville: een area in `.data/raw-cache/map/area/`
  of een coördinatenvak; gebruik een bestaande Edgeville-area als die er is.

## Wat de agent moet doen

1. Zorg dat NPC 3306 (of de OSRS-NPC waar hij naar vertaalt) op 3086, 3506 staat.
2. Talk-to met de twee zinnen hierboven.
3. Zet het script in `content/areas/city/edgeville/`.
4. Tests: alleen de telling (wie telt mee voor wild en voor Edgeville) als je die als losse functie
   schrijft.

## Buiten deze taak

- De party-omroeper (hoort bij de Party Room, T28, later).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Geen nieuwe id's verwacht. Als je toch een area nodig hebt: area 30210-30214.

## Klaar als

- [ ] Compileert, tests (als die er zijn) slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke NPC, waar, en hoe Edgeville en de Wilderness bepaald worden.

## Test in de client (door de hoofdchat)

Praat met de omroeper in Edgeville: "There is currently 0 players in the wild!" en "There is 1
player in Edgeville!" (alleen jij online).
