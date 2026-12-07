# T52 resultaat: death-instellingen

Niet gecompileerd of getest (geen Gradle toegestaan).

## Gewijzigde bestanden

- `api/server-config/.../ServerConfig.kt`: `deathMode` en `DEATH_MODE_*` weg; nieuw `DeathYaml`
  (`keep-items-outside-wilderness` true, `keep-items-in-wilderness` false,
  `gravestones-in-wilderness` true, `deaths-office-tutorial` false) als `GameplayConfig.death`.
- `api/death/.../PlayerDeathDrops.kt`: `storeInGrave` geeft de items terug (vallen op de grond) als
  `gravestones-in-wilderness` uit staat en `varbit.inside_wilderness` aan staat. Eigen
  `Player.insideWilderness` boolVarBit-delegate erbij, zoals in `PlayerDeath`.
- `content/other/dodian-rules/.../DodianDeathHook.kt`: houdt alles per zone volgens de twee
  keep-instellingen (UIM blijft null).
- `content/other/dodian-rules/src/integration/.../DodianDeathHookTest.kt`: alle tests op `DeathYaml`;
  dekt default, buiten uit, buiten uit + wildy aan, wildy aan (wildy en daarbuiten), met
  aantallen voor/na.
- `content/areas/misc/deaths-office/.../DeathTutorial.kt`: `DeathTutorialArrival` krijgt
  `ServerConfig`; staat de tutorial uit, dan zet cleanup alleen `inDeathTutorial = false` en doet
  niets anders (nodig, want `Gravestones.kt` zet die vlag bij een eerste dood en die bevriest anders
  de gravestone-timer). `metDeath` blijft onaangeroerd.
- `content/areas/misc/deaths-office/build.gradle.kts`: `projects.api.serverConfig` toegevoegd (main en
  integration).
- `.../deathsoffice/DeathTutorialTest.kt` (integration): `DeathHooks(tutorial)` levert
  `DeathTutorialArrival` via een `@Provides` met een eigen `ServerConfig`; bestaande tests met
  `tutorial = true`; nieuwe test dat een eerste lossy dood met tutorial uit gewoon respawnt.
- `game.example.yml` en `game.yml`: `death-mode` weg, `gameplay.death` blok met Engelse uitleg.

## Niet gedaan

- `gravestones.enabled` werkt zoals eerst; niets aan `Gravestones.kt` veranderd (buiten scope).
- Geen test voor `gravestones-in-wilderness` (zou een PlayerGraveHook-mock in de wildy vergen).

## Controleer bij het compileren

1. `DeathTutorialTest`: de `@Provides`-methode in een `AbstractModule` met Kotlin (public fun in een
   private class) en dat `DeathsOffices` injecteerbaar is; zo niet, `internal`/constructor aanpassen.
2. `PlayerDeathDrops` is in tests met een relaxed mock-config gebouwd (FoundryLifecycleTest); de
   nieuwe check komt pas na `gravestones.enabled`, dus die test blijft hetzelfde.
3. Of `integration`-suite van deaths-office `ServerConfig` goed ziet via `integrationImplementation`.
4. Of `GameTestScope` in `DeathTutorialTest` nog steeds `assertTrue`/`assertFalse` levert (ongewijzigd
   gebruikt).
