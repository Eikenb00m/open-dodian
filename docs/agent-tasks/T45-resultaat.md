# T45 resultaat: Dodian-winkels

Bron: `shop/catalog/*.kt` en `npc/*.kt` in `../ub3r-monorepo/game-server`. Op Dodian opent `WanneShop = N`
winkel N; staat N niet in de catalogus, dan komt "This shop is currently unavailable.".

## Tabel

| Winkel | Verkoper (Dodian npc-id) | Plek | Bij ons | Gedaan |
|---|---|---|---|---|
| 3 General Store | Shopkeeper 506 | Yanille 2595,3104 en Varrock 3216,3416 | `npc.yanille_shopkeeper` (al klaar) en `npc.varrock_shopkeeper` | Varrock nieuw: kopie-NPC, spawn vervangen, dialoog + Trade (op3), `inv.dodian_general_store` gedeeld |
| 9 Aubury's Magic Store | Aubury 637 | Yanille 2594,3104 en Varrock 3253,3402 | `npc.yanille_aubury` (inherit `npc.aubury_3op`) | Yanille nieuw: Talk-to (Yes/No), Trade (op3), Teleport (op4) naar Edgeville 3086,3488 (binnen 2 tegels, "Welcome to Edgeville!", zelfde animatie/gfx als de essence-teleport). Varrock-Aubury ongewijzigd (zie vraag) |
| 10 Weapon and Armor | Horvik 535 | Yanille 2615,3083 | `npc.yanille_horvik` | al klaar |
| 11 Range store | Bow and Arrow salesman 6060 | Yanille 2589,3083 | `npc.yanille_bow_salesman` | al klaar |
| 15 Slayer Shop | Mazchna 402 (2885,3450), Vannaka 403 (2798,3441), Duradel 405 (2606,3398), Turael 70 | Dodian-slayermasters | bestaande slayer-NPC's (`SlayerEvents`) | Trade (op4) opent nu `inv.dodian_slayer_shop` met de Dodian-voorraad (was `inv.slayershop`). Verder niets aan de masters veranderd |
| 18 Fishing Store | Tanner 5809 | Seers' Village 2711,3478 | `npc.seers_tanner` (inherit `npc.tanner`) | Nieuw: op1 = leer looien (zoals Dodian `Crafting.openTanning`), op2 = Fishing Store |
| 19 (Jatix "Visit store") | Jatix 1174 | Taverley 2897,3428 | `npc.jatix` | Winkel 19 staat niet in de catalogus: onbereikbaar op Dodian, niet gebouwd |
| 20 Premium Member Shop | niemand | | | Niemand opent hem op Dodian, niet gebouwd |
| 22 | Zahur "Visit the store" | | | Niet in de catalogus, niet gebouwd |
| 25 Crafting store | niemand | | | Niemand opent hem, niet gebouwd |
| 34 Cape Shop | Dori 4808, Armour salesman 6059, thieving cape 4965 | | | Klaar in `content/other/skillcapes`, niet aangeraakt |
| 39 Jatix herblore Store | Zahur 4753 (op2 Trade) | Nardah 3424,2908 | `npc.nardah_herbalist` (inherit `npc.elid_herbalist`, was niet gespawnd) | Nieuw: spawn, op1 korte dialoog met "Visit the store.", op2 Trade. Kruiden reinigen en onafgemaakte drankjes (op3/op4 op Dodian) zitten niet in T45 |
| 40 Fishing supplies | niemand | | | Zelfde voorraad als 18, niemand opent hem; niet gebouwd |
| 55 Christmas Event | | | | Buiten scope |

Ook niet gebouwd (staan niet in de catalogus): `WanneShop` 2, 4-8, 16, 22, 30, 32, 33, 35, 36.

## Nieuwe gamevals

| Tabel | Naam | Id | Module |
|---|---|---|---|
| npc | `varrock_shopkeeper` | 64963 | varrock |
| npc | `yanille_aubury` | 64964 | yanille |
| npc | `seers_tanner` | 64965 | seers-village |
| npc | `nardah_herbalist` | 64966 | desert |
| inv | `dodian_aubury_magic_store` | 64964 | yanille |
| inv | `dodian_slayer_shop` | 64965 | yanille |
| inv | `dodian_fishing_store` | 64966 | seers-village |
| inv | `dodian_herblore_store` | 64967 | desert |

## Spawns (`.data/raw-cache/map/npcs/`)

- `varrock.toml`: `npc.generalshopkeeper1` op 0_50_53_16_24 vervangen door `npc.varrock_shopkeeper`.
- `seers_village.toml`: `npc.tanner` op 0_42_54_23_22 vervangen door `npc.seers_tanner`.
- `kharidian_desert.toml`: nieuw `npc.nardah_herbalist` op 0_53_45_32_28 (3424,2908).
- `yanille.toml`: Aubury (0_40_48_34_32) van `npc.aubury_2op` naar `npc.yanille_aubury`.

## Bestanden

- Yanille: `YanilleAubury.kt` (nieuw), `yanille_shops.toml` (kopie-NPC, Aubury- en slayer-voorraad), `gamevals.toml`.
- Varrock: `VarrockGeneralStore.kt` (nieuw), `varrock_npcs.toml`, `gamevals.toml`.
- Seers' Village: `SeersFishingStore.kt` (nieuw), `seers_shops.toml` (nieuw), `gamevals.toml` (nieuw), `build.gradle.kts` (dependency op crafting).
- Desert: `NardahHerbalist.kt` (nieuw), `nardah_herbalist.toml` (nieuw), `gamevals.toml` (nieuw).
- Slayer: `SlayerEvents.kt`, alleen de winkel-inventaris van Trade.

Voorraad, aantallen en volgorde komen 1 op 1 uit de Dodian-catalogus; prijzen volgen de OSRS-waarde
(koop 100%, inkoop 60%, verandering 3%). Item-ids zijn omgezet via de gamevals in `gamevals.dat`.
De Dodian-`buyPriceMultiplier` van Aubury (1,5) is niet overgenomen.

## Voor de hoofdchat

- `buildCache` nodig (nieuwe NPC's, inventories, gamevals, spawns), daarna `checkGamevals`.
- Test: elke verkoper Talk-to en Trade; Aubury (Yanille) Teleport naar Edgeville; Seers-tanner op1 = looien, op2 = Fishing Store; Zahur in Nardah.

## Vragen

- Moet de Varrock-Aubury ook Dodian's Magic Store openen? Nu blijft hij OSRS (rune shop, op4 = essence mine), zoals de spec zegt.
- Zahur's "Clean herbs" en "Make unfinished potions" (op3/op4) bestaan op Dodian; hier niet gebouwd.
