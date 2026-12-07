# T51: Dodian-dialoog voor de slayer masters

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Gevonden bij:** clienttest 2026-12-07

## Doel

Mazchna, Vannaka en Duradel praten zoals op Dodian, niet zoals de OSRS-masters. Nu zegt Mazchna
bij "I need another assignment" bijvoorbeeld dat je naar Chaeldar in Zanaris moet; dat bestaat op
Dodian niet.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/SlayerMasterDialogue.kt`
(plus `Mazchna.kt`, `Vannaka.kt`, `Duradel.kt`):
- Talk-to: "Need help with your slayer assignment?" → Yes please / No thanks.
- Hoofdmenu "What would you like to say?": I'd like a task please · Cancel <taak> task (of "No task
  to skip") · upgrade black mask/slayer helmet (2M) · "Can you teleport me to west ardougne?"
  ("Be careful out there!", teleport naar 2542, 3306).
- Eisen per master: Vannaka (403) crystal key + 50 slayer, Duradel (405) 50 combat + 50 slayer —
  Vannaka's check staat al in `SlayerEvents.vannakaTurnsAway()`.
- Assignment-op (op2/op3) geeft direct de taak-tekst; annuleren kost coins (`cancelTaskCost`).
Neem de teksten letterlijk over.

## Wat er al is

`content/skills/slayer/src/main/kotlin/org/rsmod/content/slayer/SlayerEvents.kt` bindt de ops per
master; de Dodian-taken komen uit `SlayerTaskManager` (Dodian-takenlijst, `DodianTaskList`). Kijk
welke npc's de Dodian-masters zijn (`SlayerMasters.Npc`, spawns in `.data/raw-cache/map/npcs/`).

## Wat de agent moet doen

1. Een Dodian-dialoog voor deze drie masters (eigen bestand onder `dialogue/`), gebonden in
   `SlayerEvents` in plaats van de OSRS-flow. Andere masters blijven OSRS.
2. Annuleren: coins weg en taak weg in één transactie; test voor de item-flow (genoeg/te weinig
   coins, geen dubbel afschrijven) volgens AGENTS.md. Upgrade mask/helm idem.
3. `T51-resultaat.md` met wat er gebouwd is en wat niet.

## Buiten deze taak

**Geen Gradle draaien** (de hoofdchat compileert en test). Geen cache-build, server of commit.
Geen andere masters of de death-code aanpassen.
