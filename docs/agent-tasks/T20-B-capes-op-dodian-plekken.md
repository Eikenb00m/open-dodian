# T20-B: Capes op de Dodian-plekken, met Mac

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Zoals op Dodian: in de Legends' Guild verkoopt één NPC de skillcapes met hood, en Mac verkoopt de
max cape met max hood. In Edgeville verkoopt Dori teamcapes.

## Hoe het op Dodian werkt (besloten door de gebruiker op 3 december)

- **Legends' Guild, 2725, 3369** (Dodian NPC 6059, "Armour Salesman"): verkoopt de skillcapes en
  geeft de hood erbij. Bij ons staat daar al `npc.ranging_guild_armour_salesman`
  (`.data/raw-cache/map/npcs/ardougne.toml`, coords `0_42_52_37_41`), die nu alleen de hood geeft.
- **Mac, Legends' Guild, 2735, 3370** (Dodian NPC 6481):
  `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/Mac.kt`. Talk-to: bij max
  total level vraagt hij of je de cape op zijn rug wilt voor 13,37M (13.370.000 coins). Ja: twee
  vrije plekken nodig (één als je precies 13,37M hebt, want dan verdwijnt de coin-stack), anders
  "You need at least two free inventory slots." / "You are missing N coins!". Lukt het: coins weg,
  max cape en max hood erbij, "Here you go. Max cape just for you.". Lees het bestand voor de exacte
  teksten, ook wat hij zegt als je níet max bent.
- **Dori, Edgeville, 3080, 3509** (Dodian NPC 4808): verkoopt **teamcapes**. Volgens de gebruiker
  zijn dat de teamcapes; Dodian's code wees hier naar de Cape Shop, maar de gebruiker kent het
  live spel: volg de gebruiker.

## Wat er al is

- `content/other/skillcapes/`: `SkillcapesScript.kt` met `CAPE_SELLER = "npc.myths_guild_cape_seller"`
  (de Cape Shop, nu in Edgeville op `0_48_54_8_53` in `edgeville.toml`) en
  `HOOD_GIVER = "npc.ranging_guild_armour_salesman"`; prijzen, hoods en getrimd-XP als enums in de
  pack; `skillcape_npcs.toml` zet de cape seller op NoMove. Tests in `src/test` en `src/integration`.
- Draageisen voor capes (`SkillcapeRequirements.kt`, `EquipRestrictions`): ook de max cape en max hood
  horen een eis te hebben (max total level), zoals Dodian's `Client.java` rond regel 1922
  (`maxCheck`). Kijk of dat er al in zit; zo niet, toevoegen.
- Teamcapes: zoek of upstream al een teamcape-winkel heeft (OSRS heeft er een in Edgeville/Ferox,
  `grep -rn "team" content/areas/city/edgeville`, en de OSRS-items heten "Team-1 cape" t/m
  "Team-50 cape"). Bestaat de winkel: gebruik die (met Dori's plek als verkoper). Anders een eigen
  shop-inv met de 50 teamcapes tegen de OSRS-prijs.

## Wat de agent moet doen

1. De Cape Shop verhuist naar `npc.ranging_guild_armour_salesman` in de Legends' Guild: talk-to en
   trade openen de Cape Shop, cape-op-NPC geeft nog steeds de hood. Bij het kopen van een cape komt
   de hood mee als dat op Dodian zo was (lees `../ub3r-monorepo/.../shop/catalog/CapeShop.kt` en de
   shop-code); anders blijft de hood via cape-op-NPC.
2. Mac neerzetten op 2735, 3370 (OSRS heeft een NPC "Mac", zoek de gameval) met de dialoog en de
   koop hierboven. De max hood geeft nu de hood-gever; dat haal je weg als Mac hem geeft.
3. Edgeville: de Myths' Guild cape seller weg; op 3080, 3509 een teamcape-verkoper (een passende
   OSRS-NPC; leg de keuze uit).
4. Tests (verplicht, er verplaatsen items): Mac's koop met te weinig coins, te weinig plek, precies
   13,37M (één plek genoeg), en totalen vóór en na. Bestaande skillcape-tests blijven groen.

## Buiten deze taak

- De prijzen en eisen van de skillcapes zelf (die zijn klaar).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

npc 64925-64929, enum 64560-64564, inv 64560-64564, currency 64560-64564. Meer nodig: meld het.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke NPC's waar, wat een cache-build of freshCache nodig heeft.

## Test in de client (door de hoofdchat)

Legends' Guild: Cape Shop openen, een cape kopen, hood krijgen. Mac zonder max total: zijn tekst;
met `::max` en 13,37M: max cape en hood. Edgeville: teamcapes kopen.
