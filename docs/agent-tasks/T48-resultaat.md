# T48 resultaat: run energy en dood-regels

## Wat Dodian doet

- Run energy: `Client.WriteEnergy()` in `ub3r-monorepo/game-server` is een stub die altijd 100% naar
  de client stuurt. Er is geen drain en geen herstel, ook niet in de Wilderness.
- Dood: `Client.died()` laat het item-droppen uitgecommentarieerd staan. Een speler verliest dus nooit
  iets, ook niet in de Wilderness. Alleen de killer krijgt botten en een melding.

Het doel van de gebruiker wijkt hier bewust van af: in de Wilderness gelden wel de OSRS-regels
(energy zakt en herstelt, items gaan verloren), buiten de Wilderness niet.

## Wijzigingen

- `api/server-config/.../ServerConfig.kt`: `gameplay.death-mode` (`dodian` standaard, of `osrs`) en
  `gameplay.run-energy.full-outside-wilderness` (standaard `true`), met de constanten
  `DEATH_MODE_DODIAN` en `DEATH_MODE_OSRS`.
- `api/game-process/.../PlayerRunUpdateProcessor.kt`: buiten de Wilderness
  (`varbit.inside_wilderness` is 0) staat de energy op 100%. In de Wilderness blijft de gewone
  drain en het gewone herstel. Dit moest in de engine: een plugin die de energy terugzet na de
  drain laat de balk elke tick heen en weer springen.
- `api/death/.../PlayerDeathHook.kt`: `PlayerDeathHandling.keepEverything` (standaard `false`).
- `api/death/.../PlayerDeath.kt`: bij `keepEverything` blijven inventory, worn items en opslag
  onaangeroerd; er komen ook geen botten. De rest van de dood (animatie, respawn, reset) loopt door.
- Nieuwe module `content/other/dodian-rules`: `DodianDeathHook` (prioriteit 100) en
  `DodianRulesModule`. Hij houdt alles in modus `dodian`, buiten de Wilderness, behalve voor een
  Ultimate Ironman (die houdt de eigen regels).
- `game.example.yml` en `game.yml` (lokaal, niet in git): beide sleutels gedocumenteerd.
- Test: `content/other/dodian-rules/src/integration/.../DodianDeathHookTest.kt`.

## Config

```yaml
gameplay:
  run-energy:
    full-outside-wilderness: true
  death-mode: "dodian"   # of "osrs"
```

## Tests

Vijf integratietests (zie het verslag van de agent voor de uitkomst): alles blijft in inventory en
worn buiten de Wilderness in `dodian`-modus, een volle inventory met worn items verliest geen slot,
een stack van `Int.MAX_VALUE` blijft, in de Wilderness gelden de OSRS-regels (3 behouden), en in
`osrs`-modus gelden de OSRS-regels ook buiten de Wilderness.

## Cache-build

Niet nodig: geen packs, gamevals of ids toegevoegd. Wel een nieuwe Gradle-module: gebruik
`--no-configuration-cache` bij de eerste build.

## Open punten

- Een dood in de Wilderness volgt de OSRS-regels, inclusief de gravestone. Dat past bij het doel,
  maar Dodian zelf verliest daar niets.
- De energy-regel staat los van `death-mode` (eigen sleutel).
