# T14 resultaat: deuren, ladders en ingangen in de Dodian-gebieden

85 csv-regels: **18 gedaan**, 67 overgeslagen (reden per regel hieronder).

Per groep: A (deur met open variant in de cache) 8 regels, B (eigen open variant, loc 64930-64937) 8 regels, C (ladder-config) 2 regels, D (ingang met script) 0 regels.

Nodig na de wijziging: `buildCache` (nieuwe loc-gamevals en pack-configs), daarna een nieuwe `travelReport`.

Open punten: (1) de open varianten in A hebben `option1 = "Close"` (en soms `name`) gekregen; (2) de landing van de Seers-ladder (level 1 naar level 3) en de open stand van de nieuwe poorten moeten in de client worden bekeken.

| Tegel | Loc | Naam | Optie | Wat |
|---|---|---|---|---|
| 2764,3503,1 | `loc.merlinworkshop` | Door | Open | Skipped: quest (Merlin's Crystal: Merlin's workshop / Lady le Faye doors); quests are off (T44). |
| 2595,9657,0 | `loc.ctratgatea` | Gate | Open | Skipped: quest (Clock Tower rat cage gates with levers); quests are off (T44). |
| 2579,9656,0 | `loc.ctratgatec` | Gate | Go-through | Skipped: quest (Clock Tower rat cage gates with levers); quests are off (T44). |
| 2763,3402,0 | `loc.lefayeunopenabledoorl` | Large door | Open | Skipped: quest (Merlin's Crystal: Merlin's workshop / Lady le Faye doors); quests are off (T44). |
| 2763,3401,0 | `loc.lefayeunopenabledoorr` | Large door | Open | Skipped: quest (Merlin's Crystal: Merlin's workshop / Lady le Faye doors); quests are off (T44). |
| 2662,9803,0 | `loc.ikov_mendedleverdoorl` | Gate | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2661,9803,0 | `loc.ikov_mendedleverdoorr` | Gate | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2648,9857,0 | `loc.ikov_trapleverdoor` | Door | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2646,9870,0 | `loc.ikov_firewarriordoor` | Door | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2662,9815,0 | `loc.ikov_dooroffearl` | Gate | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2661,9815,0 | `loc.ikov_dooroffearr` | Gate | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2650,9804,0 | `loc.ikov_darkstairsdown` | Stairs | Climb-down | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2665,9855,0 | `loc.ikov_trapdoor` | Trapdoor | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2665,9849,0 | `loc.ikov_trapdoor` | Trapdoor | Open | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 2682,9849,0 | `loc.ikov_trapladder` | Ladder | Climb-up | Skipped: quest (Temple of Ikov: lever, trap and fear doors, stairs, trapdoor, ladder); quests are off (T44). |
| 3152,3403,0 | `loc.fai_varrock_resting_broken_door` | Door | Open | Done (B, own open variant, loc 64931), `varrock_doors.toml`; plain Open door, copy of the door as open model. |
| 2726,3494,1 | `loc.lockedmetalgatel` | Gate | Open | Skipped: locked gate in the Camelot castle area (King's Ransom), needs the quest/key flow; T44/T37. |
| 2727,3494,1 | `loc.lockedmetalgater` | Gate | Open | Skipped: locked gate in the Camelot castle area (King's Ransom), needs the quest/key flow; T44/T37. |
| 3282,3382,0 | `loc.guidordoor` | Bedroom door | Open | Done (A, door config), `content/areas/city/varrock/pack/.../varrock_doors.toml`; open model `guidordooropen` already in the cache. |
| 2547,3325,1 | `loc.mournerstewdoorup` | Door | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there. |
| 2551,3328,0 | `loc.mournerstewdoor` | Door | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there. |
| 2551,3320,0 | `loc.mournerstewdoor` | Door | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there. |
| 2517,3356,0 | `loc.lathastraining_gatel` | Gate | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there; double gate through the picket-gate script. |
| 2518,3356,0 | `loc.lathastraining_gater` | Gate | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there; double gate through the picket-gate script. |
| 2551,3326,1 | `loc.mournerquaters_gatel` | Gate | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there; double gate through the picket-gate script. |
| 2551,3325,1 | `loc.mournerquaters_gater` | Gate | Open | Done (A, door config), `content/areas/city/ardougne/pack/.../ardougne_mourner_doors.toml`; the cache's open model has no Close op, added there; double gate through the picket-gate script. |
| 2545,3570,0 | `loc.barbariangatel` | Gate | Open | Done (B, own open variant, loc 64932), `content/areas/city/barbarian-village/pack/.../barbarian_village_doors.toml`; picket-gate script (left half). |
| 2545,3569,0 | `loc.barbariangater` | Gate | Open | Done (B, own open variant, loc 64933), `barbarian_village_doors.toml`; picket-gate script (right half). |
| 2593,9490,0 | `loc.lockedguildgatel` | Gate | Open | Skipped: `lockedguildgate` in the Yanille dungeon, a locked gate (key/lockpick flow, T37), no open variant. |
| 2592,9490,0 | `loc.lockedguildgater` | Gate | Open | Skipped: `lockedguildgate` in the Yanille dungeon, a locked gate (key/lockpick flow, T37), no open variant. |
| 2875,2952,0 | `loc.zqshilogateclosedl` | Metal gate | Open | Done (B, own open variant, loc 64934), `content/areas/city/karamja/pack/.../karamja_gates.toml`; picket gate, left half. |
| 2875,2953,0 | `loc.zqshilogateclosedr` | Metal gate | Open | Done (B, own open variant, loc 64935), `karamja_gates.toml`; picket gate, right half. |
| 2867,2953,0 | `loc.zqwoodengateclosed_l` | Wooden gate | Open | Done (B, own open variant, loc 64936), `karamja_gates.toml`; picket gate, left half. |
| 2867,2952,0 | `loc.zqwoodengateclosed_r` | Wooden gate | Open | Done (B, own open variant, loc 64937), `karamja_gates.toml`; picket gate, right half. |
| 2728,3349,0 | `loc.legendsguildgatel` | Gate | Open | Skipped: Legends' Guild entrance, needs quest points (requirement door, T37/T44). |
| 2729,3349,0 | `loc.legendsguildgater` | Gate | Open | Skipped: Legends' Guild entrance, needs quest points (requirement door, T37/T44). |
| 2529,3303,0 | `loc.plaguemanholeclosed` | Manhole | Open | Skipped: quest (Plague City manhole into the sewers); quests are off (T44). |
| 2902,3510,0 | `loc.herodoor_l` | Door | Open | Skipped: Heroes' Guild doors, entry requirements (quests and stats, T37). |
| 2902,3511,0 | `loc.herodoor_r` | Door | Open | Skipped: Heroes' Guild doors, entry requirements (quests and stats, T37). |
| 2931,9690,0 | `loc.dungeonjail` | Door | Open | Skipped: Taverley dungeon cell door (`dungeonjail`), opened with a key; T37. |
| 2931,9694,0 | `loc.dungeonjail` | Door | Open | Skipped: Taverley dungeon cell door (`dungeonjail`), opened with a key; T37. |
| 2634,3323,0 | `loc.combodoor` | Door | Open | Skipped: quest (Tribal Totem, Handelmort Mansion doors with a combination lock/trap); quests are off (T44). |
| 2635,3321,0 | `loc.tribaltotemdoor` | Door | Open | Skipped: quest (Tribal Totem, Handelmort Mansion doors with a combination lock/trap); quests are off (T44). |
| 2598,9468,0 | `loc.enclavecave` | Cave entrance | Enter | Skipped: quest (Watchtower/Ogre Enclave cave entrance); destination region not built, quests off. |
| 2589,9408,0 | `loc.shamangate` | Gate | Open | Skipped: quest (Watchtower: ogre shaman gates); quests are off (T44). |
| 2588,9408,0 | `loc.shamangate2` | Gate | Open | Skipped: quest (Watchtower: ogre shaman gates); quests are off (T44). |
| 2901,3465,0 | `loc.witchbackdoor` | Door | Open | Skipped: Witch's House back door and shed door, key doors of the Witch's House quest (T44/T37). |
| 2934,3463,0 | `loc.witchsheddoor` | Door | Open | Skipped: Witch's House back door and shed door, key doors of the Witch's House quest (T44/T37). |
| 2728,3373,0 | `loc.legendsguilddoorl` | Legends Guild door | Open | Skipped: Legends' Guild entrance, needs quest points (requirement door, T37/T44). |
| 2729,3373,0 | `loc.legendsguilddoorr` | Legends Guild door | Open | Skipped: Legends' Guild entrance, needs quest points (requirement door, T37/T44). |
| 2415,9907,0 | `loc.mm_wallcrack_final_battle_room` | Crack | Enter | Skipped: quest (Monkey Madness II crack); quests are off (T44). |
| 3205,9379,2 | `loc.4d_ladder2` | Ladder | Climb-up | Skipped: ladder on level 2 at 3205,9379 above a rope on level 0 at the same tile; no clear counterpart or floor above, destination unverifiable. |
| 3294,2778,0 | `loc.icthalarins_temple_door` | Door | Open | Skipped: quest (Icthlarin's Little Helper temple door); quests are off (T44). |
| 2440,9426,2 | `loc.ogre_cavedoorr` | Ogre stone door | Open | Skipped: quest (Watchtower/Zogre Flesh Eaters ogre stone doors; the cache has only `_inactive` twins); quests are off (T44). |
| 2441,9433,2 | `loc.ogre_cavedoorr` | Ogre stone door | Open | Skipped: quest (Watchtower/Zogre Flesh Eaters ogre stone doors; the cache has only `_inactive` twins); quests are off (T44). |
| 2441,9426,2 | `loc.ogre_cavedoorl` | Ogre stone door | Open | Skipped: quest (Watchtower/Zogre Flesh Eaters ogre stone doors; the cache has only `_inactive` twins); quests are off (T44). |
| 2442,9433,2 | `loc.ogre_cavedoorl` | Ogre stone door | Open | Skipped: quest (Watchtower/Zogre Flesh Eaters ogre stone doors; the cache has only `_inactive` twins); quests are off (T44). |
| 2542,3327,0 | `loc.mourning_hideout_trap_door` | Trapdoor | Open | Skipped: quest (Mourning's End hideout trapdoor); quests are off (T44). |
| 3144,3452,0 | `loc.fai_varrock_cook_guild_door` | Door | Open | Skipped: Cooking Guild door, needs level 32 and a chef's hat (requirement door, T37). |
| 2441,4381,0 | `loc.chickenquest_chamber_exit` | Rope | Climb-up | Skipped: quest (Chicken Quest chamber, rope and portal); quests are off (T44). |
| 2459,4354,0 | `loc.100_portal_chicken` | Portal | Use | Skipped: quest (Chicken Quest chamber, rope and portal); quests are off (T44). |
| 2891,3463,0 | `loc.poh_taverly_portal` | Portal | Enter | Skipped: house portal (Enter / Home / Build mode); there is no player-owned house in the server, so no destination. |
| 3338,3001,0 | `loc.poh_pollnivneach_portal` | Portal | Enter | Skipped: house portal (Enter / Home / Build mode); there is no player-owned house in the server, so no destination. |
| 2668,3629,0 | `loc.poh_rellekka_portal` | Portal | Enter | Skipped: house portal (Enter / Home / Build mode); there is no player-owned house in the server, so no destination. |
| 2542,3097,0 | `loc.poh_yanille_portal` | null | Enter | Skipped: house portal (Enter / Home / Build mode); there is no player-owned house in the server, so no destination. |
| 2522,3375,0 | `loc.biohazardlooserailing` | Loose Railing | Squeeze-through | Skipped: quest (Biohazard loose railing); quests are off (T44). |
| 2534,3572,0 | `loc.barbassault_recruitment_entrance` | Ladder | Climb-down | Skipped: Barbarian Assault lobby ladder; the minigame is not built and the landing tile near the exit ladder at 2593,5260 cannot be verified here; the return ladder is unhandled too, so players would get stuck. |
| 3265,2784,0 | `loc.contact_barricade` | Gate | Open | Skipped: quest (Contact! / Sophanem gates, Menaphos region); quests are off (T44). |
| 2617,9827,0 | `loc.shadow_maj_crack` | Crack | Enter | Skipped: quest (Shadow of the Storm crack); quests are off (T44). |
| 2523,4777,0 | `loc.macro_evil_bob_portal` | Portal | Enter | Skipped: Evil Bob random event portal; random events are not built. |
| 3261,3446,0 | `loc.vm_barrier_guard_gate` | Gate | Open | Done (B, own open variant, loc 64930), `varrock_doors.toml`; the cache has no open model, so a copy of the gate; single-door script. |
| 2751,3507,2 | `loc.kr_cam_wave_doubledoorr` | Large door | Open | Skipped: quest (King's Ransom, Camelot castle doors/stairs); quests are off (T44). |
| 2751,3508,2 | `loc.kr_cam_wave_doubledoorl` | Large door | Open | Skipped: quest (King's Ransom, Camelot castle doors/stairs); quests are off (T44). |
| 2737,3469,0 | `loc.kr_courthouse_stairs_top` | Stairs | Climb-down | Skipped: quest (King's Ransom, Camelot castle doors/stairs); quests are off (T44). |
| 2715,3472,1 | `loc.favour_seer_ladder` | Ladder | Climb-up | Done (C, ladder config), `content/areas/city/seers-village/pack/.../seers_ladders.toml`; `content.ladder_up` with `translate_level` 2 (level 1 to the roof trapdoor on level 3, same tile). Landing tile above not checkable without a client. |
| 2715,3472,3 | `loc.favour_roof_trapdoor` | Trapdoor | Climb-down | Done (C, ladder config), `content/areas/city/seers-village/pack/.../seers_ladders.toml`; `content.ladder_down` with `translate_level` -2. |
| 3174,9901,0 | `loc.gb_moss_door_in` | Gate | Open | Skipped: Bryophyta's lair gate, needs the moss giant key (key door, T37/T22-D). |
| 3304,3369,0 | `loc.baw_fencegate_l` | Gate | Open | Skipped: quest (baw_* fence gates around the quest beehive/crate area near 3304,3369); quests are off (T44). |
| 3304,3370,0 | `loc.baw_fencegate_r` | Gate | Open | Skipped: quest (baw_* fence gates around the quest beehive/crate area near 3304,3369); quests are off (T44). |
| 2957,9736,0 | `loc.fai_death_crypt_exit` | Stairs | Climb | Skipped: `fai_death_crypt_exit` stairs with a single `Climb` op and no matching stair on another level within reach; destination unverifiable. |
| 2581,9852,0 | `loc.lotg_goblin_staircase` | Stairs | Climb-down | Skipped: quest (Land of the Goblins staircase); quests are off (T44). |
| 3283,2809,0 | `loc.sophanem_gate_left` | Gate | Open | Skipped: quest (Contact! / Sophanem gates, Menaphos region); quests are off (T44). |
| 3284,2809,0 | `loc.sophanem_gate_right` | Gate | Open | Skipped: quest (Contact! / Sophanem gates, Menaphos region); quests are off (T44). |
| 3322,2761,0 | `loc.sophanem_gate_small` | Gate | Open | Skipped: quest (Contact! / Sophanem gates, Menaphos region); quests are off (T44). |
| 3259,3400,0 | `loc.vmq1_bandit_door` | Door | Open | Skipped: quest (Varrock Museum quest bandit door, open model `vmq1_bandit_door_open` exists); quests are off (T44). |
