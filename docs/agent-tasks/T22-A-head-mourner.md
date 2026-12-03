# T22-A: Head Mourner als echte boss

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De Head Mourner bij Ardougne is een boss die je kunt bevechten, met de aanval en drops van Dodian.

## Hoe het op Dodian werkt

Zie de rij "Head Mourner" in `docs/agent-tasks/T22-resultaat.md` en de originele bron
(`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/HeadMourner.kt`,
`model/entity/npc/Npc.java` rond regel 1246):

- Dodian-id 5311 op 2552, 3278 (Ardougne), stats a=132 d=122 s=230 hp=280 (Kotlin-bestand; gebruik
  die, niet de SQL-waarden).
- Speciale aanval 1 op 5: "true damage" van 20-80% van de max hit, negeert armour, met de tekst
  "Get out of my farm!".
- Geen kill-melding op Dodian.
- Slayer-taak bij Mazchna en Duradel, met combat/magic/ranged 80 (dat zit al in T17).

## Wat er al is

- Nu hangt alles aan `npc.recruiter`, een NPC waar je niet tegen kunt vechten:
  - spawn in `.data/raw-cache/map/npcs/ardougne.toml` (`0_39_51_56_14`);
  - droptabel `content/drops/src/main/resources/drops/tables/overrides/dodian/recruiter.toml`;
  - slayer-taak 201 in `.data/raw-cache/server/slayer/slayer_target_monsters.toml` (T17).
- Voorbeelden van boss-gedrag: `api/bosses` (boss-DSL) en `content/bosses/*`.
- Eigen NPC-configs: `.data/raw-cache/server/npcs.toml` of een pack met `[[npc]]` en `inherit`.

## Wat de agent moet doen

1. Kies de NPC: een bestaande OSRS-NPC die past (een vechtbare "Head mourner"-achtige NPC uit de
   cache; zoek in de gamevals op `mourner`), of een eigen NPC die een bestaande erft, met naam
   "Head Mourner", combat level en stats zoals Dodian. Leg de keuze uit.
2. Zet de spawn, de droptabel en de slayer-taak (201) om naar die NPC. Hernoem de droptabel naar de
   nieuwe naam.
3. Bouw de speciale aanval (true damage 1 op 5, met de tekst) met de boss-DSL of het bestaande
   combat-systeem.
4. Geen kill-melding (niet in `enum.dodian_bosses`).
5. Tests: alleen als je eigen schade-logica schrijft (de kans en het bereik van de true damage).

## Buiten deze taak

- Andere bosses, de boss-arena (`boss_area.toml`), de meldingen (T22-C).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Gebruik alleen: npc 64910-64914 (alleen als je een eigen NPC maakt). Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests (als die er zijn) slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: gekozen NPC, gewijzigde bestanden, wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Naar 2552, 3278: de Head Mourner is aanvalbaar, roept af en toe "Get out of my farm!" met hoge
schade door armour heen, en laat Dodian-drops vallen.
