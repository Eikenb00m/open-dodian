# T20: Skillcapes zoals op Dodian

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

> Eerder heette deze taak "Thieving skillcape-winkel". Dat was een vergissing: het Dodian-bestand
> `npc/ThievingSkillcapeShop.kt` is door een generator verkeerd gemaakt. Het getal 4965 daarin is
> de **emote-animatie** van de Thieving-cape (zie `skill/Skillcape.kt`), geen NPC. Er bestaat op
> Dodian geen aparte Thieving-capewinkel.

## Doel

Skillcapes kopen, dragen en de hood krijgen werkt zoals op Dodian.

## Hoe het op Dodian werkt

Bronnen in `../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/`:

- **De Cape Shop** (`shop/catalog/CapeShop.kt`, winkel-id 34): verkoopt alle 20 skillcapes van
  Dodian (alle skills behalve Construction en Hunter), elk 1 op voorraad, koop- en verkoopprijs ×2,
  alleen voor premium-leden. Welke NPC de winkel opent, staat in Dodian's NPC-/winkeldata; zoek dat
  uit.
- **Dragen** (`Client.java` rond regel 1963): een cape of hood vraagt level 99 in die skill
  ("This cape requires level 99 ... to wear."). Een **getrimde** cape vraagt 50 miljoen XP in die
  skill ("This cape requires 50 million ... experience to wear.").
- **Hood krijgen** (`engine/systems/interaction/items/ItemOnNpcContentService.kt`): een skillcape
  gebruiken op NPC 6059 geeft de bijbehorende hood ("Here, have a skillcape hood from me."); een
  max cape op NPC 6481 geeft de max hood. Zonder ruimte: "Not enough of space to get a skillcape hood."
- **Emotes** (`ui/EmoteInterface.kt`, `skill/Skillcape.kt`): de skillcape-emote met animatie en
  graphic per cape.

## Wat er al is

- Upstream heeft de skillcape-emotes (`content/interfaces/emotes/`) en verschillende skill-masters
  die capes verkopen in OSRS-stijl (zoek op `skillcape` in `content/areas`).
- Winkels: `api/shops`, voorbeelden in `content/areas/*/npcs` (`Bob.kt` in Lumbridge).
- OSRS-regel voor getrimd: je krijgt de getrimde versie als je meer dan één 99 hebt; Dodian kijkt
  naar 50 miljoen XP in die ene skill.

## Wat de agent moet doen

1. Zoek uit welke NPC op Dodian de Cape Shop opent, en waar die staat. Vertaal naar de OSRS-NPC in
   onze spawns (`.data/raw-cache/map/npcs/`), of meld dat hij ontbreekt.
2. Maak de Cape Shop: alle 20 capes, prijzen zoals op Dodian (×2), als winkeldata in de cache.
   Kopen alleen met 99 in die skill. Premium bestaat hier niet: laat die eis weg.
3. De draageisen: 99 voor cape en hood, en voor een getrimde cape of hood 50 miljoen XP in die
   skill (Dodian-regel), met de meldingen van Dodian. Gebruik het bestaande equip-haakpunt van upstream; zet de koppeling cape → skill als
   cache-data (er is waarschijnlijk al een enum of param per skillcape in de cache: zoek eerst).
4. Hood krijgen door de cape op de juiste NPC te gebruiken; zoek uit welke OSRS-NPC Dodian's 6059
   en 6481 hier zijn.
5. Tests (verplicht, want items verplaatsen): de hood bij vol inventaris (niets erbij, niets weg),
   en kopen in de winkel alleen met 99.

## Buiten deze taak

- Construction- en Hunter-capes (Dodian heeft die skills niet).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Compileert, tests slagen, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke NPC's (winkel en hood), waar ze staan, en de prijzen.

## Test in de client (door de hoofdchat)

1. De winkel openen: 20 capes.
2. Kopen en dragen zonder 99: meldingen; met 99 (admin-commando): lukt.
3. Getrimde cape dragen: lukt pas met 50 miljoen XP in die skill.
4. Cape op de hood-NPC: hood erbij; met vol inventaris de melding.

## Besloten

Getrimde capes volgen de Dodian-regel: 50 miljoen XP in die skill (2 december 2026). Dat geldt
voor dragen en voor kopen van de getrimde versie.
