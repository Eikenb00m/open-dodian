# T48: run energy en dood-regels

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bugs:** B20, B28

## Doel

- B28: run energy blijft voor iedereen vol, behalve in de Wilderness: daar loopt het af en herstelt
  het zoals in OSRS.
- B20: wat je verliest bij doodgaan is instelbaar in `game.yml`:
  - `dodian` (standaard): buiten de Wilderness verlies je niets en houd je alles; in de Wilderness
    gelden de OSRS-regels.
  - `osrs`: overal de gewone OSRS-regels.

## Hoe het op Dodian werkt

Kijk in `../ub3r-monorepo/game-server` hoe Dodian run energy en dood afhandelt (grep "energy",
"death", "die", "keep"). Noteer in `T48-resultaat.md` wat Dodian doet. Wijkt het af van het doel
hierboven, beschrijf het verschil; het doel hierboven is wat de gebruiker vroeg.

## Wat er al is

- Run energy: zoek in `api/` en `engine/` (grep "runenergy", "run_energy", "energy").
- Dood: zoek de death-flow (grep "PlayerDeath", "gravestone", `content/other/gravestones`).
- Wilderness-check: zoek een bestaande helper (grep "wilderness", "inWilderness").
- Config: `ServerConfig` en `game.example.yml` (zie hoe `gameplay.quest-requirements.mode` is gedaan).

## Wat de agent moet doen

1. Run energy: houd de energy op 100% buiten de Wilderness. Doe dit in een content-plugin (bijv.
   `content/other/`), niet door de engine-regels te herschrijven, tenzij dat niet anders kan.
2. Dood: config-optie `gameplay.death-mode` (`dodian`/`osrs`) met standaard `dodian`, gedocumenteerd
   in `game.example.yml`. In `dodian`-modus buiten de Wilderness: niets verliezen.
3. Tests: dood-gedrag verplaatst items, dus tests volgens `AGENTS.md` (niets verloren of
   gedupliceerd, in beide modi, binnen en buiten de Wilderness).

## Eigen id's

varp 64605-64609, varbit 64605-64609 (alleen als nodig; controleer vrij).

## Buiten deze taak

Geen cache-build, server of commit. Andere modules dan nodig niet aankomen.

## Klaar als

- [ ] Compileert, tests slagen; `T48-resultaat.md` beschrijft de wijzigingen.

## Test in de client (door de hoofdchat)

Rennen in Yanille: energy blijft 100%. In de Wilderness rennen: energy zakt. Doodgaan buiten de
Wilderness: alles nog in de inventory.
