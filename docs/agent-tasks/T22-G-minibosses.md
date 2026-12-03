# T22-G: Bandit Boss, Menaphite Thug Boss, Pollnivneach Bandit Boss en Dwayne

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De vier Dodian-(mini)bosses die nu ontbreken, staan in de wereld met hun stats, drops en meldingen.

## Hoe het op Dodian werkt

Zie de rijen in `docs/agent-tasks/T22-resultaat.md` en de bronnen in
`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/`:

| Boss | Dodian-bestand | Plek | Stats |
|---|---|---|---|
| Bandit Boss | `BanditBoss.kt` (id 690) | 3177, 2987 (Bandit camp) | a82 d85 s110 hp138 rg69 mg69 |
| Menaphite Thug Boss | `MenaphiteThugBoss.kt` (id 3551) | 3350, 2949 | a75 d75 s110 hp122 |
| Pollnivneach Bandit Boss | `PollnivneachBanditBoss.kt` (id 738) | 3365, 2992 | a75 d75 s110 hp122 |
| Dwayne ("Rock crab boss") | `Dwayne.kt` (id 2261) | 2778, 3208 | a120 d150 s140 hp340 |

- De drie bandit/thug-bosses zijn mini-bosses met een gebiedsmelding bij een kill (T22-C vond de
  tekst): "[Area] <col=006400>NAAM has been slain by SPELER (level-N)", alleen voor spelers in dat
  gebied: "the Bandit camp." voor de Bandit Boss, "the Pollnivneach." voor de andere twee
  (`Client.java` rond regel 2145, `yellAreaKilled`).
- Dwayne is een echte boss (wereldmelding). Hij heeft een "enraged"-boost: aanvalsrol × 1,15 en
  aanvalssnelheid 2 in plaats van 4, 20 seconden lang (`Npc.java` rond regels 571 en 954).
- Drops: de Dodian-database (`../ub3r-monorepo/game-server/database/2_dodian_default_data.sql`) heeft
  voor id 738 een droptabel van 7 regels; voor de anderen geen. Neem de Pollnivneach-drops over; voor
  de rest meld je dat er geen drops zijn.

## Wat er al is

- Spawns: `.data/raw-cache/map/npcs/*.toml` (welk bestand per gebied: kijk wat er rond die tegels al
  staat, bijvoorbeeld de woestijn-bestanden).
- Dodian-droptabellen: `content/drops/src/main/resources/drops/tables/overrides/dodian/`.
- Boss-meldingen: `content/other/boss-kills` (`enum.dodian_bosses`, `BossKillBroadcast.kt`).
- Gebieden: area-configs in `.data/raw-cache/map/area/`.

## Wat de agent moet doen

1. Kies per boss een OSRS-NPC die past (naam, uiterlijk, grootte), of een eigen NPC die er een erft,
   met de naam, het combat level en de stats van Dodian. Leg elke keuze uit.
2. Spawn ze op de Dodian-tegels.
3. Droptabel voor de Pollnivneach Bandit Boss uit de Dodian-SQL.
4. Wereldmelding voor Dwayne (via `enum.dodian_bosses`, met een eigen killcount-varp zoals de andere
   Dodian-bosses daar). De enraged-boost van Dwayne met de boss-DSL of het combat-systeem.
5. De gebiedsmeldingen voor de drie mini-bosses: een area per gebied (Bandit camp, Pollnivneach) en
   een melding naar de spelers in die area. Zet de koppeling boss → gebied in cache-data.
6. Tests: alleen voor eigen logica (wie de gebiedsmelding krijgt).

## Buiten deze taak

- Andere bosses en de boss-arena.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Gebruik alleen: npc 64915-64924, enum 64450-64454, varp 64449-64453, area 30200-30209. Meer
nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: gekozen NPC's, tegels, drops, meldingen, en wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Naar elke tegel: de boss staat er; doden geeft de juiste melding (gebied of wereld); Pollnivneach
Bandit Boss laat zijn drops vallen; Dwayne wordt af en toe sneller.
