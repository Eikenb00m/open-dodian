# T52: Death-instellingen en Death's domain alleen voor gravestones

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Gevonden bij:** clienttest 2026-12-07

## Doel

1. Death's domain (Death's Office) wordt alleen nog gebruikt om je type gravestone te kiezen. Bij
   een dood word je er niet meer heen gestuurd: geen first-death tutorial
   (`DeathTutorialArrival` in `content/areas/misc/deaths-office/.../DeathTutorial.kt`). Je respawnt
   gewoon.
2. De death-opties worden losse instellingen in `game.yml` in plaats van één `death-mode` string.

## Instellingen (gameplay.death in game.yml)

```yaml
gameplay:
  death:
    keep-items-outside-wilderness: true   # Dodian: alles houden buiten de Wilderness
    keep-items-in-wilderness: false       # true = ook in de Wilderness alles houden
    gravestones-in-wilderness: true       # false = geen gravestone, items vallen op de grond (OSRS-wilderness)
    deaths-office-tutorial: false         # true = OSRS first-death tutorial in Death's Office
```

- Vervang `deathMode`/`DEATH_MODE_*` in `api/server-config/.../ServerConfig.kt` door een
  `DeathYaml`-blok met deze velden (defaults zoals hierboven). Werk alle gebruikers bij:
  `content/other/dodian-rules/.../DodianDeathHook.kt` en zijn test `DodianDeathHookTest.kt`.
- `gravestones-in-wilderness`: zoek hoe gravestones nu gaan (`gameplay.gravestones.enabled`,
  `api/death`), en laat de bestaande `gravestones.enabled` werken zoals nu.
- `deaths-office-tutorial: false` → `DeathTutorialArrival.cleanup` doet niets. Death's Office zelf
  (portals, gravestone kiezen, coffer) blijft werken.
- `game.example.yml`: oude `death-mode` regel weg, nieuw blok met Nederlandstalig-vrije, Engelse
  uitleg per regel, zoals de rest van dat bestand.
- Tests: pas `DodianDeathHookTest` aan op de nieuwe instellingen; dek elke instelling af (houden
  buiten/in wildy, aantal items voor/na). Tutorial uit: een test dat de speler na een dood niet in
  Death's Office staat als dat met de bestaande `DeathTutorialTest` makkelijk kan.

## Buiten deze taak

**Geen Gradle draaien** (de hoofdchat compileert en test). Geen cache-build, server of commit.
Niet aan slayer-code komen.
