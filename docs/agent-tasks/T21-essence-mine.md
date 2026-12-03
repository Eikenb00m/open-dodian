# T21: Reizen naar de essence mine

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Zoals op Dodian kun je ook vanuit Yanille en Ardougne naar de rune essence mine, en kom je via het
portaal terug bij een van de Dodian-plekken.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/objects/travel/EssenceMineTravel.kt`:

- Heen: een willekeurige van 8 plekken in de mine (2899, 4843), (2912, 4834), (2921, 4846),
  (2912, 4830), (2922, 4820), (2909, 4830), (2899, 4820), (2909, 4834).
- Terug: een willekeurige van 4 plekken: Varrock (3253, 3401), Wizards' Tower-kelder
  (3105, 9571), Ardougne (2681, 3325) en Yanille (2591, 3086).
- Wie je heen stuurt: zoek in de Dodian-NPC's wie `sendToEssenceMine` aanroept (onder meer
  `Aubury.kt`, `Sedridor.kt`, `WizardDistentor.kt` in Yanille, `WizardCromperty.kt` in Ardougne).

## Wat er al is

- Upstream: Aubury (`content/areas/city/varrock/npcs/Aubury.kt`) en Archmage Sedridor
  (`content/areas/misc/wizards_tower/npcs/ArchmageSedridor.kt`) teleporteren al naar de mine, en het
  portaal in de mine brengt je terug.
- Dodian-spawns: Wizard Distentor (Magic Guild, Yanille) en Wizard Cromperty (Ardougne) staan
  misschien al in `.data/raw-cache/map/npcs/`.

## Wat de agent moet doen

1. Kijk hoe Aubury en Sedridor de teleport doen en hoe het portaal terug werkt.
2. Geef Wizard Distentor (Yanille) en Wizard Cromperty (Ardougne) dezelfde teleport-optie, met de
   dialoog of optie zoals OSRS die heeft (OSRS heeft voor beiden al een "Teleport"-optie).
3. Het portaal terug: OSRS brengt je terug naar degene die je stuurde. Houd dat gedrag; voeg alleen
   Distentor en Cromperty als vertrekpunt toe (terug naar Yanille 2591, 3086 en Ardougne 2681, 3325).
4. Geen tests nodig (NPC-bedrading).

## Buiten deze taak

- De Dodian-regel "terug naar een willekeurige plek": OSRS-gedrag is hier beter, dus niet overnemen.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Compileert, `checkGamevals` meldt niets nieuws.

## Test in de client (door de hoofdchat)

Wizard Distentor in de Magic Guild: Teleport → in de mine; portaal → terug bij Yanille. Hetzelfde
met Wizard Cromperty in Ardougne.
