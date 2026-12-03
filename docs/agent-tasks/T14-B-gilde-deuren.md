# T14-B: Gilde-deuren die Dodian gebruikt

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De poort van de Legends' Guild (een Dodian-teleportbestemming) gaat open, en de deuren van de
Heroes' Guild en de Cooking Guild werken met hun OSRS-eisen.

## Hoe het op Dodian werkt

- Legends' Guild: `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/objects/travel/LegendsGuildGateService.kt`
  en `PassageObjectContent.kt` (locs 2391/2392). Dubbele poort op 2728, 3349 en 2729, 3349; de
  speler loopt erdoor van zuid naar noord of andersom. Op Dodian alleen voor premium-leden. **Premium
  bestaat hier niet: de poort is voor iedereen.** De bewaker (NPC 3951) staat erbij.
- Heroes' Guild en Cooking Guild: Dodian had geen eigen regels; volg OSRS (Heroes: quest-eis, die
  hier als voltooid telt; Cooking: 32 Cooking en een chef's hat).

## Wat er al is

- `docs/agent-tasks/T14-resultaat.md`: de regels voor deze deuren, met loc, tegel en waarom T14 ze
  oversloeg.
- Gilde-deur-voorbeeld: `content/areas/misc/warriors-guild/.../GuildDoors.kt` (poort even open, speler
  stapt erdoor), en de Magic Guild-deuren in `content/areas/city/yanille/pack/.../yanille_locs.toml`
  (dubbele deur via het deursysteem).
- Quests tellen als voltooid (`assume-completed`) via `QuestRequirements`; de quest-scripts zelf
  staan uit (T44).

## Wat de agent moet doen

1. Legends' Guild-poort: voor iedereen, zoals de Warriors' Guild-poort (even open, erdoor lopen) of
   als dubbele deur. Zet het script in `content/areas/city/` bij het gebied van de guild (Kandarin;
   kijk welke module de Legends' Guild al heeft, anders `content/areas/city/ardougne`).
2. Heroes' Guild- en Cooking Guild-deuren met de OSRS-eisen en -meldingen. Kijk eerst of upstream
   al een script heeft dat door T44 is uitgezet (dan alleen de deur, niet de quest, weer aanzetten).
3. Geen tests nodig (deur-bedrading), tenzij je eigen eis-logica schrijft.

## Buiten deze taak

- Andere deuren uit de T14-lijst; quest-scripts weer aanzetten.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

loc 64938-64945 (alleen als je eigen open varianten nodig hebt).

## Klaar als

- [ ] Compileert, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: per deur wat je deed, en wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Teleport naar de Legends' Guild: door de poort heen en terug. Cooking Guild zonder chef's hat:
melding; met hat en 32 Cooking: naar binnen. Heroes' Guild: naar binnen.
