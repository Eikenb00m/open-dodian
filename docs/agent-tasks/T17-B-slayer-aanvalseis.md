# T17-B: Slayer-aanvalseis volgens Dodian

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Elke slayer-taak die een Dodian-meester geeft, is ook te doen: het slayer-level om een monster aan
te vallen volgt Dodian, niet OSRS. Voorbeeld: Gargoyles krijg je op Dodian vanaf slayer 63, en dan
moet je ze ook vanaf 63 kunnen aanvallen (OSRS: 75).

## Hoe het op Dodian werkt

- Taaklevels: de Dodian-takenlijsten die T17 bouwde (`content/skills/slayer`, tabel
  `SlayerDodianTasksRow` met per taak een slayer-level).
- Echte aanvalseisen op Dodian: zoek in `../ub3r-monorepo/game-server` naar de slayer-check bij
  aanvallen (bijvoorbeeld `getLevel(Skill.SLAYER)` of "slayer level" in `Client.java`, `Npc.java`,
  de combat-code en de NPC-bestanden in `npc/`). T22-resultaat noemt Dagannoth Prime 86 en
  Venenatis, Kalphite Queen en Kalphite King 88 (taak T22-J): neem die mee.

## Wat er al is

- `content/skills/slayer/.../requirements/SlayerLevelGate.kt`: de OSRS-eis via
  `BaseParams.slayer_level` op het NPC-type of via de OSRS-slayertaak (`SlayerTaskRow`), met
  `SlayerLevelGateTest.kt`.
- De Dodian-takentabel en `DodianTaskList` uit T17.

## Wat de agent moet doen

1. Bepaal per monster het Dodian-level: het level waarop een Dodian-meester het als taak geeft, of
   de expliciete Dodian-aanvalseis als die bestaat (die gaat voor). Monsters zonder Dodian-eis en
   zonder Dodian-taak houden hun OSRS-eis.
2. Zet de uitzonderingen als cache-data (enum NPC/taak → level, of een kolom in de Dodian-tabel),
   niet als Kotlin-map.
3. Laat `SlayerLevelGate` eerst de Dodian-waarde gebruiken.
4. Tests: Gargoyle met 63 → mag; met 62 → niet; Prime 86; een monster zonder Dodian-eis houdt zijn
   OSRS-eis.

## Buiten deze taak

- Takenlijsten, punten en de streakbonus (klaar in T17).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

enum 64580-64584. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: de lijst monsters met oud en nieuw level, en wat een cache-build nodig heeft.

## Test in de client (door de hoofdchat)

Met slayer 63 een Gargoyle aanvallen: lukt. Met 62: "You need a higher Slayer level ...".
