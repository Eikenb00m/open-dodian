# T34: Meer random events (in plaats van XP-lampen)

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Besloten 3 december: geen Dodian-XP-lampen of eventpakketten; XP-lampen komen van de **Genie**
random event (die is er al). Daarnaast komen er meer OSRS random events bij, die willekeurig
verschijnen tijdens het spelen.

Ook besloten: **geen** "You take a rest after gathering N resources"-melding (Dodian's anti-bot bij
fishing, mining en woodcutting). Die neem je nergens over.

## Wat er al is

- `content/events/random-events/`: `GenieRandomEvent.kt` (366 regels): planning met
  `varp.random_event_due`, de NPC naast de speler laten verschijnen (veilige tegel zoeken,
  eigenaar toewijzen), Talk-to geeft een lamp, negeren laat hem verdwijnen, `::randomevent`
  roept er een op, `random-events: true` in `game.yml` (`ServerConfig.randomEvents`).
  Test: `src/integration/.../GenieRandomEventTest.kt`.

## Wat de agent moet doen

1. Trek uit `GenieRandomEvent` een gedeelde basis: één planner die bij elk moment willekeurig een
   event kiest, en de gedeelde stukken (verschijnen, eigenaar, verdwijnen na een tijd, dialoog-
   begin). De Genie blijft precies werken zoals nu (de bestaande test blijft groen).
2. Voeg OSRS random events toe die **zonder instance** werken (NPC verschijnt naast je, Talk-to
   geeft een beloning, negeren laat hem gaan). Volg de OSRS Wiki voor tekst en beloning:
   - **Sandwich lady**: kies het juiste eten uit haar lijst (dialoogkeuze); goed = het eten.
   - **Drunken dwarf**: geeft een beer en een kebab.
   - **Rick Turpentine**: willekeurige beloning (coins, gems of een random event-beloning).
   - **Dr Jekyll**: geeft een willekeurig potion.
   - **Mysterious Old Man** (de gift-variant, zonder maze of mime): een willekeurige gift.
   - **Cap'n Hand**: een willekeurige beloning.
   Vind je er een die in OSRS een instance nodig heeft, sla hem over en meld het.
3. Beloningen als cache-data (enum of dbtable in de pack), niet als Kotlin-lijsten.
4. `::randomevent` krijgt een optionele naam (`::randomevent sandwich`), zonder naam willekeurig.
5. Tests (verplicht, items verplaatsen): elke beloning komt aan (of valt op de grond als je
   inventaris vol is, zoals de Genie), en een event geeft maar één keer een beloning (twee keer
   klikken = één beloning).

## Buiten deze taak

- Events met een instance (Frog Prince, Evil Bob, Freaky Forester, Maze, Mime, Pillory...).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

enum 64720-64729, varp 64710-64714, dbtable 64705-64707. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke events gebouwd zijn (en welke niet, met reden), wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

`::randomevent` een paar keer: verschillende events; elk geeft zijn beloning; negeren laat ze gaan.
