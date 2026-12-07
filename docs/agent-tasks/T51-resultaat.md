# T51 resultaat: Dodian-dialoog voor Mazchna, Vannaka en Duradel

Niets gecompileerd of getest (geen Gradle toegestaan); de hoofdchat moet dat nog doen.

## Gewijzigde / nieuwe bestanden (allemaal onder `content/skills/slayer/`)

- `src/main/kotlin/org/rsmod/content/slayer/dialogue/masters/DodianMasterDialogue.kt` (nieuw)
- `src/main/kotlin/org/rsmod/content/slayer/core/DodianMasterTrades.kt` (nieuw)
- `src/main/kotlin/org/rsmod/content/slayer/SlayerEvents.kt` (gewijzigd)
- `src/integration/kotlin/org/rsmod/content/slayer/core/DodianMasterTradesTest.kt` (nieuw)

## Wat er gebouwd is

- `DodianMasterDialogue`: de Dodian-flow, teksten uit `SlayerMasterDialogue.kt` van ub3r.
  - Op1: "Need help with your slayer assignment?" met Yes please / No thanks, daarna het hoofdmenu
    "What would you like to say?" (taak, cancel/"No task to skip", upgrade, teleport west
    Ardougne naar 2542,3306 met "Be careful out there!").
  - Op3 (assign-op): direct de taaktekst ("You must go out and kill N X. ...").
  - Eisen: Duradel 50 combat + 50 slayer, Vannaka crystal key + 50 slayer (de check uit
    `SlayerEvents.vannakaTurnsAway` is hierheen verplaatst en daar verwijderd).
  - Een taak toewijzen gaat via `assignNewTask` (Dodian-takenlijst), met "You already have a task!"
    als er al een is.
- `DodianMasterTrades`: de item-/coinsflow zonder dialoog.
  - `cancelTask(player, cost)`: eerst coins strikt afschrijven, daarna pas de taak wissen
    (`SlayerTaskManager.resetTask`). Te weinig coins of geen taak: niets verandert. Tweede keer
    cancelen is een no-op (geen dubbel afschrijven). Streak blijft staan.
  - `cancelCost(masterId)`: Vannaka 250k, Duradel 500k, rest (Mazchna) 100k.
  - `upgrade(player)`: 2M coins + helm/mask weg + geimbued item erin, in een enkele
    `invTransaction` (alles of niets). Helm gaat voor mask, zoals op Dodian
    (`slayer_helm` -> `slayer_helm_i`, `harmless_black_mask` (8921) -> `nzone_black_mask` (11784)).
- `SlayerEvents`: Mazchna, Vannaka en Duradel gaan voor op1/op3 naar de Dodian-dialoog; de
  andere masters blijven OSRS. Op4 (shop) en op5 (rewards-interface) zijn ongewijzigd.
- Test (`src/integration`, `GameTestState`): cancel met genoeg/te weinig coins, dubbel cancelen,
  cancelen zonder taak, upgrade helm en mask, te weinig coins, zonder item, volle inventory,
  en de cancel-prijzen per master.

## Wat niet / afwijkingen

- Op4 en op5 blijven OSRS-gedrag; op Dodian was op3 de shop, hier blijft de bestaande binding.
- De Dodian-tekst "I can cancel your X task / task for N coins" had een dubbel "task" door
  regelafbreking; ik heb er een normale zin van gemaakt ("... your X task for N coins.").
- Meerregelige Dodian-teksten zijn tot een zin samengevoegd (chatNpc wrapt zelf).
- Geen "I'd like to upgrade..."-emote-varianten (Dodian ANGRY1/EVIL1/DISTRESSED): vervangen door
  neutral/worried, omdat die mesanims in `Dialogue` niet allemaal bestaan.
- Geen player-echo na "Yes please." / "No thanks." (zoals Dodian, die toont geen echo).

## Controleren bij compileren

- `Inventory.count(String)`, `player.vars[...]` en `Inventory.size` zijn gebruikt zoals elders in
  de repo, maar niet gecompileerd.
- Gamevals `obj.slayer_helm`, `obj.slayer_helm_i`, `obj.harmless_black_mask`,
  `obj.nzone_black_mask` staan in `gamevals.dat` (ids 11864, 11865, 8921, 11784); `obj.logs` in de
  test is aangenomen: `checkGamevals` draaien.
- `DodianMasterTrades.cancelTask` roept `SlayerTaskManager.resetTask(player)` aan; in de test
  initialiseert dat het hele `SlayerTaskManager` object (dbtables). Als de integratietest daar
  struikelt, is dat de eerste verdachte.
- `choice2(..., true, ..., false, title = ...)` met `T = Boolean` en `choice4(..., title = ...)`.
- `access.telejump(CoordGrid)` binnen een dialoog (zelfde patroon als `LumbridgeAdvisors`).
- Of `SlayerMasters.TASK_VANNAKA`(3) / `TASK_DURADEL`(5) echt de `masterId` van de master-rij zijn
  (aanname op basis van `TASK_KONAR = 8 = KONAR_MASTER_ID`).
- Clienttest: de eerste keer praten met elk van de drie masters, cancel en upgrade, teleport.
