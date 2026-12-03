# T17: Slayer-masters en takenlijsten van Dodian

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De slayer-masters geven de taken van Dodian: dezelfde masters, dezelfde monsters, levelgrenzen en
aantallen. Het systeem eromheen (taak halen, kills tellen, XP volgens OSRS) blijft dat van OSRS.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/skill/slayer/`
(`SlayerData.kt`, `Slayer.kt`) en `npc/SlayerMasterDialogue.kt`:

- Drie masters: **Mazchna** (NPC 402), **Vannaka** (403), **Duradel** (405).
- Elke taak (`SlayerTaskDefinition`) heeft een naam, of hij alleen voor slayer is, een
  slayer-levelbereik waarin hij gegeven wordt, een bereik voor het aantal, en de NPC-id('s).
  35 taken, van Crawling Hands (1-40) tot King Black Dragon en Abyssal Guardian.
- Takenlijst per master: `SlayerData.mazchna`, `.vannaka`, `.duradel`.
- Extra eisen bij het geven van een taak (`Slayer.kt`):
  - Head Mourners: combat, magic of ranged minimaal 80;
  - Fire Giants: red key (1543) in bezit; Mummy en San Tojalon / Black Knight Titan: orange key
    (1544); Jungle Demon: yellow key (1545); Black Demon (Duradel): crystal key (989);
    let op: dit zijn de sleutels om de **taak te krijgen** (`Slayer.kt`). Om het monster
    **aan te vallen** gelden andere sleutels (`PlayerAttackCombat.requireKey`: San Tojalon red,
    Black Knight Titan orange, Jungle Demon yellow); dat hoort bij T37, niet bij deze taak;
  - Lesser Demon en Skeleton Hellhound: alleen zonder crystal key (2383/2382/989), en tellen dubbel
    in de loting.
- Dezelfde taak twee keer achter elkaar kan niet.
- Een streak telt mee; elke 10e, 50e, 100e, 250e, 500e en 1000e taak geeft een bonus (`::slay_sim`).
- Het enchanted gem (4155): taak bekijken, taakteller resetten.

## Wat er al is

- Upstream Slayer in `content/skills/slayer/` (package `org.rsmod.content.slayer`), volledig
  gestuurd door Jagex' cache-tabellen via de gegenereerde rows: `SlayerMastersRow`,
  `SlayerMasterTaskRow`, `SlayerTaskRow`, `SlayerTaskSublistRow`, `SlayerStreakBonusesRow`, enz.
- Dodian-spawns in `.data/raw-cache/map/npcs/` (de Dodian-NPC's staan daar als OSRS-gamevals; de
  Dodian-id's in de lijst hierboven moeten dus naar die OSRS-NPC's vertaald worden).
- Voorbeeld van eigen dbrows in een pack: `content/events/shooting-stars/pack/.../ShootingStarsTable.kt`.
- Sleutels: T37 bouwt de sleutelketen; deze taak hoeft alleen te controleren of de speler een
  sleutel bij zich heeft.

## Wat de agent moet doen

1. Zoek uit hoe upstream de takenlijst van een master opbouwt (welke tabellen, welke kolommen voor
   levelbereik, aantal, gewicht en eisen).
2. Vertaal elke Dodian-taak naar de OSRS-NPC('s) zoals ze in onze spawns staan. Maak een tabel
   Dodian-id → OSRS-gameval in het eindverslag. Bestaat er al een OSRS-taak voor hetzelfde monster,
   gebruik die rij; anders een nieuwe taakrij in een pack.
3. Zet de takenlijsten van Mazchna, Vannaka en Duradel op die van Dodian, met de levelbereiken,
   aantallen en het dubbele gewicht van Lesser Demon en Skeleton Hellhound. Doe dat met data in een
   pack (overrides van de master-taakrijen), niet met een Kotlin-tabel.
4. De extra eisen (combat 80 voor Head Mourners, de sleutels) via het bestaande requirement-systeem
   van upstream (`content/skills/slayer/.../requirements/`); breid dat uit als het nodig is.
5. Zorg dat de andere OSRS-masters (Turael, Spria, Chaeldar, Konar, Nieve/Steve, Krystilia) geen
   taken geven als ze toch ergens gespawnd staan, of meld waar ze staan.
6. Tests: het samenstellen van de takenlijst (levelbereik, sleutel-eisen, geen dubbele taak achter
   elkaar, dubbel gewicht) is logica met veel takken: test die met een paar spelers met
   verschillende levels en sleutels.

## Buiten deze taak

- De sleutels zelf (drops, shiny key-upgrade, NPC's die een sleutel vragen om aan te vallen): T37.
- Het beloningssysteem verandert niet (zie de vraag onderaan).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Alles compileert en de nieuwe tests slagen.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.
- [ ] Een tabel Dodian-taak → OSRS-taakrij en -NPC's, met de taken die niet te vertalen waren.

## Test in de client (door de hoofdchat)

1. Bij Mazchna met slayer 1: een taak uit Mazchna's lijst die bij level 1 hoort.
2. Met slayer 85 bij Vannaka: kans op Abyssal Demons; zonder orange key nooit Mummy.
3. Bij Duradel zonder sleutels: nooit Jungle Demon, San Tojalon of Black Knight Titan.
4. Een taak afmaken: XP volgens OSRS, streak omhoog.

## Besloten

**Beide** (2 december 2026): het OSRS-systeem van slayer points en de rewards-winkel blijft, en de
Dodian-streakbonus komt erbij.

De streakbonus op Dodian (`model/entity/npc/Npc.java` rond regel 660): bij het afmaken van de
taak gaat de streak omhoog; is de streak een veelvoud van 1000, 500, 250, 100, 50 of 10 (de
grootste die past telt), dan krijg je bonus-slayer-XP = factor × aantal kills van de taak ×
max hitpoints van het monster, met factor 50, 30, 20, 11, 6 of 2. Melding: "You have gained some
bonus experience from finishing your 10 task in a row." Op Dodian gaf een kill zelf 11 × de
hitpoints; met OSRS-XP is dat 1 × de hitpoints. Houd de bonus **in verhouding**: deel de factor
door 11 (bij de 10e taak dus 2/11 × aantal × hitpoints), zodat de bonus net zo groot is ten
opzichte van de taak als op Dodian. Zet de streaks en factoren als cache-data (enum of dbtable).

Extra stappen voor de agent:

- Streakbonus toevoegen bij het afmaken van een taak, naast de OSRS-punten (die blijven
  ongewijzigd). Gebruik de bestaande streak van upstream als die er is; anders een eigen
  permanente varp.
- Test de bonusberekening (elke streakgrens, en een streak die op meerdere grenzen valt: alleen de
  grootste telt).
