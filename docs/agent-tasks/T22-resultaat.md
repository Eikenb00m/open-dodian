# T22: Resultaat boss-inventaris

Stand van 2 december 2026. Alleen gelezen, niets gewijzigd of gebouwd. Alle tegels hieronder zijn
Dodian-wereldcoordinaten; in onze spawnbestanden staan ze als `plane_regioX_regioY_localX_localY`
(x = regioX*64 + localX, y = regioY*64 + localY).

## Hoe te lezen: drie bronnen op Dodian

De Dodian-data zit op twee plekken die **niet gelijk** zijn, en dat bepaalt wat er hier staat:

1. **`game-server/database/2_dodian_default_data.sql`** (`uber3_npcs`, `uber3_spawn`, `uber3_drops`).
   Dit is wat bij ons is geimporteerd: onze spawns in `.data/raw-cache/map/npcs/*.toml` en alle
   droptabellen in `overrides/dodian/*.toml` ("Converted from Dodian uber3_drops for npc id N").
2. **`game-server/src/main/kotlin/net/dodian/uber/game/npc/<Boss>.kt`** (gegenereerde
   `NpcSpawnDef`-lijsten met een regel `// Stats: id: r=respawn a=attack d=defence s=strength hp rg=ranged mg=magic`).
   Dit is de nieuwere stand van Dodian. **Bosses die alleen hier staan zijn bij ons niet gespawnd**:
   Kalphite Queen, Kalphite King, Venenatis, Jad (3127), Dwayne, Bandit Boss, Menaphite Thug Boss,
   Pollnivneach Bandit Boss. Ze staan niet in de SQL.
3. **`game-server/src/main/java/net/dodian/uber/game/model/entity/npc/Npc.java`** (gedrag per NPC-id:
   speciale aanvallen, `boss`-vlag, kill-yell, drop-rolls) en `combat/PlayerAttackCombat.kt` /
   `combat/CombatPlayerExtensions.kt` (stijlbeperkingen, sleutels, slayer-level).
   De losse NPC-bestanden doen zelf niets (alleen spawns); al het gedrag zit in `Npc.java`.

Uit `Npc.java` (regels 104-145) de officiele boss-lijst van Dodian (vlag `boss = true`): Dad 4130,
Ungadulu 3957, Abyssal Guardian 2585, San Tojalon 3964, Black Knight Titan 4067, Jungle Demon 1443,
Nechryael 8, Ice Queen 4922, King Black Dragon 239, Head Mourner 5311, Black Demon 1432, Dagannoth
Prime 2266, Dwayne 2261 ("Rock crab boss"), Jad 3127, Kalphite Queen 4303, Kalphite King 4304,
Venenatis 6610 (in de code "Spider Queen"). Dezelfde namen staan in `Player.boss_name` (killteller per
boss). Mithril Dragon, Bandit Boss, Menaphite/Pollnivneach Boss, Ogre Chieftain en Final Boss zijn
**geen** `boss` op Dodian (de bandietenbazen hebben een gebiedsmelding, `miniBoss`).

Belangrijk bij de spawns: de SQL heeft naast de gewone spawn bijna elke boss ook een tweede spawn in
een **boss-arena op (1792-1855, 4480-4543)**. Die staan bij ons in `boss_area.toml`
(regio 28_70). In de nieuwere Kotlin-bestanden bestaat die arena niet meer (er is geen enkele spawn
met y rond 45xx). Zie losse vondst 1.

Onze stats komen uit de OSRS-cache, niet van Dodian: elke boss hieronder vecht met "standaard
NPC-combat" van de server op OSRS-stats, tenzij anders genoemd. De Dodian-stats staan in de kolom
Afwijkingen (respawn in ticks/hp uit de `// Stats:`-regel of de SQL).

## Tabel

Afkortingen: **KB** = `content/other/boss-kills/.../boss_kills.toml`, **Drops** = map
`content/drops/src/main/resources/drops/tables/overrides/dodian/`, **Spawns** = map
`.data/raw-cache/map/npcs/`. "Standaard" = alleen de standaard NPC-combat op cache-stats.
"In enum" = staat in `enum.dodian_bosses` (kill-melding); "via varp" = geen enum-regel maar de NPC
heeft een `killcount_varp` in `.data/raw-cache/server/npcs.toml` of `boss_kills.toml` die in de
hiscores-bosslijst staat (`BossKillBroadcast`).

| Boss | Dodian-bron | Hier als | Spawn | Gevecht | Afwijkingen | Drops | Melding | Werk |
|---|---|---|---|---|---|---|---|---|
| **Dad** | `npc/` heeft geen eigen bestand; `Npc.java:105`; SQL id 4130 (`2_dodian...sql` r.4130-ish: combat 101, hp 150, respawn 180) | `npc.troll_champion` | `yanille.toml` (0_39_48_45_20 = 2541,3092); extra in `boss_area.toml` (0_28_70_52_42 = 1844,4522) | Standaard. | Dodian: a60/s80/d40, melee 284/287-anim; sleutel `requireKey` geldt niet voor hem. Slayer-taak Duradel (`SlayerData.kt`, Range 10-30). | Ja: `troll_champion.toml` (id 4130) | In enum (`npc.troll_champion`); heeft `killcount_varp` `dodian_dad_kills` in KB | Geen werk aan spawn/drops; later slayer-taak (T17). Boss-arena-spawn: zie vondst 1. |
| **Abyssal Guardian** | `AbyssalGuardian.kt`: id 2585 (2627,3082), stats r=90 a=80 d=130 s=65 hp=120 mg=2650; `Npc.java:1128` | `npc.abyssal_pyramid` | `yanille.toml` (0_41_48_3_10 = 2627,3082); extra `boss_area.toml` (1843,4512) | Standaard. | Magie-aanval 1 op 5: `maxHit*magic`, anim `attackEmote+1`, gfx 89 (`Npc.java:1128`). Geen kill-yell op Dodian (uitgesloten in `Npc.java:647`). Slayer-taak Duradel. | Ja: `abyssal_pyramid.toml` (id 2585). Ook een upstream Kotlin-tabel `content/drops/.../monsters/AbyssalGuardianDropTable.kt` (de override gaat voor). | In enum; `dodian_abyssal_guardian_kills` in KB | Melding staat aan terwijl Dodian hem niet meldt (vondst 5). Speciale magie-aanval ontbreekt (hier alleen OSRS-gedrag). |
| **San Tojalon** | `SanTojalon.kt`: id 3964 (2614,9522), a=130 d=150 s=120 hp=295 | `npc.san_tojalon` | `yanille_dungeon.toml` (0_40_148_54_50 = 2614,9522); extra `boss_area.toml` (1847,4516) | Standaard. | Alleen aanvallen met **red key 1543** in de key-dungeon (`PlayerAttackCombat.kt:34`, zone `Player.positions.KEYDUNG` x2559-2622 y9475-9534). Zelfboost: bij attack <= helft, 1 op 5 `setText("Let the shadow protect me!")`, +60 attack (`Npc.java:1205`). Slayer-taak Duradel. | Ja: `san_tojalon.toml` (id 3964) | In enum; `dodian_san_tojalon_kills` | Sleutel-eis (T37) en zelfboost. |
| **Black Knight Titan** | `BlackKnightTitan.kt`: id 4067 (2564,9507), a=110 d=150 s=160 hp=335 | `npc.black_knight_titan` | `yanille_dungeon.toml` (0_40_148_4_35 = 2564,9507); extra `boss_area.toml` x6 (1801-1805,4486 en 1847,4520) | Standaard. | **Orange key 1544** nodig (`PlayerAttackCombat.kt:31`, ook voor mummy 950). Zelfboost: 1 op 5 bij defence <= helft, "GRRRRR!", +60 defence (`Npc.java:1213`). Slayer-taak Duradel. | Ja: `black_knight_titan.toml` (id 4067). Ook upstream `BlackKnightTitanDropTable.kt`. | In enum; `dodian_black_knight_titan_kills` | Sleutel-eis (T37), zelfboost. 5 spawns in de arena zijn Dodian-testspawns (vondst 1). |
| **Jungle Demon** | `JungleDemon.kt`: id 1443 (2572,9530), a=150 d=160 s=170 hp=350 mg=800 | `npc.mm_demon` | `yanille_dungeon.toml` (0_40_148_12_58 = 2572,9530); extra `boss_area.toml` x7 (1793-1798,4483; 1833,4513) en `lumbridge.toml` (0_50_50_29_14 = 3229,3214, zie vondst 7) | Standaard. | **Yellow key 1545** nodig (`PlayerAttackCombat.kt:28`, ook id 289). Magie 1 op 5: 90% of 110% van maxHit*magic, bij 110% geneest hij zichzelf (`Npc.java:1146`, gfx 377/78). Slayer-taak Duradel. | Ja: `mm_demon.toml` (id 1443) | In enum; `dodian_jungle_demon_kills` | Sleutel-eis (T37), magie + zelfgenezing. `lumbridge.toml` heeft ook een `mm_demon`: nalopen (vondst 7). |
| **Ungadulu** | `Ungadulu.kt`: id 3957 (2889,3424), a=110 d=90 s=80 hp=120 rg=180 | `npc.ungadulu_good` | `taverley.toml` (0_45_53_9_32 = 2889,3424); extra `boss_area.toml` (1838,4515) | Standaard. | Ranged 1 op 4: `ranged`-maxhit, anim 1978, gfx 180 **en `setSnared(-1,5)`** (snare) (`Npc.java:1177`). Slayer-taak Duradel. | Ja: `ungadulu_good.toml` (id 3957) | In enum; `dodian_ungadulu_kills` | Ranged-aanval met snare. |
| **Nechryael** (Dodian-boss) | geen bestand in `npc/`; `Npc.java:117`; SQL id 8 (2698,9773; 3351,3346 z4; arena) | `npc.slayer_nechryael` (boss) en `npc.slayer_nechryael_spawn` (`ardougne.toml`, 14 stuks, NIET de boss) | `boss_area.toml` x2 (13_8 en 48_40) en `kandarin_dungeons.toml` (0_42_152_10_45 = 2698,9773); **let op:** de `_spawn` in Ardougne is een ander NPC | Standaard. | Dodian a140/s130/d140 hp500, respawn 180. Zelfboost 1 op 6 bij attack <= helft: "I HAVE AWAKEN!", +40 op 3 stats (`Npc.java:1229`). Slayer-taak Duradel. | Ja: `slayer_nechryael.toml` (id 8) en `slayer_nechryael_spawn.toml` | In enum (`npc.slayer_nechryael`); de `_spawn` niet | Zelfboost. Controleren of `_spawn` ook in de enum moet (vondst 8). |
| **Ice Queen** | `IceQueen.kt`: id 4922 (2865,9953), a=95 d=115 s=135 hp=285 mg=1200 | `npc.ice_queen` | `white_wolf_mountain.toml` (0_44_155_49_33 = 2865,9953); extra `boss_area.toml` (1838,4518) | Standaard. | Magie 1 op 6, anim 1979, gfx 369 (`Npc.java:1158`). Slayer-taak Duradel. | Ja: `ice_queen.toml` (id 4922) | In enum; `dodian_ice_queen_kills` | Magie-aanval (OSRS-versie vecht anders). |
| **King Black Dragon** | `KingBlackDragon.kt`: id 239 (3315,9376), a=210 d=200 s=250 hp=330 rg=320 mg=1200; `Npc.java:1255` | `npc.king_dragon` | `smoke_dungeon.toml` (0_51_146_51_32 = 3315,9376); extra `boss_area.toml` (1812,4486) | **`content/bosses/kbd`** (`KingBlackDragon.kt` boss-DSL op `npc.king_dragon`, geldt ook voor deze wereldspawn; plus `KingBlackDragonInstance.kt` met regio 9033). | Dodian: 4 adems (vuur, blauw=magie, groen=ranged, wit=melee x1.2), kans 1 op 16 per aanval, nooit een melee-pauze. Het upstream-gevecht heeft eigen aanvallen (melee 0-25, vuur 65, gif, vries, shock). Slayer-taak Duradel. | Ja: `king_dragon.toml` (id 239, o.a. ring of charos en brut dragon full helm met `broadcast = true`) | Via varp (`npc.king_dragon` heeft `varp.total_kbd_kills`) | Gevecht is upstream, niet Dodian; kiezen of dat zo blijft. Spawn bij Dodian-tegel staat. |
| **Head Mourner** | `HeadMourner.kt`: id 5311 (2552,3278), a=132 d=122 s=230 hp=280; SQL: combat 108, hp 486; `Npc.java:1246` | **`npc.recruiter`** (verkeerde mapping, zie vondst 2) | `ardougne.toml` (0_39_51_56_14 = 2552,3278); extra `boss_area.toml` (1848,4512) | Standaard (OSRS-Recruiter is niet aanvalbaar). | 1 op 5 "true damage" (20-80% van maxHit, ignoreert armour), tekst "Get out of my farm!" (`Npc.java:1246`). Slayer-taak Duradel en Mazchna; vraagt combat/magic/ranged 80 (`Slayer.kt:33`). Geen kill-yell. | Ja: `recruiter.toml` (id 5311, "Head Mourners Dodian Drops") op **`npc.recruiter`** | Nee (niet in enum, geen varp) | Mapping rechtzetten naar een aanvalbare NPC (of een eigen NPC), true-damage-aanval. |
| **Black Demon** | geen bestand in `npc/`; SQL id 1432 (2910,9804, hp 570, a173 s133 d169); `Npc.java:1137` | `npc.grandtree_blackdemon` | `taverley_dungeon.toml` (0_45_153_30_12 = 2910,9804); extra `boss_area.toml` (1842,4516) | Standaard. | Magie 1 op 6, anim 69, gfx 381. Dodian-taak Duradel en Vannaka (crystal key 989 nodig om hem als taak te krijgen). Geen kill-yell op Dodian. | Ja: `grandtree_blackdemon.toml` (id 1432) | In enum (staat eigenlijk uit op Dodian); `dodian_black_demon_kills` | Melding-afwijking (vondst 5). |
| **Dagannoth Prime** | `DagannothPrime.kt`: id 2266 (2907,9727), a=180 d=200 s=180 hp=360 rg=250; `Npc.java:1230` | `npc.dagcave_magic_boss` | `taverley_dungeon.toml` (0_45_151_27_63 = 2907,9727); extra `boss_area.toml` x7 (1796-1801,4485; 1838,4521) | Standaard (geen aparte module; upstream heeft geen Dagannoth Kings-gevecht in `content/bosses`). | **Slayer-level 86 nodig** (`CombatPlayerExtensions.kt:29`, "You need a slayer level of 86"). Zelfboost 1 op 5 bij magic <= helft ("Rawr!", +60 attack en magic), en 1 op 5 een ranged-schot (anim 2854, gfx 406) (`Npc.java:1230`). Geen kill-yell. Slayer-taak Duradel. | Ja: `dagcave_magic_boss.toml` (id 2266). Pet: `PetDropsTable.kt` zet `primepet` op deze NPC. | In enum; heeft `total_prime_kills` | Slayer-level-eis (86) en zelfboost/ranged-aanval. Let op: de boss-arena-spawns zijn bij ons 7 stuks. |
| **Dwayne** ("Rock crab boss") | `Dwayne.kt`: id 2261 (2778,3208), a=120 d=150 s=140 hp=340; `Npc.java:129` en `571` | Geen (SQL id 2261 is "Mage_of_Zamorak", niet gespawnd) | **Ontbreekt** | Ontbreekt | Boost: aanvalsrol x1.15 als "enraged" (20 s), aanvalssnelheid 2 i.p.v. 4 (`Npc.java:571,954`). | **Ontbreekt** (geen SQL-regel) | Nee | Zoeken welke OSRS-NPC (rock-crab-achtig, lvl ~140) hem is, spawnen, droptabel nodig uit de live Dodian-database. |
| **TzTok-Jad** (3127) | `TztokJad.kt`: id 3127 (2396,5084), a=480 d=420 s=550 hp=2400 rg=890 mg=620; `Npc.java:460` en `1023` | Geen voor 3127. Wel Dodian-id **2745** ("TzTok-Jad", hp 1120) op `npc.tzhaar_fightcave_swarm_boss` | 2745: `boss_area.toml` (0_28_70_43_27 = 1835,4507) en `tree_gnome_stronghold.toml` (2_38_53_48_36 = 2480,3428 **plane 2**). 3127 bij 2396,5084: **ontbreekt** | Geen script. Er is geen Fight Cave-/Jad-gevecht in `content/` (alleen een `jad`-pet). Standaard NPC-combat. | Multi-target (alle spelers in `damage`), 1 op 6 per aanval een gekozen stijl: magie, ranged of melee (`Npc.java:460-490`). Body blijft 2400 ticks (`TIME_ON_FLOOR`) op de vloer. **4 loot-rolls**, een per speler met schade (`NpcLifecycle.kt:42`, `handleJadLoot`). | **Ontbreekt** (geen SQL-regels voor 3127 of 2745) | Via varp (`tzhaar_fightcave_swarm_boss` heeft `total_jad_kills`; anims zijn `lordmagmus_*` placeholders, zie vondst 6) | Grote taak: spawn 3127, eigen gevecht, drops. |
| **JalTok-Jad** (Dodian 7704) | `JalTokJad.kt`: id 7704 (3326,3333), stats alles 0 (placeholder, "no name") | `npc.inferno_jad_finalwave` | `varrock.toml` (0_51_52_62_5 = 3326,3333) | Geen. Standaard-NPC zonder script. | Geen gedrag op Dodian: alle stats 0. Waarschijnlijk decoratie bij de "Final Boss"-plek (3333,3333). | Geen | Nee | Geen: later bekijken of hij weg moet (vondst 4). |
| **Kalphite Queen** | `KalphiteQueen.kt`: id 4303 (3483,9492), a=180 d=250 s=290 hp=900 rg=240; `Npc.java:490` | Niet gespawnd. Wel twee **gewone** Dodian-"Kalphite_Queen"-NPC's (1158 op 3497,9498 en 1160 op 3495,9490, hp 267, combat 127) als `npc.kalphite_queen` in `kalphite_lair.toml` (0_54_148_39_18 en 0_54_148_41_26); dat zijn niet de bossen | **Ontbreekt** voor de boss (3483,9492) | Ontbreekt (geen KQ-module; `npc.kalphite_queen` heeft geen `killcount_varp`) | Alleen **melee** (`PlayerAttackCombat.kt:20`: "can only be harmed by melee"). **Slayer 88** (`CombatPlayerExtensions.kt:33`). Aanval op 2 doelen tegelijk; 1 op 6 een magische/ranged-straal (gfx 288/6240). Drops rollen via schadepercentage (`NpcLifecycle.kt:49`, `handleNewBossLoot`: tweede doelwit + `chance = 0.1 + dealt/maxHealth`, minstens 15%). | **Ontbreekt** (geen SQL-drops) | Nee | Spawn, melee-only, slayer-eis 88, aanvalspatroon, drops (uit live DB). |
| **Kalphite King** | `KalphiteKing.kt`: id 4304 (1711,9845), a=1 d=250 s=66 hp=900 rg=290 mg=1666; `Npc.java:513` | Niet gespawnd (geen `npc.kalphite_king` in de cache-configs gevonden) | **Ontbreekt** | Ontbreekt | Alleen **ranged** (`PlayerAttackCombat.kt:16`). Slayer 88. Aanval op 2 doelen, 1 op 6 magie (gfx 279-281). Zelfde loot-roll als KQ. | **Ontbreekt** | Nee | Zoeken welke OSRS-NPC hem is (of een eigen), spawn, ranged-only, drops. |
| **Venenatis** | `Venenati.kt`: id 6610 (3220,9933), a=160 d=250 s=170 hp=900 mg=666; `Npc.java:539` ("Spider Queen") | Niet gespawnd. Upstream heeft `npc.venenatis` (cache-config in `npcs.toml:5218`, met `total_venenatis_kills` en HP-balk) | **Ontbreekt** | Standaard. Geen eigen module in `content/bosses`. | Alleen **magie** (`PlayerAttackCombat.kt:12`). Slayer 88. Aanval op 2 doelen: 1 op 6 melee (anim 5327), anders aarde-magie (gfx 164/165). Zelfde loot-roll. | **Ontbreekt** (geen SQL-drops; upstream-droptabel mogelijk aanwezig, niet nagelopen) | Via varp (`total_venenatis_kills` staat in `npcs.toml`) | Spawn, magic-only, slayer-eis 88, drops uit live DB. |
| **Mithril Dragon** | `MithrilDragon.kt`: id 2919, 5 spawns rond (2656-2666, 9820-9832), a=200 d=220 s=230 hp=250; `Npc.java:1118` | `npc.brut_mithril_dragon` | `kandarin_dungeons.toml` x5 (alle 5 Dodian-tegels aanwezig) | Standaard. | Vuuradem 1 op 6 (0-50, anim 82, gfx 438) (`Npc.java:1118`). Slayer-taak (Mazchna en Vannaka, level 83+). Dodian-boss is hij niet. | Ja: `brut_mithril_dragon.toml` (id 2919) | Nee (klopt: geen Dodian-boss) | Niets, behalve de slayer-taak (T17). |
| **Bandit Boss** | `BanditBoss.kt`: id 690 (3177,2987), a=82 d=85 s=110 hp=138 rg=69 mg=69; gebiedsmelding "the Bandit camp." | Niet gespawnd (SQL-id 690 is "Tower_Archer") | **Ontbreekt** | Ontbreekt | Op Dodian een mini-boss met gebiedsmelding (`Npc.java:142`). | **Ontbreekt** | Nee | Spawn en melding; zie vervolgtaak G. |
| **Menaphite Thug Boss** | `MenaphiteThugBoss.kt`: id 3551 (3350,2949), a=75 d=75 s=110 hp=122; gebiedsmelding "the Pollnivneach." | Niet gespawnd | **Ontbreekt** | Ontbreekt | Mini-boss met gebiedsmelding. | **Ontbreekt** | Nee | Spawn en melding (G). |
| **Pollnivneach Bandit Boss** | `PollnivneachBanditBoss.kt`: id 738 (3365,2992), a=75 d=75 s=110 hp=122; SQL-id 738 is "Bartender" (3094,3470) | Niet gespawnd | **Ontbreekt** | Ontbreekt | Mini-boss met gebiedsmelding. | Er is een SQL-droptabel voor id 738 (7 regels), maar die staat op de Bartender, niet geimporteerd als boss-tabel | Nee | Spawn en melding (G). |
| **Ogre Chieftain** | `OgreChieftain.kt`: id 4362, 9 spawns (2571-2584, 9429-9442); stats alles 0 | `npc.ogre_chieftan` | `ogre_enclave.toml` x9 (alle 9 tegels aanwezig) | Standaard. | Geen Dodian-gedrag (SQL: "no name", combat 0, geen hp). Hier cache-stats. Geen boss op Dodian. | Geen (geen SQL-drops) | Nee | Niets. |
| **Final Boss** | `FinalBoss.kt`: id 47, 10 spawns (3172-3236, 9867-9908); stats a0 s1 hp 2; SQL combat 1, hp 2 | `npc.zombie2_rural3` (14 spawns in `varrock_sewers.toml`) en een stuk in `dig_site.toml` rond 3333,3333 | `varrock_sewers.toml` (0_50_154_42_60 e.a. en 0_49_154_36_28 e.a.), 3333,3333 in `dig_site.toml` | Standaard (zombies). | Op Dodian een bijna-dode joke-NPC (hp 2). Hier OSRS-zombies, geen echte "Final Boss". | Geen | Nee | Besluit nodig of dit bij ons iets moet zijn; waarschijnlijk niets. |

## Voorgestelde vervolgtaken

Nummering overlaat ik aan de hoofdchat; de volgorde is een voorstel (van klein naar groot).

| # | Boss(sen) | Wat | Schatting | Model |
|---|---|---|---|---|
| A | Head Mourner | `npc.recruiter` (niet aanvalbaar) vervangen door een aanvalbare NPC of een eigen NPC; spawn (ardougne.toml), drops (`recruiter.toml` hernoemen/omzetten), true-damage-aanval 1 op 5, melding in enum/varp, taakeis combat 80 (T17 heeft de eis). | middel | Sonnet |
| B | Boss-arena (1792-1855,4480-4543) | Beslissen en opruimen: de ~35 arena-spawns in `boss_area.toml` zijn niet meer op Dodian en maken per boss een tweede kopie. Verwijderen (en `lumbridge.toml`-mm_demon nalopen). | klein | Haiku |
| C | Meldingen | `enum.dodian_bosses` gelijktrekken met Dodian: Prime, Black Demon, Abyssal Guardian en Head Mourner melden op Dodian niet; Mithril, Dwayne, bandieten krijgen een eigen melding (Dodian: gebiedsmelding). Ook besluiten of `slayer_nechryael_spawn` meetelt. | klein | Haiku |
| D | San Tojalon, Black Knight Titan, Jungle Demon | Sleutel-eis voor aanvallen in de key-dungeon (red/orange/yellow) en de zelfboosts; valt deels onder T37. | middel | Sonnet |
| E | Dodian-aanvallen (Abyssal Guardian, Ice Queen, Black Demon, Jungle Demon, Ungadulu, Prime, Nechryael, Mithril Dragon) | De speciale aanvallen per boss uit `Npc.java:1105-1290` op OSRS-stats als per-NPC-scripts (boss-DSL of `onNpcAttack`-hook): kans, magie/ranged-gfx, zelfboosts, snare (Ungadulu), zelfgenezing (Jungle Demon). Kiezen: alleen die aanvallen overnemen waar OSRS ze niet al heeft. | groot | Sonnet |
| F | Venenatis, Kalphite Queen, Kalphite King | Spawn bij de Dodian-tegels, stijlbeperking (magic-only / melee-only / ranged-only), slayer-eis 88, aanval op 2 doelen, drops, loot-roll op schade. Eerst gamevals zoeken (KK ontbreekt in de cache-configs). Drops uit de live Dodian-database. | groot | Sonnet |
| G | Bandit Boss, Menaphite Thug Boss, Pollnivneach Bandit Boss, Dwayne | Spawn uit de Kotlin-bestanden, gamevals zoeken, gebiedsmelding ("the Bandit camp." / "the Pollnivneach."), drops waar bekend. | middel | Sonnet |
| H | TzTok-Jad (3127) | Spawn bij 2396,5084, multi-target-gevecht met magie/ranged/melee-keuze, vier loot-rolls, 2400-tick-lijk, drops; Dodian-id 2745 (plane 2) beoordelen. Er is geen Fight Cave-code om op te bouwen. | groot | Sonnet |
| I | King Black Dragon | Beslissen of de upstream-KBD (`content/bosses/kbd`) blijft of Dodians vier adems (1 op 16, vier kleuren, zonder gif/vries) krijgt; spawn en drops staan er al. | klein | Sonnet |
| J | Slayer-eisen | Prime 86, Venenatis/KQ/KK 88 en de eis "Head Mourner 80 voor de taak" (T17) controleren op slayer-level bij aanvallen, niet alleen bij het geven van de taak. | klein | Haiku |

## Losse vondsten

1. **Boss-arena-duplicaten.** `boss_area.toml` (regio 28_70, 189 regels) bevat kopieen van bijna elke
   boss op (1796-1848, 4483-4522). Bron: SQL-spawns met `live = 1` in `2_dodian_default_data.sql`
   (bijv. 4067 op 1801-1805,4486; 2266 op 1796-1801,4485; 1443 op 1793-1798,4483). De nieuwere
   Kotlin-`NpcModule`-bestanden hebben geen enkele spawn daar. Gevolg hier: naast de gewone spawn
   een tweede set (6x Black Knight Titan, 7x Dagannoth Prime, 7x Jungle Demon, enz.). Ook staan er
   bijzondere hp-waarden in de SQL voor arenaspawns (Jungle Demon 4000, Dagannoth Prime 1005,
   Black Knight Titan 842). Taak B.
2. **Head Mourner = `npc.recruiter`.** De droptabel `recruiter.toml` ("Head Mourners Dodian Drops")
   en twee spawns hangen aan de OSRS-Recruiter, een niet-aanvalbare NPC. Dodian-Head Mourner is combat
   108, hp 486 en wordt aangevallen. Vermoedelijk koos de import hem op id/naam. Taak A.
3. **Kalphite_Queen 1158/1160 zijn geen bosses.** De twee `npc.kalphite_queen` in `kalphite_lair.toml`
   zijn gewone Dodian-vijanden met combat 127 en hp 267. De echte KQ (4303) is er niet.
4. **JalTok-Jad (7704) en Final Boss (47).** Beide zijn op Dodian NPC's zonder echte stats; bij ons
   zijn het `npc.inferno_jad_finalwave` (3326,3333) en `npc.zombie2_rural3`. De inferno-Jad zou een
   echte fight kunnen suggereren, maar doet niets.
5. **Meldingen wijken af van Dodian.** `Npc.java:647` meldt geen kill van Prime (2266), Black Demon
   (1432), Head Mourner (5311) en Abyssal Guardian (2585); onze enum meldt Prime, Black Demon en
   Abyssal Guardian wel (en Head Mourner niet). Ons bericht luidt "{npc} has been slain by {speler}
   (Combat {n})" en gaat naar alle spelers; op Dodian ging het via `p.yell` ("System" prefix).
6. **Jad-animaties.** `boss_kills.toml` geeft `npc.tzhaar_fightcave_swarm_boss` de `lordmagmus_*`-anims
   (waarschijnlijk placeholders); er is geen Jad-gedrag, dus de NPC staat nu stil op 1835,4507 (arena)
   en op 2480,3428 plane 2 (Tree Gnome Stronghold).
7. **`lumbridge.toml` heeft een `npc.mm_demon`** (regel 4) dat bij Dodian waarschijnlijk een gewone
   demon is; de Jungle Demon-droptabel en melding hangen aan `npc.mm_demon` en gelden dus voor elk
   exemplaar. Tegel en bron nalopen.
8. **Twee Nechryael-NPC's.** `slayer_nechryael` (boss, SQL id 8) en `slayer_nechryael_spawn` (14 stuks in
   Ardougne): alleen de eerste staat in de melding-enum; de tweede heeft een eigen droptabel. Kloppen
   de 14 spawns met Dodian (de SQL heeft er maar 4 voor id 8)?
9. **Dodian-bossregels leven nergens in data.** De hele stijl-, sleutel- en slayer-controle zit in
   `PlayerAttackCombat.kt` en `CombatPlayerExtensions.kt` als harde id-lijsten. Bij ons bestaat er
   niets van; T37 (sleutels) en T17 (slayer) raken dit, maar de stijlbeperkingen (melee/ranged/magic
   only voor KQ/KK/Venenatis) en de level-eisen (86/88) staan in geen enkele taak.
10. **Sleutel-eis klopt niet met T17.** T17 zegt orange voor San Tojalon en Black Knight Titan, yellow voor
    Jungle Demon. In de code (`PlayerAttackCombat.kt:28-34`): Jungle Demon = **yellow 1545** (naast
    id 289), Black Knight Titan = **orange 1544** (naast mummy 950), San Tojalon = **red 1543**
    (naast fire giant 2075). Voor het geven van de slayer-taak gelden andere sleutels
    (`Slayer.kt`); niet nagelopen.
11. **Drop-conversie lijkt 1-op-1.** Voor de 13 Dodian-bossen met SQL-drops komt het aantal regels
    overeen met de SQL (bijv. KBD 7, Prime 10, Ice Queen 13, Black Demon 13, Ungadulu 12, San
    Tojalon 11), plus een `nothing`-rij voor het resterende gewicht. Er zijn upstream-Kotlin-tabellen
    voor Abyssal Guardian en Black Knight Titan; de override gaat voor volgens `docs/dodian-roadmap.md`.
    Niet getest dat hij ook echt voorgaat.
12. **Bossen zonder SQL-drops.** KQ, KK, Venenatis, Jad (3127), Dwayne, Ogre Chieftain, Final Boss en de
    bandietenbazen hebben geen regels in `uber3_drops`; de drops moeten uit de live Dodian-database
    komen (niet in de repo).
13. **Statverschil.** De SQL en de Kotlin-bestanden verschillen soms flink: KBD hp 500 (SQL) tegen
    330 (Kotlin); Prime hp 300/320 (SQL) tegen 360. Voor de vervolgtaken de **Kotlin**-waarden
    gebruiken als doel (nieuwer), niet de SQL.

## Gecontroleerd

- Spawntegels getoetst: voor de gewone spawns van KBD, Ice Queen, Black Knight Titan, San Tojalon,
  Jungle Demon, Dagannoth Prime, Black Demon, Nechryael, Abyssal Guardian, Ungadulu, Dad, Head Mourner,
  Mithril (5), Ogre Chieftain (9) en JalTok (3326,3333) is de omgerekende tegel in de genoemde
  `.toml` aangetroffen. Voor KQ (3483,9492), KK (1711,9845), Venenatis (3220,9933), Jad (2396,5084),
  Dwayne (2778,3208), Bandit Boss (3177,2987), Menaphite Boss (3350,2949) en Pollnivneach Boss
  (3365,2992) staat in **geen enkel** spawnbestand iets.
- Aanvalsgedrag gelezen in `Npc.java` (r.415-570 en 1105-1290), `PlayerAttackCombat.kt`,
  `CombatPlayerExtensions.kt`, `NpcLifecycle.kt`.
- Niet nagelopen: of de cache een `npc.kalphite_king` heeft; of de Dodian-override de upstream-tabel
  verslaat; en de OSRS-NPC-levels van de gemapte NPC's in de cache (alleen de configs in `npcs.toml`).
