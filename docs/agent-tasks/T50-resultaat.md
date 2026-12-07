# T50 resultaat: Ice Queen-barrage en Ardougne-kraampjes

## B8: Ice Barrage van de Ice Queen

**Oorzaak:** `DodianSpecialsHook` speelde de impact-spotanim van elke boss-strike op hoogte 100 af
(`IMPACT_HEIGHT`). De speler-spell Ice Barrage (`AncientSpell.IceBarrage`) gebruikt `impactHeight = 0`;
de gfx `spotanim.ice_barrage_impact` is voor hoogte 0 getekend, dus op 100 zweeft hij halverwege.

**Fix:** `Strike` heeft nu een `impactHeight` (standaard 100, zodat de andere bosses niet veranderen);
de Ice Queen-strike zet hem op 0 en de hook gebruikt `strike.impactHeight`.

Bestanden: `content/bosses/dodian-specials/.../DodianSpecials.kt` en `DodianSpecialsHook.kt`.

## B10: Ardougne-kraampjes

**Dodian:** `ub3r-monorepo/.../skill/thieving/ThievingData.kt`: baker (11730, level 10), fur (11732, 40),
silver (11734, 65), spice (11733, 80), gem (11731, 90). Stelen met de tweede klik, loot via kanswaarden,
het kraampje wordt loc 634 (market stall) tot het terugkomt. Dodian heeft geen wachten en geen
mislukte pogingen bij kraampjes. De loot, levels en XP in `ThievingTables.kt` komen hiermee overeen.

**Oorzaak (zeer waarschijnlijk):** `ThievingScript` bond elk kraampje vast aan `onOpLoc2`. De Draynor-
kraampjes (seed, wine) hebben hun "Steal from" op optie 2, maar de nieuwere Ardougne-locs
(`loc.cakethiefstall` enz.) hebben "Steal-from" op een andere optieplek (optie 1 in de OSRS-cache), dus
de klik werd nooit door een handler opgepakt. `dumpLocs` toont alleen dat de locs op de juiste plekken
staan (Ardougne rond 2655-2667, 3296-3314) met de op "Steal-from"; de plek van de optie is daar niet te zien.

**Fix:** bij het opstarten leest `ThievingScript` per kraampje uit de cache welke optie met "Steal"
begint en bindt de handler op die optie (1 t/m 5). De Yanille/Draynor-kraampjes blijven op optie 2.

Bestand: `content/skills/thieving/.../ThievingScript.kt`.

## Open

- Niet in de client getest (geen login). Controleer in Ardougne dat alle vijf kraampjes reageren,
  XP geven en terugkomen. Als een kraampje nog steeds niet reageert, is de optieplek niet de oorzaak.
- Geen cache-build nodig.
