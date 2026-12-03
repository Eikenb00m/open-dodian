# T34-B: Random events met een eigen kamer, en hun beloningen

**Model:** Sonnet (twee agents, B1 en B2) · **Status:** 📄 uitgewerkt, wacht op T34

## Doel

De OSRS random events die je naar een eigen kamer halen, werken, met hun beloningen (de outfits en
de random event gift). Besloten door de gebruiker op 3 december.

## Vooraf

Pas starten als T34 klaar is: T34 bouwt de gedeelde basis in `content/events/random-events/`
(planner, verschijnen, negeren = teleport naar het plein van Yanille). Deze events haken daarop in.
Lees eerst het verslag en de code van T34.

## Hoe het in OSRS werkt

Volg de OSRS Wiki per event: wie je ophaalt, de kamer (map-vak), de opdracht, wat er gebeurt bij
goed en fout, en de beloning. Na afloop ga je terug naar de tegel waar je was. Logt de speler uit in
de kamer, dan staat hij bij inloggen weer op zijn oude tegel.

| Agent | Events | Beloningen (outfit-stukken, één per keer, wat je nog niet hebt) |
|---|---|---|
| **B1** | Frog Prince/Princess, Freaky Forester, Drill Demon (Sergeant Damien), Mime, Gravedigger (Leo) | Frog token (royal frog outfit / frog mask), lederhosen, camo, mime-costuum, zombie-outfit |
| **B2** | Evil Bob / Prison Pete, Maze, Pillory, Quiz Master, Surprise Exam (Mr. Mordaut), Beekeeper | Random event gift (de doos met keuze), beekeeper-outfit, en wat de Wiki per event noemt |

- Kies uit de Wiki alleen wat in OSRS echt de beloning is; wat de cache niet heeft, meld je.
- Elke beloning gaat via de inventaris (vol = op de grond, zoals de Genie).

## Wat er al is

- Instance-systeem: `docs/instances.md` (`OsrsInstancing`, `RegionRegistry`). Een persoonlijke kamer
  voor één speler zoals `content/areas/misc/deaths-office/.../DeathTutorial.kt`: kijk hoe die een
  kopie van een map-vak toewijst, de speler erheen brengt en opruimt.
- De T34-basis (planner, gedeelde verschijn/dialoog-code, Yanille-teleport bij negeren).

## Wat de agent moet doen

1. Per event een eigen bestand (of map) in `content/events/random-events/`, aangemeld bij de
   planner van T34. Raak de bestanden van de andere agent niet aan; de enige gedeelde plek is de
   registratie bij de planner (één regel per event).
2. Kamer via het instance-systeem, de opdracht, goed/fout, beloning, terug naar de oude tegel.
3. Data (vragen, antwoorden, beloningen, kamer-tegels) als cache-data, niet als Kotlin-lijsten.
4. Tests (verplicht, items verplaatsen): de beloning komt precies één keer aan; een outfit-stuk dat
   je al hebt (inventaris, bank of gedragen) krijg je niet nog eens; uitloggen in de kamer zet je
   terug.
5. `::randomevent <naam>` werkt voor elk nieuw event.

## Buiten deze taak

- De events van T34 en die van de andere agent (B1/B2).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

- **B1:** npc 64730-64739, enum 64730-64739, varp 64715-64719, varbit 64700-64709, dbtable 64708-64710.
- **B2:** npc 64740-64749, enum 64740-64749, varp 64720-64724, varbit 64710-64719, dbtable 64711-64713.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: per event wat werkt (en wat niet, met reden), beloningen, wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

`::randomevent <naam>` per event: naar de kamer, opdracht goed → beloning en terug; fout → zoals de
Wiki; uitloggen in de kamer → terug op de oude tegel.
