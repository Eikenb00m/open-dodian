# T47 resultaat

**Status:** compileert (taverley en wizards_tower); niet in de client getest.

## B6: portals boven in de Magic Tower (Yanille)

- De drie portals op plane 2 (2596,3087 / 2590,3082 / 2585,3087) zijn `loc.wiztowerportal`,
  `loc.darkwizportal` en `loc.thormacportal`. Voorheen teleporteerde de map-transport-fallback je.
- Nieuw: `content/areas/misc/wizards_tower/.../MagicTowerPortals.kt`: Enter geeft "The portal doesn't
  seem to be working right now."
- `wizards_tower_locs.toml` (pack): de drie locs heten nu "Portal". **Cache-build nodig.**

## B7: rockslide op Ice Mountain

- Gekozen loc: `loc.herorockslide` (2838, 3517, de rockslide bij de Heroes' Guild; ook geplaatst in
  andere regio's op 2385,9873 / 2577,4497 / 2641,4497). Ops: Investigate, Mine.
- Nieuw: `content/areas/city/taverley/.../locs/IceMountainRockslide.kt`. Mine vraagt Mining 40 en
  een pickaxe, speelt de pickaxe-animatie en zet alleen de speler naar de andere kant (x 2840 of
  2837); de steen blijft staan. Investigate geeft een hint. `build.gradle.kts` van taverley kreeg
  `implementation(projects.content.skills.mining)`.
- De regio-instances op 2385,9873 / 2577,4497 / 2641,4497 delen dezelfde loc en dus dezelfde
  landingstegels; die zijn niet apart behandeld.

## B15: banker Legends' Guild

- Spawn `npc.banker1` (`0_42_52_39_50`, dus 2727,3378) verwijderd uit
  `.data/raw-cache/map/npcs/ardougne.toml`. **Dit is iets weghalen uit een spawnlijst: freshCache nodig.**

## B18: Cerberus-lair

- Nieuw: `content/areas/city/taverley/.../locs/CerberusLairEntrance.kt`: de drie ingangen in de
  Taverley-dungeon (`loc.hellhound_cave_entrance_a_01/b_02/c_03`, 2874,9846-9848) geven "It looks
  scary in there, you better stay out for now." De uitgangen in de lair zijn niet aangeraakt.

## Gamevals / ids

Geen nieuwe gamevals; de eigen id-reeksen (loc 64955-64959, npc 64976-64980) zijn niet gebruikt.

## Test in de client

Klik op een tower-portal; rockslide op 2838,3517 met en zonder 40 Mining en pickaxe; geen banker in de
guild; Cerberus-ingang geeft de melding.

## Open vragen

- Is `loc.herorockslide` de bedoelde "Ice Mountain"-rockslide? Dodian heeft zelf geen
  rockslide-logica; bij een andere plek de loc in `IceMountainRockslide.kt` en de landingstegels aanpassen.
