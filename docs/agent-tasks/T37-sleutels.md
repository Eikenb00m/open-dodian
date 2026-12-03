# T37: Sleutels van Dodian

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De sleutels werken zoals op Dodian: ze vallen als drop, je kunt ze met een shiny key opwaarderen,
en ze geven toegang tot bepaalde monsters, trappen, doorgangen en een slayer-master.

## Hoe het op Dodian werkt

Bronnen in `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/`:

- **Sleutels:** red key (1543), orange key (1544), yellow key (1545), de crystal key-helften
  (2382, 2383) en de crystal key (989). Shiny key: 85.
- **Opwaarderen** (`item/cosmetic/NoveltyItemCombinations.kt`, `handleShinyKey`): shiny key op een
  red key → orange key; op een orange key → yellow key (alleen als je die nog niet hebt, in
  inventaris of bank). Shiny key op een crystal key-helft → de andere helft; heb je beide helften,
  dan worden ze een crystal key. De shiny key wordt verbruikt.
- **Aanvallen alleen met sleutel** (`combat/PlayerAttackCombat.kt`, `requireKey`):
  - red key: NPC 3964 (San Tojalon) en 2075 (Fire Giant);
  - orange key: 4067 (Black Knight Titan) en 950 (Mummy);
  - yellow key: 1443 (Jungle Demon) en 289.
- **Trappen** (`objects/travel/StaircaseObjectContent.kt`):
  - 2603, 3078 (Yanille, naar 2602, 9479): red key;
  - 2569, 3122 (naar 2570, 9525): yellow key, melding "You need a yellow key to use this staircase!".
- **Doorgangen** (`objects/travel/PassageObjectContent.kt`): één vraagt de orange key, andere de
  crystal key en 70 Agility.
- **Slayer-master Vannaka** (403, `npc/SlayerMasterDialogue.kt`): alleen met crystal key en
  slayer 50.
- Of je de sleutel hebt, telt **inventaris en bank** (`checkItem`), niet alleen de inventaris.

## Wat er al is

- De red key valt al (Dodian-droptabellen `abyssal_pyramid`, `troll_champion`, en
  `ZombieRatDropTable.kt`); orange key in `black_knight_titan`/`san_tojalon`, yellow key in een van
  die tabellen (`grep -rn key content/drops/.../overrides/dodian`).
- De dungeondeur in Yanille (2603, 3082) gaat al alleen open met de red key, maar kijkt nu alleen
  in de inventaris: `content/areas/city/yanille/.../YanilleDungeonDoorScript.kt`. Op Dodian zat het
  slot op de trap (2603, 3078); de deur blijft zo, maar hoort dezelfde regel te volgen.
- De red key is al niet verhandelbaar (`yanille_locs.toml`).

## Wat de agent moet doen

1. Maak één plek die beantwoordt "heeft deze speler sleutel X?" (inventaris en bank), en gebruik
   die overal, ook in `YanilleDungeonDoorScript`.
2. Shiny key-combinaties zoals op Dodian, met de meldingen van Dodian.
3. Monsters alleen aanvalbaar met de juiste sleutel. Vertaal de Dodian-NPC-id's naar de
   OSRS-gamevals uit onze spawns (`.data/raw-cache/map/npcs/`); zoek uit welke NPC 289 op Dodian is.
   Gebruik een bestaand haakpunt van het combat-systeem om de aanval te weigeren (met een melding
   zoals op Dodian), en zet de koppeling sleutel → NPC's in cache-data (een enum of dbtable), niet
   in een Kotlin-tabel.
4. De trap op 2569, 3122 met de yellow key, de doorgangen uit `PassageObjectContent.kt` en de
   toegang tot Vannaka. Zoek per object uit welke loc het hier is (`gradlew :or-cache:dumpLocs
   -Plocs=x1:z1:x2:z2`) en of er al een script op zit.
5. Zoek uit waar de shiny key, orange key, yellow key en crystal key-helften op Dodian vandaan
   komen (drops, objecten) en meld wat er hier nog ontbreekt; voeg ontbrekende drops toe aan de
   Dodian-droptabellen.
6. Maak de sleutels niet verhandelbaar zoals de red key, als dat op Dodian ook zo was.
7. Tests (verplicht, want de shiny key verplaatst items): de opwaardering met een vol inventaris,
   met de sleutel al in de bank, en de crystal key-helften; nooit een item erbij zonder dat de
   shiny key verdwijnt, en andersom.

## Buiten deze taak

- De slayer-takenlijsten (T17); die gebruiken straks de sleutelcheck uit stap 1.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Alles compileert en de tests slagen.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.
- [ ] Een lijst: Dodian-id → OSRS-gameval voor de sleutel-NPC's, en per object de loc en tegel.
- [ ] Een lijst van sleutelbronnen die hier nog ontbreken.

## Test in de client (door de hoofdchat)

1. Shiny key op red key: orange key, shiny key weg. Nog eens met de orange key al in de bank: melding.
2. Fire Giant aanvallen zonder red key: melding, geen aanval; met de red key in de bank: aanval.
3. Trap 2569, 3122 zonder en met yellow key.
4. Vannaka praten zonder crystal key.
5. De dungeondeur in Yanille met de red key in de bank.
