# T14: Deuren, ladders en ingangen in de Dodian-gebieden

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

In de gebieden waar Dodian-spelers komen, doet elke deur, ladder, trap en ingang iets.

## Wat er al is

- `gradlew travelReport` (gedraaid door de hoofdchat op 3 december) vond wereldwijd 3.140 plekken
  waar een reis-optie niets doet. Gefilterd op de 63 map-vakken waar Dodian-NPC's staan, blijven er
  **85** over: [`T14-onbehandeld.csv`](T14-onbehandeld.csv) (tegel, loc, naam, optie en een
  kaartlink per regel). Verdeling: open 64, enter 8, climb-down 5, climb-up 4, en een paar losse.
- Het volledige rapport staat in `build/reports/travel-coverage/` (opnieuw maken kan alleen de
  hoofdchat, want het start de server).
- Deuren: het deursysteem met `contentGroup` en `param.next_loc_stage` (`docs/doors.md`); voorbeelden
  in `content/generic/generic-locs/pack/.../auto_doors.toml` en
  `content/areas/city/yanille/pack/.../yanille_locs.toml` (incl. een eigen open variant als de cache
  er geen heeft).
- Ladders en trappen: `content/generic/generic-locs/` (`QuickFloorLadderScript`, `auto_ladders.toml`).
- Losse reizen met een vaste bestemming: de transport-tabellen in `content/travel/map-transports/`
  (alleen lezen, die worden bij een revisie-sync overschreven) of een eigen script.
- `gradlew :or-cache:dumpLocs -Plocs=x1:z1:x2:z2` toont wat er rond een tegel staat.

## Wat de agent moet doen

1. Loop de 85 regels langs en deel ze in:
   - gewone deur of poort met een open variant in de cache → deursysteem (config);
   - deur zonder open variant → eigen open variant zoals bij de Magic Guild-deuren;
   - ladder of trap met een duidelijke verdieping erboven/eronder → ladder-config of -script;
   - ingang naar een gebied dat bestaat → bestemming uitzoeken (OSRS Wiki, de Dodian-bron
     `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/objects/travel/`) en een script;
   - hoort bij een quest (quests staan uit, T44), is een sleutel-/eis-deur (T37), of de bestemming
     bestaat niet → **niet** bouwen, wel noteren met de reden.
2. Bouw de eerste vier groepen. Deuren en ladders zo veel mogelijk als config, niet als script.
3. Zet per gebied (stad/dungeon) de wijzigingen in de module van dat gebied als die er is, anders
   in `content/generic/generic-locs`.
4. Tests zijn niet nodig voor config; wel voor een script met eigen logica.

## Buiten deze taak

- Plekken buiten de lijst; de transport-tabellen zelf aanpassen.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Voor eigen open varianten: loc 64930-64959. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, `checkGamevals` meldt niets nieuws.
- [ ] `docs/agent-tasks/T14-resultaat.md`: per regel uit de csv wat je deed, of waarom niet.

## Test in de client (door de hoofdchat)

Na een cache-build en een nieuwe `travelReport`: het aantal onbehandelde plekken in de Dodian-vakken
zakt naar (bijna) 0; een paar deuren en ladders in de game proberen.
