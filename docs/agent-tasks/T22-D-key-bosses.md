# T22-D: San Tojalon, Black Knight Titan en Jungle Demon

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De drie bosses van de key-dungeon (Yanille) vechten zoals op Dodian: de juiste sleutel om aan te
vallen, hun zelf-boosts, en de magie-aanval met zelfgenezing van de Jungle Demon.

## Hoe het op Dodian werkt

Uit `docs/agent-tasks/T22-resultaat.md` (rijen San Tojalon, Black Knight Titan, Jungle Demon, en
vondst 10), bron in `../ub3r-monorepo/game-server/src/main/java/.../Npc.java` en
`PlayerAttackCombat.kt`:

- **San Tojalon** (`npc.san_tojalon`, 2614, 9522): red key nodig. Zelfboost: als zijn attack op of
  onder de helft staat, 1 op 5 "Let the shadow protect me!" en +60 attack (`Npc.java` ~1205).
- **Black Knight Titan** (`npc.black_knight_titan`, 2564, 9507): orange key nodig. Zelfboost: als
  zijn defence op of onder de helft staat, 1 op 5 "GRRRRR!" en +60 defence (`Npc.java` ~1213).
- **Jungle Demon** (`npc.mm_demon`, 2572, 9530): yellow key nodig. Magie 1 op 5: 90% of 110% van
  maxHit × magic; bij 110% geneest hij zichzelf; gfx 377/78 (`Npc.java` ~1146).

## Wat er al is

- T37 (`content/other/dodian-keys`) heeft al sleutel-eisen voor monsters ("key-gated monsters",
  `KeyedNpcs`): controleer of deze drie er met de **juiste** sleutel in staan (red/orange/yellow
  zoals hierboven). Alleen aanpassen als het niet klopt.
- Boss-gevechten: kijk hoe `content/bosses/head-mourner` en `content/bosses/dwayne` een eigen
  aanval en een tijdelijke boost bouwen (T22-A en T22-G); doe het op dezelfde manier.

## Wat de agent moet doen

1. Sleutel-eisen nalopen (zie boven).
2. De twee zelf-boosts en de Jungle Demon-magie met zelfgenezing, in een nieuwe module
   `content/bosses/key-dungeon` (of per boss, kies wat past bij head-mourner/dwayne).
3. De kansen en getallen als constanten of cache-data volgens `AGENTS.md`.
4. Tests voor de eigen logica (wanneer een boost afgaat, hoeveel de genezing is).

## Buiten deze taak

- Andere bosses (T22-E/F/H), drops.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

enum 64705-64707. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: per boss wat er gebouwd is, wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Zonder sleutel aanvallen: geweigerd. Met sleutel: vechten; de boost-teksten verschijnen; de Jungle
Demon slaat soms met magie en geneest.
