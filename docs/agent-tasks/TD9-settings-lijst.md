# TD9 lijst: alle settings uit de cache

Gegenereerd uit de cache-structs (via een tijdelijke integratietest die `Settings.categories` uitprintte, daarna verwijderd). Bron: `Settings.categories` (`settings_search_categories`); `settings_non_search_categories` bevat exact dezelfde 541 structs in dezelfde volgorde, dus de lijst is dubbel te lezen maar levert niets extra op.

Totaal 541 structs: 483 met een echt setting-id en 58 zonder id (`-1`: kopjes `DUNNO`, uitlegtekst `TEXT`, `NOT_USED`-tussenstukken).

Kolommen: `row` = er staat een `settings_configs`-dbrow voor (`SettingConfigs.kt`) met het varbit/varp in de kolom `var`; `D/M` = vlag desktop / mobile; `iron` = alleen ironman, `nonIron` = alleen niet-ironman; `custom` = `hasCustomCheck` (cs2 roept `settings_custom_check` aan om de rij te tonen of te verbergen); `league` = `league_world_only`; `leagueEC` = `league_world_enhanced_client_only`.

## Aantal per type (alle 541 structs)

| type | aantal |
|---|---|
| CHECKBOX | 308 |
| DROPDOWN | 56 |
| COLOUR_PICKER | 50 |
| DUNNO | 45 |
| BUTTON | 25 |
| INPUT | 18 |
| KEYBIND | 14 |
| SLIDER | 10 |
| TEXT | 8 |
| NOT_USED | 5 |
| INPUT_LIST | 2 |

## Settings zonder `settings_configs`-rij

59 echte ids. De spec noemde 57; dit is de volledige lijst volgens de cache. De spec-ids 52, 78, 211 en 440 staan niet in de categorielijsten (geen struct), daarom ontbreken ze hier. Nieuw t.o.v. de spec: 502-507 en 999 (en de spec-ids 12 t/m 495-499 staan hier volledig). Per id wat de client-cs2 ermee doet (gelezen in `[proc,settings_get_*]`, `settings_set_dropdown` en `settings_slider_choose_*` uit osrs-dumps):

| id | naam | type | categorie | wat ermee gebeurt |
|---|---|---|---|---|
| 12 | Game client layout | DROPDOWN | Interfaces | Client-venstermodus (`getwindowmode`). Server: `ifMoveTop` in `DisplaySettingsScript`. Geen varp. |
| 14 | Camera zoom distance | SLIDER | Display | Camerazoom-slider, puur client (`settings_camera_zoom_slider_click`). |
| 15 | Screen Brightness | SLIDER | Display | Helderheid, client (`setdeviceoption`). |
| 30 | Music volume | SLIDER | Audio | Muziekvolume. Afgehandeld in `AudioSettingsScript`. |
| 31 | Sound effects volume | SLIDER | Audio | Geluidseffectenvolume. Idem. |
| 32 | Area sounds volume | SLIDER | Audio | Gebiedsgeluiden. Idem. |
| 44 | Friend Login/Logout messages | DROPDOWN | Chat | Friend login/logout-berichten. Client leest varbit `loginlogout_setting` (2 bits, basevar chat_filter_assist_2) en `loginlogout_permanent`. Nu een rij (zie Taak E). |
| 45 | Limit framerate | DROPDOWN | Display | FPS-limiet, client (`settings_set_fps_limit_from_dropdown_index`). |
| 53 | Deadzone adjuster | SLIDER | Interfaces | Deadzone-slider, alleen mobiel, client (`settings_deadsides_op`). |
| 58 | Restore default keybinds | BUTTON | Controls | Reset keybinds, afgehandeld (`ResetKeybinds`). |
| 74 | Disable tablet warnings | BUTTON | Warnings | Knop 'Disable tablet warnings' (varps van die waarschuwingen). Niet afgehandeld, zie hieronder. |
| 75 | Enable tablet warnings | BUTTON | Warnings | Knop 'Enable tablet warnings'. Idem. |
| 76 | Disable Wilderness teleport warnings | BUTTON | Warnings | Knop 'Disable Wilderness teleport warnings'. Idem. |
| 77 | Enable Wilderness teleport warnings | BUTTON | Warnings | Knop 'Enable Wilderness teleport warnings'. Idem. |
| 79 | Interface scaling | DROPDOWN | Interfaces | Interface scaling dropdown (`settings_interface_scaling_dropdown`), client-device. |
| 80 | Reset interface scaling | BUTTON | Interfaces | Reset interface scaling, client. |
| 107 | Reset opaque chat colours | BUTTON | Chat | Reset opaque chat colours, afgehandeld. |
| 108 | Reset transparent chat colours | BUTTON | Chat | Reset transparent chat colours. NIET afgehandeld (geen `confirmationSettings`-regel). |
| 109 | Reset split chat colours | BUTTON | Chat | Reset split chat colours, afgehandeld. |
| 117 | Clear your highlighted tiles | BUTTON | Activities | Clear highlighted tiles. Knop, cs2 (`custom` vlag). Geen server nodig of onbekend. |
| 148 | Display modified stats overlay | CHECKBOX | Interfaces | Display modified stats overlay. Checkbox, client leest/zet varbit `stat_boosts_hud_hidden` (`settings_stat_boosts_hud_hidden_toggle`). Nu een rij. |
| 167 | Restore Minimap zoom | BUTTON | Interfaces | Restore minimap zoom, client. |
| 168 | View distance | SLIDER | Display | View distance (draw distance), client. |
| 169 | Interface scaling mode | DROPDOWN | Interfaces | Interface scaling mode, client (`setdeviceoption ui_quality`). |
| 228 | Reset quest list text colours | BUTTON | Interfaces | Reset quest list text colours, afgehandeld. |
| 267 | Clear your highlighted NPCs | BUTTON | Activities | Clear highlighted NPCs. Idem. |
| 310 | Minimap - Zoom level | SLIDER | Interfaces | Minimap zoom-slider, client. |
| 315 | Level-up pop-up notifications | DROPDOWN | Interfaces | Level-up pop-ups, afgehandeld met twee varbits in `SettingUtils.setDropdown`. |
| 318 | Anti-aliasing | DROPDOWN | Display | Anti-aliasing, client (`settings_anti_aliasing`). |
| 319 | Master volume | SLIDER | Audio | Mastervolume. Idem. |
| 341 | Reset all settings | BUTTON | Popout | Reset all settings. Knop; geen handler (`ConfirmationAction` ontbreekt). |
| 342 | Clear all tracked loot | BUTTON | Popout | Clear all tracked loot. Alleen enhanced client / loot tracker, geen server. |
| 345 | Loot Tracker - Item ignore list | INPUT_LIST | Popout | Loot tracker item ignore list (INPUT_LIST), enhanced client. |
| 349 | Loot Tracker - Source ignore list | INPUT_LIST | Popout | Loot tracker source ignore list (INPUT_LIST), enhanced client. |
| 351 | Convert save to beta worlds | BUTTON | Gameplay | Convert save to beta worlds. Beta-wereld, niet van toepassing. |
| 361 | Reset beta world save | BUTTON | Gameplay | Reset beta world save. Beta-wereld, niet van toepassing. |
| 393 | Minimenu spacing | SLIDER | Interfaces | Minimenu spacing slider, client (`%settings_minimenu_spacing`). |
| 395 | Reset minimenu spacing | BUTTON | Interfaces | Reset minimenu spacing, client. |
| 407 | Restore Minimenu reordering | BUTTON | Interfaces | Restore minimenu reordering, client. |
| 411 | Vibration type | DROPDOWN | Controls | Vibration type, mobiel, client. |
| 412 | Hotkey settings | BUTTON | Controls | Hotkey settings, opent `hotkey_settings_new`. Geen server. |
| 438 | AFK logout timer | DROPDOWN | Gameplay | AFK-logout timer, client (`setdeviceoption afk_timeout`). |
| 468 | Reset volume sliders to default | BUTTON | Audio | Reset volume sliders, afgehandeld. |
| 489 | Reset music player text colours | BUTTON | Interfaces | Reset music player text colours. NIET afgehandeld. |
| 490 | Wipe custom music playlist 1 | BUTTON | Audio | Wipe playlist 1, `NoOp`. |
| 491 | Wipe custom music playlist 2 | BUTTON | Audio | Wipe playlist 2, `NoOp`. |
| 492 | Wipe custom music playlist 3 | BUTTON | Audio | Wipe playlist 3, `NoOp`. |
| 495 | Max foreground FPS | DROPDOWN | Display | Max foreground FPS, client. |
| 496 | Max background FPS | DROPDOWN | Display | Max background FPS, client. |
| 497 | VSync | DROPDOWN | Display | VSync, client. |
| 498 | Anisotropic filtering | DROPDOWN | Display | Anisotropic filtering, client. |
| 499 | Game render scaling | DROPDOWN | Display | Game render scaling, client. |
| 502 | Renderer option | DROPDOWN | Display | Renderer option, client. |
| 503 | Farming compost overlay | CHECKBOX | Activities | Farming compost overlay. Client toggelt varbit `farming_patch_overlay_enabled`. Nu een rij. |
| 504 | Farming compost overlay text colour | COLOUR_PICKER | Activities | Kleur voor de compost overlay. Client leest varp `settings_farming_patch_overlay_colour` (waarde = kleur+1). Nu een rij. |
| 505 | Show quest rating prompts | CHECKBOX | Interfaces | Quest-rating prompts uit. Varbit `settings_disable_quest_rating_prompts`, en de client zet daarnaast `settings_quest_rating_prompts_ever_changed=1`. Nu een rij plus speciale case. |
| 506 | Drift net fishing ignore bank confirmation | CHECKBOX | Warnings | Drift net fishing confirmation overslaan. Varbit `fossil_driftnet_confirm_skip`. Nu een rij. |
| 507 | Hardcore Worlds death broadcast minimum level | INPUT | Chat | Hardcore death broadcast minimum level (INPUT). Varbit `settings_hardcore_broadcast_level`. Nu een rij (0..126 is een aanname). |
| 999 | Dev example | DROPDOWN | Display | Dev example dropdown, development; niet tonen. |

## Alle echte ids

| id | naam | type | categorie | row | var | D | M | iron | nonIron | custom | league | leagueEC |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| 1 | Chat box scrollbar position | DROPDOWN | Interfaces | x | varbit 6374 | x |  |  |  |  |  |  |
| 2 | Transparent side panel | CHECKBOX | Interfaces | x | varbit 4609 | x |  |  |  |  |  |  |
| 3 | Show the remaining XP for a level in the stats panel | CHECKBOX | Interfaces | x | varbit 4181 | x |  |  |  |  |  |  |
| 4 | Show prayer tooltips | CHECKBOX | Interfaces | x | varbit 5711 | x |  |  |  |  |  |  |
| 5 | Hitsplat tinting | CHECKBOX | Activities | x | varbit 10236 |  |  |  |  |  |  |  |
| 6 | Show special attack tooltip | CHECKBOX | Interfaces | x | varbit 5712 | x |  |  |  |  |  |  |
| 7 | Hide roofs | CHECKBOX | Display | x | varbit 12378 |  |  |  |  |  |  |  |
| 8 | Show data orbs | CHECKBOX | Interfaces | x | varbit 4084 | x |  |  |  |  |  |  |
| 9 | Show Wiki entity lookup | CHECKBOX | Interfaces | x | varbit 10113 |  |  |  |  |  |  |  |
| 10 | Show boss health overlay | CHECKBOX | Activities | x | varbit 12389 |  |  |  |  |  |  |  |
| 11 | Transparent chatbox | CHECKBOX | Interfaces | x | varbit 4608 | x |  |  |  |  |  |  |
| 12 | Game client layout | DROPDOWN | Interfaces |  |  | x |  |  |  |  |  |  |
| 13 | Scroll wheel can change zoom distance | CHECKBOX | Display | x | varbit 6357 |  |  |  |  |  |  |  |
| 14 | Camera zoom distance | SLIDER | Display |  |  |  |  |  |  |  |  |  |
| 15 | Screen Brightness | SLIDER | Display |  |  |  |  |  |  |  |  |  |
| 16 |  | KEYBIND | Controls | x | varbit 4675 |  |  |  |  |  |  |  |
| 17 |  | KEYBIND | Controls | x | varbit 4680 |  |  |  |  |  |  |  |
| 18 |  | KEYBIND | Controls | x | varbit 4686 |  |  |  |  |  |  |  |
| 19 |  | KEYBIND | Controls | x | varbit 4676 |  |  |  |  |  |  |  |
| 20 |  | KEYBIND | Controls | x | varbit 4682 |  |  |  |  |  |  |  |
| 21 |  | KEYBIND | Controls | x | varbit 4687 |  |  |  |  |  |  |  |
| 22 |  | KEYBIND | Controls | x | varbit 4677 |  |  |  |  |  |  |  |
| 23 |  | KEYBIND | Controls | x | varbit 4684 |  |  |  |  |  |  |  |
| 24 |  | KEYBIND | Controls | x | varbit 4683 |  |  |  |  |  |  |  |
| 25 |  | KEYBIND | Controls | x | varbit 4678 |  |  |  |  |  |  |  |
| 26 |  | KEYBIND | Controls | x | varbit 6517 |  |  |  |  |  |  |  |
| 27 |  | KEYBIND | Controls | x | varbit 4688 |  |  |  |  |  |  |  |
| 28 |  | KEYBIND | Controls | x | varbit 4679 |  |  |  |  |  |  |  |
| 29 |  | KEYBIND | Controls | x | varbit 4689 |  |  |  |  |  |  |  |
| 30 | Music volume | SLIDER | Audio |  |  |  |  |  |  |  |  |  |
| 31 | Sound effects volume | SLIDER | Audio |  |  |  |  |  |  |  |  |  |
| 32 | Area sounds volume | SLIDER | Audio |  |  |  |  |  |  |  |  |  |
| 33 | Music unlock message | CHECKBOX | Audio | x | varbit 10078 |  |  |  |  |  |  |  |
| 34 | Show chat effects | CHECKBOX | Chat | x | varp 171 |  |  |  |  |  |  |  |
| 35 | Split friends private chat | CHECKBOX | Chat | x | varp 287 |  |  |  |  |  |  |  |
| 36 | Hide private chat when the chatbox is hidden | CHECKBOX | Chat | x | varbit 4089 |  |  |  |  |  |  |  |
| 37 | Enable profanity filter | CHECKBOX | Gameplay | x | varp 1074 |  |  |  |  |  |  |  |
| 38 | Loot drop notifications | CHECKBOX | Chat | x | varbit 5399 |  |  |  |  |  |  |  |
| 39 | Minimum item value needed for loot notification | INPUT | Chat | x | varbit 5400 |  |  |  |  |  |  |  |
| 40 | Untradeable loot notifications | CHECKBOX | Chat | x | varbit 5402 |  |  |  |  |  |  |  |
| 41 | Filter out boss kill-count with spam-filter | CHECKBOX | Chat | x | varbit 4930 |  |  |  |  |  |  |  |
| 42 | Drop item warning | CHECKBOX | Warnings | x | varbit 5411 |  |  |  |  |  |  |  |
| 43 | Minimum item value needed for drop item warning | INPUT | Warnings | x | varbit 5412 |  |  |  |  |  |  |  |
| 44 | Friend Login/Logout messages | DROPDOWN | Chat |  |  |  |  |  |  |  |  |  |
| 45 | Limit framerate | DROPDOWN | Display |  |  |  | x |  |  |  |  |  |
| 46 | Click through transparent chatbox | CHECKBOX | Interfaces | x | varbit 2570 |  |  |  |  |  |  |  |
| 47 | Show the Store button on mobile | CHECKBOX | Interfaces | x | varbit 13036 |  | x |  |  |  |  |  |
| 48 | Single mouse button mode | CHECKBOX | Controls | x | varp 170 |  |  |  |  |  |  |  |
| 49 | Middle mouse button controls the camera | CHECKBOX | Controls | x | varbit 4134 | x |  |  |  |  |  |  |
| 50 | Move follower options lower down | CHECKBOX | Controls | x | varbit 5599 |  |  |  |  |  |  |  |
| 51 | Shift click to drop items | CHECKBOX | Controls | x | varbit 11556 | x |  |  |  |  |  |  |
| 53 | Deadzone adjuster | SLIDER | Interfaces |  |  |  | x |  |  | x |  |  |
| 54 | Modern Layout - Side panel can be closed by the hotkeys | CHECKBOX | Controls | x | varbit 4611 | x |  |  |  |  |  |  |
| 55 | Player Attack options | DROPDOWN | Controls | x | varp 1107 |  |  |  |  |  |  |  |
| 56 | NPC Attack options | DROPDOWN | Controls | x | varp 1306 |  |  |  |  |  |  |  |
| 57 | Esc closes the current interface | CHECKBOX | Controls | x | varbit 4681 | x |  |  |  |  |  |  |
| 58 | Restore default keybinds | BUTTON | Controls |  |  |  |  |  |  |  |  |  |
| 59 | Accept aid | CHECKBOX | Gameplay | x | varbit 4180 |  |  |  | x |  |  |  |
| 60 | Show warning when casting: Teleport to Target | CHECKBOX | Warnings | x | varbit 236 |  |  |  |  |  |  |  |
| 61 | Show warning when casting: Dareeyak Teleport | CHECKBOX | Warnings | x | varbit 6284 |  |  |  |  |  |  |  |
| 62 | Show warning when casting: Carrallanger Teleport | CHECKBOX | Warnings | x | varbit 6285 |  |  |  |  |  |  |  |
| 63 | Show warning when casting: Annakarl Teleport | CHECKBOX | Warnings | x | varbit 6286 |  |  |  |  |  |  |  |
| 64 | Show warning when casting: Ghorrock Teleport | CHECKBOX | Warnings | x | varbit 6287 |  |  |  |  |  |  |  |
| 65 | Casting Alchemy spells on untradeable items always triggers  | CHECKBOX | Warnings | x | varbit 6092 |  |  |  |  |  |  |  |
| 66 | Minimum item value needed for Alchemy spells warning | INPUT | Warnings | x | varbit 6091 |  |  |  |  |  |  |  |
| 67 | Show warning when using tablet: Ice Plateau | CHECKBOX | Warnings | x | varbit 2323 |  |  |  |  |  |  |  |
| 68 | Show warning when using tablet: Cemetery | CHECKBOX | Warnings | x | varbit 2322 |  |  |  |  |  |  |  |
| 69 | Show warning when using tablet: Wilderness Crabs | CHECKBOX | Warnings | x | varbit 3932 |  |  |  |  |  |  |  |
| 70 | Show warning when using tablet: Dareeyak | CHECKBOX | Warnings | x | varbit 3930 |  |  |  |  |  |  |  |
| 71 | Show warning when using tablet: Carrallanger | CHECKBOX | Warnings | x | varbit 2325 |  |  |  |  |  |  |  |
| 72 | Show warning when using tablet: Annakarl | CHECKBOX | Warnings | x | varbit 2324 |  |  |  |  |  |  |  |
| 73 | Show warning when using tablet: Ghorrock | CHECKBOX | Warnings | x | varbit 3931 |  |  |  |  |  |  |  |
| 74 | Disable tablet warnings | BUTTON | Warnings |  |  |  |  |  |  |  |  |  |
| 75 | Enable tablet warnings | BUTTON | Warnings |  |  |  |  |  |  |  |  |  |
| 76 | Disable Wilderness teleport warnings | BUTTON | Warnings |  |  |  |  |  |  |  |  |  |
| 77 | Enable Wilderness teleport warnings | BUTTON | Warnings |  |  |  |  |  |  |  |  |  |
| 79 | Interface scaling | DROPDOWN | Interfaces |  |  |  |  |  |  |  |  |  |
| 80 | Reset interface scaling | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 81 | Last Man Standing fog colour | DROPDOWN | Activities | x | varbit 11865 |  |  |  |  |  |  |  |
| 82 | Enable precise timing | CHECKBOX | Chat | x | varbit 11866 |  |  |  |  |  |  |  |
| 83 | Enable separating hours | CHECKBOX | Chat | x | varbit 11890 |  |  |  |  |  |  |  |
| 84 | Food/Potions can form supply piles on death | CHECKBOX | Gameplay | x | varbit 11893 |  |  |  |  |  |  |  |
| 85 | Collection log - New addition notification | CHECKBOX | Chat | x | varbit 11959 |  |  |  |  |  |  |  |
| 86 | Modern Layout - Side panel visual appearance | DROPDOWN | Interfaces | x | varbit 12135 |  |  |  |  |  |  |  |
| 87 | Public chat | COLOUR_PICKER | Chat | x | varp 2992 | x |  |  |  |  |  |  |
| 88 | Public chat | COLOUR_PICKER | Chat | x | varp 3000 |  |  |  |  |  |  |  |
| 89 | Private chat | COLOUR_PICKER | Chat | x | varp 2993 | x |  |  |  |  |  |  |
| 90 | Private chat | COLOUR_PICKER | Chat | x | varp 3001 |  |  |  |  |  |  |  |
| 91 | Private chat | COLOUR_PICKER | Chat | x | varp 3008 |  |  |  |  |  |  |  |
| 92 | Auto chat | COLOUR_PICKER | Chat | x | varp 2994 | x |  |  |  |  |  |  |
| 93 | Auto chat | COLOUR_PICKER | Chat | x | varp 3002 |  |  |  |  |  |  |  |
| 94 | Broadcast | COLOUR_PICKER | Chat | x | varp 2995 | x |  |  |  |  |  |  |
| 95 | Broadcast | COLOUR_PICKER | Chat | x | varp 3003 |  |  |  |  |  |  |  |
| 96 | Broadcast | COLOUR_PICKER | Chat | x | varp 3009 |  |  |  |  |  |  |  |
| 97 | Friend chat | COLOUR_PICKER | Chat | x | varp 2996 | x |  |  |  |  |  |  |
| 98 | Friend chat | COLOUR_PICKER | Chat | x | varp 3004 |  |  |  |  |  |  |  |
| 99 | Clan chat | COLOUR_PICKER | Chat | x | varp 2997 | x |  |  |  |  |  |  |
| 100 | Clan chat | COLOUR_PICKER | Chat | x | varp 3005 |  |  |  |  |  |  |  |
| 101 | Incoming trade request | COLOUR_PICKER | Chat | x | varp 2998 | x |  |  |  |  |  |  |
| 102 | Incoming trade request | COLOUR_PICKER | Chat | x | varp 3006 |  |  |  |  |  |  |  |
| 103 | Incoming challenge request | COLOUR_PICKER | Chat | x | varp 2999 | x |  |  |  |  |  |  |
| 104 | Incoming challenge request | COLOUR_PICKER | Chat | x | varp 3007 |  |  |  |  |  |  |  |
| 105 | Guest clan chat | COLOUR_PICKER | Chat | x | varp 3060 | x |  |  |  |  |  |  |
| 106 | Guest clan chat | COLOUR_PICKER | Chat | x | varp 3061 |  |  |  |  |  |  |  |
| 107 | Reset opaque chat colours | BUTTON | Chat |  |  | x |  |  |  |  |  |  |
| 108 | Reset transparent chat colours | BUTTON | Chat |  |  |  |  |  |  |  |  |  |
| 109 | Reset split chat colours | BUTTON | Chat |  |  |  |  |  |  |  |  |  |
| 110 | Music area type | DROPDOWN | Audio | x | varbit 12233 |  |  |  |  |  |  |  |
| 111 | Show normal health overlay | CHECKBOX | Activities | x | varbit 12390 |  |  |  |  |  |  |  |
| 112 | Tile highlighting | CHECKBOX | Activities | x | varbit 12342 | x |  |  |  |  |  |  |
| 113 | Tile highlight colour | COLOUR_PICKER | Activities | x | varp 3108 |  |  |  |  |  |  |  |
| 114 | Show mouseover tooltips | CHECKBOX | Interfaces | x | varbit 12344 | x |  |  |  |  |  |  |
| 115 | Anti Drag | CHECKBOX | Controls | x | varbit 12345 | x |  |  |  |  |  |  |
| 116 | Data orbs - Regeneration indicators | CHECKBOX | Activities | x | varbit 12346 |  |  |  |  |  |  |  |
| 117 | Clear your highlighted tiles | BUTTON | Activities |  |  |  |  |  |  |  |  |  |
| 118 | Chambers of Xeric helper | CHECKBOX | Activities | x | varbit 12347 |  |  |  |  |  |  |  |
| 119 | Chat timestamps | DROPDOWN | Chat | x | varbit 12384 |  |  |  |  |  |  |  |
| 120 | Fishing spot indicators | CHECKBOX | Activities | x | varbit 12349 |  |  |  |  |  |  |  |
| 121 | Fishing spot indicators - Tools only | CHECKBOX | Activities | x | varbit 12350 |  |  |  |  |  |  |  |
| 122 | Fishing spot indicators - Mouse over tooltip | CHECKBOX | Activities | x | varbit 12351 | x |  |  |  |  |  |  |
| 123 | Show attack style | CHECKBOX | Interfaces | x | varbit 12352 |  |  |  |  |  |  |  |
| 124 | Display buff bar | CHECKBOX | Interfaces | x | varbit 9528 |  |  |  |  |  |  |  |
| 125 | Home teleport cooldown | CHECKBOX | Interfaces | x | varbit 12353 |  |  |  |  |  |  |  |
| 126 | Minigame teleport cooldown | CHECKBOX | Interfaces | x | varbit 12354 |  |  |  |  |  |  |  |
| 127 | Display Relics | CHECKBOX | Leagues | x | varbit 12383 |  |  |  |  |  | x |  |
| 128 | Tooltips for buffs | CHECKBOX | Interfaces | x | varbit 9529 |  |  |  |  |  |  | x |
| 129 | Teleport block duration | CHECKBOX | Interfaces | x | varbit 12355 |  |  |  |  |  |  |  |
| 130 | Charge buff duration | CHECKBOX | Interfaces | x | varbit 12356 |  |  |  |  |  |  |  |
| 131 | Godwars altar cooldown | CHECKBOX | Interfaces | x | varbit 12357 |  |  |  |  |  |  |  |
| 132 | Dragonfire and wyvern shields cooldown | CHECKBOX | Interfaces | x | varbit 12358 |  |  |  |  |  |  |  |
| 133 | Imbued heart cooldown | CHECKBOX | Interfaces | x | varbit 12359 |  |  |  |  |  |  |  |
| 134 | Vengeance cooldown | CHECKBOX | Interfaces | x | varbit 12360 |  |  |  |  |  |  |  |
| 135 | Vengeance active | CHECKBOX | Interfaces | x | varbit 12361 |  |  |  |  |  |  |  |
| 136 | Stamina duration | CHECKBOX | Interfaces | x | varbit 12362 |  |  |  |  |  |  |  |
| 137 | Prayer enhance duration | CHECKBOX | Interfaces | x | varbit 12363 |  |  |  |  |  |  |  |
| 138 | Overload duration | CHECKBOX | Interfaces | x | varbit 12364 |  |  |  |  |  |  |  |
| 139 | Magic imbue duration | CHECKBOX | Interfaces | x | varbit 12365 |  |  |  |  |  |  |  |
| 140 | Abyssal sire stun duration | CHECKBOX | Interfaces | x | varbit 12366 |  |  |  |  |  |  |  |
| 141 | Freeze/Entangled duration | CHECKBOX | Interfaces | x | varbit 12367 |  |  |  |  |  |  |  |
| 142 | Staff of the dead special duration | CHECKBOX | Interfaces | x | varbit 12368 |  |  |  |  |  |  |  |
| 143 | Divine potion durations | CHECKBOX | Interfaces | x | varbit 12369 |  |  |  |  |  |  |  |
| 144 | Antifire potion durations | CHECKBOX | Interfaces | x | varbit 12370 |  |  |  |  |  |  |  |
| 145 | Anti-venom and poison potion durations | CHECKBOX | Interfaces | x | varbit 12371 |  |  |  |  |  |  |  |
| 146 | Always on top | CHECKBOX | Display | x | varbit 12372 | x |  |  |  |  |  |  |
| 147 | Show mouseover text | CHECKBOX | Interfaces | x | varbit 10035 | x |  |  |  |  |  |  |
| 148 | Display modified stats overlay | CHECKBOX | Interfaces |  |  |  |  |  |  |  |  |  |
| 149 | Show tooltips for modified stat overlays | CHECKBOX | Interfaces | x | varbit 12374 |  |  |  |  |  |  |  |
| 150 | Number of modified stats to show | DROPDOWN | Interfaces | x | varbit 12375 |  |  |  |  |  |  |  |
| 151 | Display relative stat value | CHECKBOX | Interfaces | x | varbit 12376 |  |  |  |  |  |  |  |
| 152 | Corruption active and duration | CHECKBOX | Interfaces | x | varbit 12405 |  |  |  |  |  |  |  |
| 153 | Mark of Darkness active | CHECKBOX | Interfaces | x | varbit 12406 |  |  |  |  |  |  |  |
| 154 | Shadow Veil active and duration | CHECKBOX | Interfaces | x | varbit 12407 |  |  |  |  |  |  |  |
| 155 | Death Charge active and duration | CHECKBOX | Interfaces | x | varbit 12408 |  |  |  |  |  |  |  |
| 156 | Ward of Arceuus active and duration | CHECKBOX | Interfaces | x | varbit 12409 |  |  |  |  |  |  |  |
| 157 | Resurrection active and duration | CHECKBOX | Interfaces | x | varbit 12410 |  |  |  |  |  |  |  |
| 159 | Combat Achievement Tasks - Completion popup | CHECKBOX | Interfaces | x | varbit 12455 |  |  |  |  |  |  |  |
| 160 | Combat Achievement Tasks - Repeat completion | CHECKBOX | Chat | x | varbit 12456 |  |  |  |  |  |  |  |
| 161 | Combat Achievement Tasks - Failure | CHECKBOX | Chat | x | varbit 12454 |  |  |  |  |  |  |  |
| 162 | Combat Achievement Tasks - Repeat failure | CHECKBOX | Chat | x | varbit 12454 |  |  |  |  |  |  |  |
| 163 | Agility helper | CHECKBOX | Activities | x | varbit 12379 |  |  |  |  |  |  |  |
| 164 | Highlight Agility obstacles | CHECKBOX | Activities | x | varbit 12380 |  |  |  |  |  |  |  |
| 165 | Highlight Agility shortcuts | DROPDOWN | Activities | x | varbit 13135 |  |  |  |  |  |  |  |
| 166 | Enable Minimap zoom | CHECKBOX | Interfaces | x | varbit 12983 |  |  |  |  |  |  |  |
| 167 | Restore Minimap zoom | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 168 | View distance | SLIDER | Display |  |  |  |  |  |  |  |  |  |
| 169 | Interface scaling mode | DROPDOWN | Interfaces |  |  | x |  |  |  |  |  |  |
| 170 | Remaining ammo | CHECKBOX | Interfaces | x | varbit 12985 |  |  |  |  |  |  |  |
| 171 | Collection log - New addition popup | CHECKBOX | Interfaces | x | varbit 11959 |  |  |  |  |  |  |  |
| 172 | Highlight hovered tile | CHECKBOX | Activities | x | varbit 12977 | x |  |  |  |  |  |  |
| 173 | Highlight hovered tile - Always on top | CHECKBOX | Activities | x | varbit 12980 | x |  |  |  |  |  |  |
| 174 | Highlight hovered tile - Colour | COLOUR_PICKER | Activities | x | varp 3155 | x |  |  |  |  |  |  |
| 175 | Highlight current tile | CHECKBOX | Activities | x | varbit 12978 |  |  |  |  |  |  |  |
| 176 | Highlight current tile - Always on top | CHECKBOX | Activities | x | varbit 12981 |  |  |  |  |  |  |  |
| 177 | Highlight current tile - Colour | COLOUR_PICKER | Activities | x | varp 3156 |  |  |  |  |  |  |  |
| 178 | Highlight destination tile | CHECKBOX | Activities | x | varbit 12979 |  |  |  |  |  |  |  |
| 179 | Highlight destination tile - Always on top | CHECKBOX | Activities | x | varbit 12982 |  |  |  |  |  |  |  |
| 180 | Highlight destination tile - Colour | COLOUR_PICKER | Activities | x | varp 3157 |  |  |  |  |  |  |  |
| 181 | Show the Store button on desktop | CHECKBOX | Interfaces | x | varbit 13037 | x |  |  |  |  |  |  |
| 182 | Iron loot restriction indicator | CHECKBOX | Activities | x | varbit 13039 |  |  | x |  |  |  |  |
| 183 | Iron loot restriction messages | CHECKBOX | Activities | x | varbit 13040 |  |  | x |  |  |  |  |
| 184 | Slayer helper | CHECKBOX | Activities | x | varbit 13082 |  |  |  |  |  |  |  |
| 185 | Logout notifier | CHECKBOX | Warnings | x | varbit 13083 |  |  |  |  |  |  |  |
| 186 | Poison damage | CHECKBOX | Interfaces | x | varbit 13084 |  |  |  |  |  |  |  |
| 187 | Ore respawn timer | DROPDOWN | Activities | x | varbit 13085 |  |  |  |  |  |  |  |
| 188 | Woodcutting respawn timer | DROPDOWN | Activities | x | varbit 13086 |  |  |  |  |  |  |  |
| 189 | Bird nest notification | CHECKBOX | Activities | x | varbit 13087 |  |  |  |  |  |  |  |
| 190 | Highlight entities on mouse-over | CHECKBOX | Activities | x | varbit 13088 | x |  |  |  |  |  |  |
| 192 | Show confirmation when paying for items from gravestone | CHECKBOX | Warnings | x | varbit 13113 |  |  |  |  |  |  |  |
| 193 | Ironman Group chat | COLOUR_PICKER | Chat | x | varp 3191 | x |  |  |  |  |  |  |
| 194 | Ironman Group chat | COLOUR_PICKER | Chat | x | varp 3194 |  |  |  |  |  |  |  |
| 195 | Chatbox Mode - Set Automatically | CHECKBOX | Chat | x | varbit 13120 |  |  |  |  |  |  |  |
| 196 | Clan Broadcasts | COLOUR_PICKER | Chat | x | varp 3192 | x |  |  |  |  |  |  |
| 197 | Clan Broadcasts | COLOUR_PICKER | Chat | x | varp 3195 |  |  |  |  |  |  |  |
| 198 | Ironman Group Broadcasts | COLOUR_PICKER | Chat | x | varp 3193 | x |  |  |  |  |  |  |
| 199 | Ironman Group Broadcasts | COLOUR_PICKER | Chat | x | varp 3196 |  |  |  |  |  |  |  |
| 205 | Accept trade delay | CHECKBOX | Interfaces | x | varbit 13130 |  |  |  |  |  |  |  |
| 206 | PK Skull Prevention | CHECKBOX | Controls | x | varbit 13131 |  |  |  |  |  |  |  |
| 207 | Ctrl+click to invert run mode | DROPDOWN | Controls | x | varbit 13132 | x |  |  |  |  |  |  |
| 208 | Desert - Heat damage | CHECKBOX | Interfaces | x | varbit 13134 |  |  |  |  |  |  |  |
| 209 | Show number of options in mouseover tooltips | CHECKBOX | Interfaces | x | varbit 13133 | x |  |  |  |  |  |  |
| 210 | Highlight Agility shortcuts - Shortcut Requirements | CHECKBOX | Activities | x | varbit 13136 | x |  |  |  |  |  |  |
| 212 | Highlight entities on tap | CHECKBOX | Activities | x | varbit 13666 |  | x |  |  |  |  |  |
| 213 | Cannon ammo | CHECKBOX | Interfaces | x | varbit 13667 |  |  |  |  |  |  |  |
| 214 | Quest list sorting | DROPDOWN | Interfaces | x | varbit 13772 |  |  |  |  |  |  |  |
| 215 | Show quests you lack the requirements for | DROPDOWN | Interfaces | x | varbit 13778 |  |  |  |  |  |  |  |
| 216 | Show quests you lack the recommended stats for | DROPDOWN | Interfaces | x | varbit 13779 |  |  |  |  |  |  |  |
| 217 | Hide unstarted quests | CHECKBOX | Interfaces | x | varbit 13776 |  |  |  |  |  |  |  |
| 218 | Show quests in progress | DROPDOWN | Interfaces | x | varbit 13775 |  |  |  |  |  |  |  |
| 219 | Show completed quests | DROPDOWN | Interfaces | x | varbit 13777 |  |  |  |  |  |  |  |
| 220 | Hide miniquests | CHECKBOX | Interfaces | x | varbit 13773 |  |  |  |  |  |  |  |
| 221 | Hide quests | CHECKBOX | Interfaces | x | varbit 13774 |  |  |  |  |  |  |  |
| 222 | Quest list text size | DROPDOWN | Interfaces | x | varbit 13780 |  |  |  |  |  |  |  |
| 223 | Disable quest list text shadows | CHECKBOX | Interfaces | x | varbit 13781 |  |  |  |  |  |  |  |
| 224 | Unstarted quest text colour | COLOUR_PICKER | Interfaces | x | varp 3410 |  |  |  |  |  |  |  |
| 225 | In progress quest text colour | COLOUR_PICKER | Interfaces | x | varp 3409 |  |  |  |  |  |  |  |
| 226 | Completed quest text colour | COLOUR_PICKER | Interfaces | x | varp 3411 |  |  |  |  |  |  |  |
| 227 | Unavailable quest text colour | COLOUR_PICKER | Interfaces | x | varp 3412 |  |  |  |  |  |  |  |
| 228 | Reset quest list text colours | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 229 | Vibrate on interaction | CHECKBOX | Controls | x | varbit 13831 |  | x |  |  |  |  |  |
| 230 | Vibrate on drag | CHECKBOX | Controls | x | varbit 13832 |  | x |  |  |  |  |  |
| 231 | Vibrate when minimenu opens | CHECKBOX | Controls | x | varbit 13833 |  | x |  |  |  |  |  |
| 232 | Vibrate when hovering over minimenu entries | CHECKBOX | Controls | x | varbit 13834 |  | x |  |  |  |  |  |
| 233 | Minimenu long-press time | INPUT | Controls | x | varbit 13835 |  | x |  |  |  |  |  |
| 234 | Examine price info - Grand Exchange | CHECKBOX | Chat | x | varbit 13826 |  |  |  |  |  |  |  |
| 235 | Examine price info - Alchemy | CHECKBOX | Chat | x | varbit 13827 |  |  |  |  |  |  |  |
| 236 | Anti Drag - Delay | INPUT | Controls | x | varbit 13830 | x |  |  |  |  |  |  |
| 237 | Anti Drag - Enable Key | DROPDOWN | Controls | x | varbit 13828 | x |  |  |  |  |  |  |
| 238 | Anti Drag - Disable Key | DROPDOWN | Controls | x | varbit 13829 | x |  |  |  |  |  |  |
| 239 | Hide quest list headers | CHECKBOX | Interfaces | x | varbit 13889 |  |  |  |  |  |  |  |
| 240 | Hide unavailable quests | CHECKBOX | Interfaces | x | varbit 13890 |  |  |  |  |  |  |  |
| 241 | Full screen | CHECKBOX | Display | x | varbit 12373 | x |  |  |  |  |  |  |
| 242 | Tears of Guthix timers | CHECKBOX | Activities | x | varbit 14167 |  |  |  |  |  |  |  |
| 243 | Hunter trap timers | CHECKBOX | Activities | x | varbit 14165 |  |  |  |  |  |  |  |
| 244 | Desert - Water available | CHECKBOX | Interfaces | x | varbit 14166 |  |  |  |  |  |  |  |
| 245 | Herbiboar helper | CHECKBOX | Activities | x | varbit 14172 |  |  |  |  |  |  |  |
| 246 | Cannon decay | CHECKBOX | Interfaces | x | varbit 14173 |  |  |  |  |  |  |  |
| 247 | Cannon hud | CHECKBOX | Activities | x | varbit 14174 |  |  |  |  |  |  |  |
| 248 | Cannon low on ammo notification | CHECKBOX | Activities | x | varbit 14175 |  |  |  |  |  |  |  |
| 249 | Cannon low on ammo amount | INPUT | Activities | x | varbit 14176 |  |  |  |  |  |  |  |
| 250 | Cannon out of ammo notification | CHECKBOX | Activities | x | varbit 14177 |  |  |  |  |  |  |  |
| 251 | Popout panel (desktop) | CHECKBOX | Popout | x | varbit 13982 | x |  |  |  |  |  |  |
| 252 | Popout panel (mobile) | CHECKBOX | Popout | x | varbit 13981 |  | x |  |  |  |  |  |
| 253 | Show warning on Wilderness teleport levers | CHECKBOX | Warnings | x | varbit 13985 |  |  |  |  |  |  |  |
| 254 | Show warning on Wilderness teleport levers on High Risk worl | CHECKBOX | Warnings | x | varbit 13986 |  |  |  |  |  |  |  |
| 255 | Show warning on exiting Ferox Enclave | CHECKBOX | Warnings | x | varbit 10532 |  |  |  |  |  |  |  |
| 256 | Show warning on taking a canoe to the Wilderness | CHECKBOX | Warnings | x | varbit 13988 |  |  |  |  |  |  |  |
| 257 | Show Activity Adviser | CHECKBOX | Interfaces | x | varbit 5368 |  |  |  |  |  |  |  |
| 258 | NPC highlight - Display name | DROPDOWN | Activities | x | varbit 14169 |  |  |  |  |  |  |  |
| 259 | NPC highlight - Highlight tile | DROPDOWN | Activities | x | varbit 14171 |  |  |  |  |  |  |  |
| 260 | NPC highlight - Highlight outline | CHECKBOX | Activities | x | varbit 14170 |  |  |  |  |  |  |  |
| 261 | NPC highlight | CHECKBOX | Activities | x | varbit 14168 |  |  |  |  |  |  |  |
| 262 | NPC highlight - Highlighting colour | COLOUR_PICKER | Activities | x | varp 3540 |  |  |  |  |  |  |  |
| 263 | NPC highlight - Text colour | COLOUR_PICKER | Activities | x | varp 3541 |  |  |  |  |  |  |  |
| 264 | Display all NPC names above their body | DROPDOWN | Activities | x | varbit 14178 |  |  |  |  |  |  |  |
| 265 | Hide minimap icons when zoomed out | CHECKBOX | Interfaces | x | varbit 14179 |  |  |  |  |  |  |  |
| 266 | NPC names text colour | COLOUR_PICKER | Activities | x | varp 3542 | x |  |  |  |  |  |  |
| 267 | Clear your highlighted NPCs | BUTTON | Activities |  |  |  |  |  |  |  |  |  |
| 268 | Blast Furnace helper | CHECKBOX | Activities | x | varbit 14180 |  |  |  |  |  |  |  |
| 269 | Blast Furnace highlights | CHECKBOX | Activities | x | varbit 14181 |  |  |  |  |  |  |  |
| 270 | Clue scroll helper - Overlay | CHECKBOX | Activities | x | varbit 14189 |  |  |  |  |  |  |  |
| 271 | Clue scroll helper | CHECKBOX | Activities | x | varbit 14182 |  |  |  |  |  |  |  |
| 272 | Clue scroll helper - Worldmap marker | CHECKBOX | Activities | x | varbit 14183 |  |  |  |  |  |  |  |
| 273 | Clue scroll helper - World arrows | CHECKBOX | Activities | x | varbit 14185 |  |  |  |  |  |  |  |
| 274 | Clue scroll helper - Menu highlights | CHECKBOX | Activities | x | varbit 14186 |  |  |  |  |  |  |  |
| 275 | Clue scroll helper - Infobox | CHECKBOX | Activities | x | varbit 14187 |  |  |  |  |  |  |  |
| 276 | Clue scroll helper - Clue text | CHECKBOX | Activities | x | varbit 14188 |  |  |  |  |  |  |  |
| 277 | Clue scroll helper - Entity highlights | CHECKBOX | Activities | x | varbit 14184 |  |  |  |  |  |  |  |
| 278 | Display a warning on login if there are items stored in an i | CHECKBOX | Warnings | x | varbit 14194 |  |  |  |  |  |  |  |
| 279 | Max hit hitsplats | CHECKBOX | Activities | x | varbit 14196 |  |  |  |  |  |  |  |
| 280 | Max hit hitsplats threshold | INPUT | Activities | x | varbit 14195 |  |  |  |  |  |  |  |
| 281 | Show the camera effect when in Baba Yaga's house | CHECKBOX | Gameplay | x | varbit 14197 |  |  |  |  |  |  |  |
| 282 | Show the camera effect when on the Fishing Trawler | CHECKBOX | Gameplay | x | varbit 4814 |  |  |  |  |  |  |  |
| 283 | Show the camera effect after looting the Barrows' chest | CHECKBOX | Gameplay | x | varbit 14198 |  |  |  |  |  |  |  |
| 284 | Menaphite remedy duration | CHECKBOX | Interfaces | x | varbit 14287 |  |  |  |  |  |  |  |
| 285 | Apmeken's sight | CHECKBOX | Interfaces | x | varbit 14288 |  |  |  |  |  |  |  |
| 286 | Akkha's burn duration | CHECKBOX | Interfaces | x | varbit 14289 |  |  |  |  |  |  |  |
| 287 | Akkha's darkness duration | CHECKBOX | Interfaces | x | varbit 14290 |  |  |  |  |  |  |  |
| 288 | Akkha's freeze duration | CHECKBOX | Interfaces | x | varbit 14295 |  |  |  |  |  |  |  |
| 289 | Zebak's bleed duration | CHECKBOX | Interfaces | x | varbit 14291 |  |  |  |  |  |  |  |
| 290 | Silk dressing healing duration | CHECKBOX | Interfaces | x | varbit 14292 |  |  |  |  |  |  |  |
| 291 | Blessed crystal duration | CHECKBOX | Interfaces | x | varbit 14293 |  |  |  |  |  |  |  |
| 292 | Liquid adrenaline duration | CHECKBOX | Interfaces | x | varbit 14294 |  |  |  |  |  |  |  |
| 293 | Smelling salts duration | CHECKBOX | Interfaces | x | varbit 14296 |  |  |  |  |  |  |  |
| 294 | Charter Ships confirmation | CHECKBOX | Warnings | x | varbit 75 |  |  |  |  |  |  |  |
| 295 | Farming protection payment confirmation | CHECKBOX | Warnings | x | varbit 98 |  |  |  |  |  |  |  |
| 296 | Deep Wilderness lever default option | CHECKBOX | Gameplay | x | varbit 14674 |  |  |  |  |  |  |  |
| 297 | Show warning when a buy offer price is too high in the Grand | CHECKBOX | Warnings | x | varbit 14700 |  |  |  |  |  |  |  |
| 298 | Show warning when a sell offer price is too low in the Grand | CHECKBOX | Warnings | x | varbit 14701 |  |  |  |  |  |  |  |
| 299 | Show enemy name on health overlay | CHECKBOX | Activities | x | varbit 14706 |  |  |  |  |  |  |  |
| 300 | Compact boss health overlay | CHECKBOX | Activities | x | varbit 14707 | x |  |  |  |  |  |  |
| 301 | Health overlay display type | DROPDOWN | Activities | x | varbit 14708 |  |  |  |  |  |  |  |
| 302 | Disable Phantom Muspah messages | CHECKBOX | Gameplay | x | varbit 14711 |  |  |  |  |  |  |  |
| 305 | Ammo-picking behaviour | CHECKBOX | Gameplay | x | varbit 5697 |  |  |  |  |  |  |  |
| 306 | Rune-picking behaviour | CHECKBOX | Gameplay | x | varbit 5698 |  |  |  |  |  |  |  |
| 307 | Wilderness cave decay | CHECKBOX | Interfaces | x | varbit 14691 |  |  |  |  |  |  |  |
| 308 | Show warning on exiting Ferox Enclave on a High Risk world | CHECKBOX | Warnings | x | varbit 14803 |  |  |  |  |  |  |  |
| 309 | Show warning on taking a canoe to the Wilderness on a High R | CHECKBOX | Warnings | x | varbit 14804 |  |  |  |  |  |  |  |
| 310 | Minimap - Zoom level | SLIDER | Interfaces |  |  |  | x |  |  |  |  |  |
| 311 | Precise combat level | CHECKBOX | Interfaces | x | varbit 14806 |  |  |  |  |  |  |  |
| 312 | Player Trade options | CHECKBOX | Controls | x | varbit 6580 |  |  |  |  |  |  |  |
| 313 | Ignore List - Remove permanently banned accounts daily | CHECKBOX | Chat | x | varbit 8059 |  |  |  |  |  |  |  |
| 314 | Ignore List - Remove permanently muted accounts daily | CHECKBOX | Chat | x | varbit 8060 |  |  |  |  |  |  |  |
| 315 | Level-up pop-up notifications | DROPDOWN | Interfaces |  |  |  |  |  |  |  |  |  |
| 316 | Make-X for darts and bolts | CHECKBOX | Gameplay | x | varbit 10971 |  |  |  |  |  |  |  |
| 317 | Expand minimap | CHECKBOX | Interfaces | x | varbit 6254 |  | x |  |  |  |  |  |
| 318 | Anti-aliasing | DROPDOWN | Display |  |  |  |  |  |  |  |  |  |
| 319 | Master volume | SLIDER | Audio |  |  |  |  |  |  |  |  |  |
| 321 | Ground Items Overlay | CHECKBOX | Popout | x | varbit 14869 |  |  |  |  |  |  |  |
| 322 | Ground Items Overlay - Tier 5 colour | COLOUR_PICKER | Popout | x | varp 3805 |  |  |  |  |  |  |  |
| 323 | Ground Items Overlay - Tier 4 colour | COLOUR_PICKER | Popout | x | varp 3806 |  |  |  |  |  |  |  |
| 324 | Ground Items Overlay - Tier 3 colour | COLOUR_PICKER | Popout | x | varp 3807 |  |  |  |  |  |  |  |
| 325 | Ground Items Overlay - Tier 2 colour | COLOUR_PICKER | Popout | x | varp 3808 |  |  |  |  |  |  |  |
| 326 | Ground Items Overlay - Tier 1 colour | COLOUR_PICKER | Popout | x | varp 3809 |  |  |  |  |  |  |  |
| 327 | Ground Items Overlay - Custom highlight colour | COLOUR_PICKER | Popout | x | varp 3810 |  |  |  |  |  |  |  |
| 328 | Ground Items Overlay - Tier 5 price | INPUT | Popout | x | varp 3800 |  |  |  |  |  |  |  |
| 329 | Ground Items Overlay - Tier 4 price | INPUT | Popout | x | varp 3801 |  |  |  |  |  |  |  |
| 330 | Ground Items Overlay - Tier 3 price | INPUT | Popout | x | varp 3802 |  |  |  |  |  |  |  |
| 331 | Ground Items Overlay - Tier 2 price | INPUT | Popout | x | varp 3803 |  |  |  |  |  |  |  |
| 332 | Ground Items Overlay - Tier 1 price | INPUT | Popout | x | varp 3804 |  |  |  |  |  |  |  |
| 333 | Ground Items Overlay - Alchemy value | CHECKBOX | Popout | x | varbit 14870 |  |  |  |  |  |  |  |
| 334 | Ground Items Overlay - Time until items despawn | DROPDOWN | Popout | x | varbit 14873 | x |  |  |  |  |  |  |
| 335 | Ground Items Overlay - Time until items despawn | CHECKBOX | Popout | x | varbit 14874 |  | x |  |  |  |  |  |
| 336 | Ground Items Overlay - Time until items are visible to other | DROPDOWN | Popout | x | varbit 14875 | x |  |  |  |  |  |  |
| 337 | Ground Items Overlay - Time until items are visible to other | CHECKBOX | Popout | x | varbit 14876 |  | x |  |  |  |  |  |
| 338 | Ground Items Overlay - Edit mode | DROPDOWN | Popout | x | varbit 14871 | x |  |  |  |  |  |  |
| 339 | Ground Items Overlay - Edit mode | CHECKBOX | Popout | x | varbit 14872 |  | x |  |  |  |  |  |
| 340 | Ground Items Overlay - Modifier key | DROPDOWN | Popout | x | varbit 14877 | x |  |  |  |  |  |  |
| 341 | Reset all settings | BUTTON | Popout |  |  |  |  |  |  |  |  |  |
| 342 | Clear all tracked loot | BUTTON | Popout |  |  |  |  |  |  |  |  |  |
| 343 | Loot Tracker - Track loot | CHECKBOX | Popout | x | varbit 14879 |  |  |  |  |  |  |  |
| 344 | Loot Tracker - Track consumed Loot | CHECKBOX | Popout | x | varbit 14878 |  |  |  |  |  |  |  |
| 345 | Loot Tracker - Item ignore list | INPUT_LIST | Popout |  |  |  |  |  |  |  |  |  |
| 346 | Ground Items - Show price | CHECKBOX | Popout | x | varbit 14885 |  |  |  |  |  |  |  |
| 347 | World Switcher confirmation | CHECKBOX | Warnings | x | varbit 4100 |  |  |  |  |  |  |  |
| 348 | Play the last track if no other is available | CHECKBOX | Audio | x | varbit 4137 |  |  |  |  |  |  |  |
| 349 | Loot Tracker - Source ignore list | INPUT_LIST | Popout |  |  |  |  |  |  |  |  |  |
| 350 | Ground Items - Maximum lines shown | INPUT | Popout | x | varbit 15021 |  |  |  |  |  |  |  |
| 351 | Convert save to beta worlds | BUTTON | Gameplay |  |  |  |  |  |  |  |  |  |
| 352 | Looting bag - Store all | CHECKBOX | Gameplay | x | varbit 6068 |  |  |  |  |  |  |  |
| 353 | Looting bag - Ignore supplies | CHECKBOX | Gameplay | x | varbit 15310 |  |  |  |  |  |  |  |
| 354 | Always empty rune pouches on death | CHECKBOX | Gameplay | x | varbit 15311 |  |  |  |  |  |  |  |
| 355 | Always empty tackle boxes on death | CHECKBOX | Gameplay | x | varbit 15312 |  |  |  |  |  |  |  |
| 356 | Always empty bolt pouches on death | CHECKBOX | Gameplay | x | varbit 15313 |  |  |  |  |  |  |  |
| 357 | Always empty seed boxes on death | CHECKBOX | Gameplay | x | varbit 15314 |  |  |  |  |  |  |  |
| 358 | Always empty essence pouches on death | CHECKBOX | Gameplay | x | varbit 15315 |  |  |  |  |  |  |  |
| 359 | Always empty herb sacks on death | CHECKBOX | Gameplay | x | varbit 15316 |  |  |  |  |  |  |  |
| 360 | Enable new-style skill guide interface | CHECKBOX | Interfaces | x | varbit 15321 |  |  |  |  |  |  |  |
| 361 | Reset beta world save | BUTTON | Gameplay |  |  |  |  |  |  |  |  |  |
| 362 | Options on the compass for orienting the camera also set its | CHECKBOX | Gameplay | x | varbit 15323 |  |  |  |  |  |  |  |
| 363 | Group Woodcutting Bonus | CHECKBOX | Interfaces | x | varbit 15349 |  |  |  |  |  |  |  |
| 364 | Woodcutting Leprechaun's Luck | DROPDOWN | Interfaces | x | varbit 15350 |  |  |  |  |  |  |  |
| 365 | Block spontaneous pop-up promotional messages | CHECKBOX | Interfaces | x | varbit 9597 |  |  |  |  |  |  |  |
| 366 | Ground Items - Show non-exchangeable items | CHECKBOX | Popout | x | varbit 9606 |  |  |  |  |  |  |  |
| 367 | Highlight quest start points | DROPDOWN | Activities | x | varbit 9619 |  |  |  |  |  |  |  |
| 368 | Filter quest start highlights based on requirements | CHECKBOX | Activities | x | varbit 9622 |  |  |  |  |  |  |  |
| 369 | Scurrius food pile | CHECKBOX | Interfaces | x | varbit 4139 |  |  |  |  |  |  |  |
| 370 | Post-quest Poison Karambwan confirmation | CHECKBOX | Warnings | x | varbit 9545 |  |  |  |  |  |  |  |
| 371 | Auto-equip & sort items from gravestone | CHECKBOX | Gameplay | x | varbit 9776 |  |  |  |  |  |  |  |
| 372 | Player Report options | CHECKBOX | Controls | x | varbit 1334 |  |  |  |  |  |  |  |
| 373 | Make-X barbarian potions | CHECKBOX | Gameplay | x | varbit 5983 |  |  |  |  |  |  |  |
| 374 | Beginner clue scroll warning | CHECKBOX | Activities | x | varbit 10693 |  |  |  |  |  |  |  |
| 375 | Easy clue scroll warning | CHECKBOX | Activities | x | varbit 10694 |  |  |  |  |  |  |  |
| 376 | Medium clue scroll warning | CHECKBOX | Activities | x | varbit 10695 |  |  |  |  |  |  |  |
| 377 | Hard clue scroll warning | CHECKBOX | Activities | x | varbit 10723 |  |  |  |  |  |  |  |
| 378 | Elite clue scroll warning | CHECKBOX | Activities | x | varbit 10724 |  |  |  |  |  |  |  |
| 379 | Master clue scroll warning | CHECKBOX | Activities | x | varbit 10725 |  |  |  |  |  |  |  |
| 380 | Automatically smash empty vials | CHECKBOX | Gameplay | x | varbit 5668 |  |  |  |  |  |  |  |
| 381 | Automatically smash empty plant pots | CHECKBOX | Gameplay | x | varbit 9614 |  |  |  |  |  |  |  |
| 382 | Hit sounds | DROPDOWN | Audio | x | varbit 10731 |  |  |  |  |  |  |  |
| 385 | Deadman blighted overload | CHECKBOX | Interfaces | x | varbit 10946 |  |  |  |  |  |  |  |
| 386 | Death protection from cosmetics | CHECKBOX | Gameplay | x | varbit 10987 |  |  |  |  |  |  |  |
| 387 | Pronouns | DROPDOWN | Gameplay | x | varbit 10988 |  |  |  |  |  |  |  |
| 388 | Prayer Regeneration Duration | CHECKBOX | Interfaces | x | varbit 11032 |  |  |  |  |  |  |  |
| 389 | Energy threshold to re-enable running | INPUT | Gameplay | x | varbit 11031 |  |  |  |  |  |  |  |
| 390 | Goading Potion Duration | CHECKBOX | Interfaces | x | varbit 10068 |  |  |  |  |  |  |  |
| 391 | Modify minimenu start position | CHECKBOX | Interfaces | x | varbit 11520 |  |  |  |  |  |  |  |
| 392 | Minimenu start position | DROPDOWN | Interfaces | x | varbit 11522 |  |  |  |  |  |  |  |
| 393 | Minimenu spacing | SLIDER | Interfaces |  |  |  |  |  |  |  |  |  |
| 394 | Minimenu spacing value | INPUT | Interfaces | x | varbit 11523 |  |  |  |  |  |  |  |
| 395 | Reset minimenu spacing | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 398 | Disable entity options | CHECKBOX | Interfaces | x | varbit 11526 |  |  |  |  |  |  |  |
| 402 | Disable player options | CHECKBOX | Interfaces | x | varbit 11530 |  |  |  |  |  |  |  |
| 405 | Disable examine | CHECKBOX | Interfaces | x | varbit 11533 |  |  |  |  |  |  |  |
| 407 | Restore Minimenu reordering | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 408 | Show hotkeys | CHECKBOX | Controls | x | varbit 11557 |  | x |  |  |  |  |  |
| 409 |  | CHECKBOX | Activities | x | varbit 16115 |  | x |  |  |  |  |  |
| 410 |  | CHECKBOX | Activities | x | varbit 16112 |  | x |  |  |  |  |  |
| 411 | Vibration type | DROPDOWN | Controls |  |  |  | x |  |  |  |  |  |
| 412 | Hotkey settings | BUTTON | Controls |  |  |  | x |  |  |  |  |  |
| 413 |  | CHECKBOX | Controls | x | varbit 16111 |  | x |  |  |  |  |  |
| 414 | Hotkeys open side panels on the left | CHECKBOX | Controls | x | varbit 11558 |  | x |  |  |  |  |  |
| 415 | Show empty hotkey slots | CHECKBOX | Controls | x | varbit 11559 |  | x |  |  |  |  |  |
| 416 | NPC highlight - Tagging | CHECKBOX | Activities | x | varbit 11518 |  |  |  |  |  |  |  |
| 417 | Hiscores - In-world lookup | CHECKBOX | Popout | x | varbit 11519 |  |  |  |  |  |  |  |
| 418 | Display Combat Masteries | CHECKBOX | Leagues | x | varbit 11562 |  |  |  |  |  | x |  |
| 419 | Minimenu scrollbar | CHECKBOX | Interfaces | x | varbit 71 |  |  |  |  |  |  |  |
| 420 | Plank Make basic confirmation | CHECKBOX | Warnings | x | varbit 624 |  |  |  |  |  |  |  |
| 421 | Plank Make oak confirmation | CHECKBOX | Warnings | x | varbit 2319 |  |  |  |  |  |  |  |
| 422 | Plank Make teak confirmation | CHECKBOX | Warnings | x | varbit 2320 |  |  |  |  |  |  |  |
| 423 | Plank Make mahogany confirmation | CHECKBOX | Warnings | x | varbit 3939 |  |  |  |  |  |  |  |
| 424 | Bank Deposit Box item quantity check | CHECKBOX | Warnings | x | varbit 15958 |  |  |  |  |  |  |  |
| 425 | Toggle all combat camera shake effects | CHECKBOX | Gameplay | x | varbit 16106 |  |  |  |  |  |  |  |
| 426 | Toggle all atmospheric camera shake effects | CHECKBOX | Gameplay | x | varbit 16110 |  |  |  |  |  |  |  |
| 427 | Show the camera effect when fighting Lizardman Shamans | CHECKBOX | Gameplay | x | varbit 16107 |  |  |  |  |  |  |  |
| 428 | Show the camera effect when fighting the Great Olm | CHECKBOX | Gameplay | x | varbit 16108 |  |  |  |  |  |  |  |
| 429 | Show the camera effect before a rock fall in the Ape Atoll t | CHECKBOX | Gameplay | x | varbit 16109 |  |  |  |  |  |  |  |
| 430 | Always show chat filters | CHECKBOX | Chat | x | varbit 16116 |  | x |  |  |  |  |  |
| 431 | Update clan 'last seen' records | CHECKBOX | Chat | x | varbit 16118 |  |  |  |  |  |  |  |
| 432 | Casting Alchemy spells by 'using' items together always trig | CHECKBOX | Warnings | x | varbit 2179 |  |  |  |  |  |  |  |
| 433 | 'Did you know?' tips | CHECKBOX | Chat | x | varbit 16235 |  |  |  |  |  |  |  |
| 434 | 'Did you know?' message | COLOUR_PICKER | Chat | x | varp 4697 | x |  |  |  |  |  |  |
| 435 | 'Did you know?' message | COLOUR_PICKER | Chat | x | varp 4698 |  |  |  |  |  |  |  |
| 436 | Shows the snow overlays | CHECKBOX | Gameplay | x | varbit 16236 |  |  |  |  |  |  |  |
| 437 | Surge Potion cooldown | CHECKBOX | Interfaces | x | varbit 16239 |  |  |  |  |  |  |  |
| 438 | AFK logout timer | DROPDOWN | Gameplay |  |  |  |  |  |  |  |  |  |
| 441 | World Map Hotkey | CHECKBOX | Controls | x | varbit 16621 | x |  |  |  |  |  |  |
| 442 | Enable interface resizing and repositioning | CHECKBOX | Interfaces | x | varbit 17772 | x |  |  |  |  |  |  |
| 443 | Bowstring spool charges | CHECKBOX | Interfaces | x | varbit 17773 |  |  |  |  |  |  |  |
| 444 | Vale totem trail buff | CHECKBOX | Interfaces | x | varbit 17774 |  |  |  |  |  |  |  |
| 445 | Show the camera effect when fighting the Doom of Mokhaiotl | CHECKBOX | Gameplay | x | varbit 17776 |  |  |  |  |  |  |  |
| 446 | Warning on digging up a farming patch | CHECKBOX | Warnings | x | varbit 17797 |  |  |  |  |  |  |  |
| 447 | Minimenu icon while on mobile | CHECKBOX | Interfaces | x | varbit 3212 |  | x |  |  |  |  |  |
| 448 | Birdhouse valuable seed warning | CHECKBOX | Warnings | x | varbit 17869 |  |  |  |  |  |  |  |
| 449 | Minimum item value needed for birdhouse warning | INPUT | Warnings | x | varp 4850 |  |  |  |  |  |  |  |
| 450 | Load-x value when using the Dwarf multicannon | INPUT | Gameplay | x | varbit 17870 |  |  |  |  |  |  |  |
| 451 | STASH units take equipped items | CHECKBOX | Activities | x | varbit 17938 |  |  |  |  |  |  |  |
| 452 | Combat task interface remembers last interface opened | CHECKBOX | Interfaces | x | varbit 17939 |  |  |  |  |  |  |  |
| 453 | Highlight poll booths | CHECKBOX | Activities | x | varbit 9538 |  |  |  |  |  |  |  |
| 454 | Sailing side panel | DROPDOWN | Interfaces | x | varbit 18131 |  |  |  |  |  |  |  |
| 455 | Forgotten drink crate warning | CHECKBOX | Warnings | x | varbit 19609 |  |  |  |  |  |  |  |
| 456 | Charting popups | CHECKBOX | Interfaces | x | varbit 18142 |  |  |  |  |  |  |  |
| 457 | Port task cancellation warning | CHECKBOX | Warnings | x | varbit 18130 |  |  |  |  |  |  |  |
| 458 | Current duck hint arrow | CHECKBOX | Gameplay | x | varbit 18133 |  |  |  |  |  |  |  |
| 459 | Barracuda trials hint arrow | CHECKBOX | Gameplay | x | varbit 18134 |  |  |  |  |  |  |  |
| 460 | Disable colourful fade effects | CHECKBOX | Gameplay | x | varbit 18132 |  |  |  |  |  |  |  |
| 461 | Stop the boat when leaving the helm | CHECKBOX | Gameplay | x | varbit 18135 |  |  |  |  |  |  |  |
| 462 | Start the boat when setting a heading | DROPDOWN | Gameplay | x | varbit 18136 |  |  |  |  |  |  |  |
| 463 | Port task cargo deposit warning | CHECKBOX | Warnings | x | varbit 18137 |  |  |  |  |  |  |  |
| 464 | Show charting hints | CHECKBOX | Interfaces | x | varbit 18138 |  |  |  |  |  |  |  |
| 465 | Drop item warnings on boats | CHECKBOX | Warnings | x | varbit 18143 |  |  |  |  |  |  |  |
| 466 | Show boat customisation material messages | CHECKBOX | Interfaces | x | varbit 18140 |  |  |  |  |  |  |  |
| 467 | Port task cargo in hold warning | CHECKBOX | Warnings | x | varbit 18144 |  |  |  |  |  |  |  |
| 468 | Reset volume sliders to default | BUTTON | Audio |  |  |  |  |  |  |  |  |  |
| 469 | Ironman cargo hold warning | CHECKBOX | Warnings | x | varbit 10385 |  |  | x |  |  |  |  |
| 470 | Cargo hold access privacy | DROPDOWN | Gameplay | x | varbit 19614 |  |  |  |  |  |  |  |
| 471 | Show warning when teleporting from your boat at sea | CHECKBOX | Warnings | x | varbit 16620 |  |  |  |  |  |  |  |
| 472 | Modern menu interface | CHECKBOX | Interfaces | x | varbit 19615 |  |  |  |  |  |  |  |
| 473 | Modern menu interface - Transparent background | CHECKBOX | Interfaces | x | varbit 19646 |  |  |  |  |  |  |  |
| 474 | Rune pouch loadout name tags | CHECKBOX | Interfaces | x | varbit 19647 |  |  |  |  |  |  |  |
| 475 |  | CHECKBOX | Gameplay | x | varbit 19648 |  | x |  |  |  |  |  |
| 476 | Quetzal whistle - Default to hunter guild | CHECKBOX | Gameplay | x | varbit 19681 |  |  |  |  |  |  |  |
| 477 | Music mode | DROPDOWN | Audio | x | varp 18 |  |  |  |  |  |  |  |
| 478 | Music playlist | DROPDOWN | Audio | x | varbit 19731 |  |  |  |  |  |  |  |
| 479 | Default to area music mode on login | CHECKBOX | Audio | x | varbit 19734 |  |  |  |  |  |  |  |
| 480 | Play the default track when entering an area | CHECKBOX | Audio | x | varbit 19735 |  |  |  |  |  |  |  |
| 481 | Update music when changing playlists | CHECKBOX | Audio | x | varbit 19736 |  |  |  |  |  |  |  |
| 482 | Music mode to use when manually selecting music tracks | DROPDOWN | Audio | x | varbit 19737 |  |  |  |  |  |  |  |
| 483 | Display music tracks | DROPDOWN | Interfaces | x | varbit 19733 |  |  |  |  |  |  |  |
| 484 | Disable music player text shadows | CHECKBOX | Interfaces | x | varbit 19732 |  |  |  |  |  |  |  |
| 485 | Locked music track text colour | COLOUR_PICKER | Interfaces | x | varp 5235 |  |  |  |  |  |  |  |
| 486 | Unlocked music track text colour | COLOUR_PICKER | Interfaces | x | varp 5236 |  |  |  |  |  |  |  |
| 487 | Currently playing music track text colour | COLOUR_PICKER | Interfaces | x | varp 5401 |  |  |  |  |  |  |  |
| 488 | Unavailable music track text colour | COLOUR_PICKER | Interfaces | x | varp 5237 |  |  |  |  |  |  |  |
| 489 | Reset music player text colours | BUTTON | Interfaces |  |  |  |  |  |  |  |  |  |
| 490 | Wipe custom music playlist 1 | BUTTON | Audio |  |  |  |  |  |  |  |  |  |
| 491 | Wipe custom music playlist 2 | BUTTON | Audio |  |  |  |  |  |  |  |  |  |
| 492 | Wipe custom music playlist 3 | BUTTON | Audio |  |  |  |  |  |  |  |  |  |
| 493 | Level-up chatbox list | CHECKBOX | Interfaces | x | varbit 20158 |  |  |  |  |  |  |  |
| 494 | Level-up guide list | CHECKBOX | Interfaces | x | varbit 20159 |  |  |  |  |  |  |  |
| 495 | Max foreground FPS | DROPDOWN | Display |  |  | x |  |  |  |  |  |  |
| 496 | Max background FPS | DROPDOWN | Display |  |  | x |  |  |  |  |  |  |
| 497 | VSync | DROPDOWN | Display |  |  | x |  |  |  |  |  |  |
| 498 | Anisotropic filtering | DROPDOWN | Display |  |  |  |  |  |  |  |  |  |
| 499 | Game render scaling | DROPDOWN | Display |  |  |  |  |  |  |  |  |  |
| 500 | Show warning when using leagues teleport: Catacombs dragons  | CHECKBOX | Warnings | x | varbit 20362 |  |  |  |  |  | x |  |
| 501 | Special Attack orb releases wind motes | CHECKBOX | Gameplay | x | varbit 11624 |  |  |  |  |  |  |  |
| 502 | Renderer option | DROPDOWN | Display |  |  |  |  |  |  |  |  |  |
| 503 | Farming compost overlay | CHECKBOX | Activities |  |  |  |  |  |  |  |  |  |
| 504 | Farming compost overlay text colour | COLOUR_PICKER | Activities |  |  |  |  |  |  |  |  |  |
| 505 | Show quest rating prompts | CHECKBOX | Interfaces |  |  |  |  |  |  |  |  |  |
| 506 | Drift net fishing ignore bank confirmation | CHECKBOX | Warnings |  |  |  |  |  |  |  |  |  |
| 507 | Hardcore Worlds death broadcast minimum level | INPUT | Chat |  |  |  |  |  |  |  |  |  |
| 999 | Dev example | DROPDOWN | Display |  |  |  |  |  |  |  |  |  |

## Structs zonder id (-1)

| struct | naam | type | categorie |
|---|---|---|---|
| 3624 | General | DUNNO | Activities |
| 3625 | Skills | DUNNO | Activities |
| 3000 |  | NOT_USED | Activities |
| 3626 | Combat | DUNNO | Activities |
| 300 |  | NOT_USED | Activities |
| 844 | Quests | DUNNO | Activities |
| 3627 | Minigames | DUNNO | Activities |
| 344 | Treasure trails | DUNNO | Activities |
| 301 |  | NOT_USED | Activities |
| 6389 | Volume | DUNNO | Audio |
| 6390 | Music Settings | DUNNO | Audio |
| 6391 | General Audio Settings | DUNNO | Audio |
| 941 | Game Chat | DUNNO | Chat |
| 2890 | Chat Colour - Opaque | DUNNO | Chat |
| 2893 | The following options control which colour to display chat messages in | TEXT | Chat |
| 2891 | Chat Colour - Transparent | DUNNO | Chat |
| 2894 | The following options control which colour to display chat messages in | TEXT | Chat |
| 2892 | Chat Colour - Split | DUNNO | Chat |
| 2895 | The following options control which colour to display chat messages in | TEXT | Chat |
| 3628 | Control Options | DUNNO | Controls |
| 3629 | Keybinds | DUNNO | Controls |
| 1074 | Key bindings will only work with an external keyboard. | TEXT | Controls |
| 3630 | Graphics | DUNNO | Display |
| 1204 | Development | DUNNO | Display |
| 3635 | Options | DUNNO | Gameplay |
| 6317 | Sailing Gameplay | DUNNO | Gameplay |
| 348 | Camera Effects | DUNNO | Gameplay |
| 6320 | Visual Effects | DUNNO | Gameplay |
| 4656 | Beta Worlds | DUNNO | Gameplay |
| 4657 | Using these options will affect your save game on beta worlds. The con | TEXT | Gameplay |
| 3636 | General | DUNNO | Interfaces |
| 1711 | Minimap | DUNNO | Interfaces |
| 6318 | Sailing Interfaces | DUNNO | Interfaces |
| 2255 | Quest List | DUNNO | Interfaces |
| 6392 | Music Player | DUNNO | Interfaces |
| 3631 | Tooltips | DUNNO | Interfaces |
| 3632 | Resizable | DUNNO | Interfaces |
| 3633 | Modified Stats Overlay | DUNNO | Interfaces |
| 3634 | Buff Bar | DUNNO | Interfaces |
| 3001 |  | NOT_USED | Interfaces |
| 1084 | Minimenu options | DUNNO | Interfaces |
| 1090 | Minimenu filters | DUNNO | Interfaces |
| 1091 | Use these toggles to disable specific minimenu options. | TEXT | Interfaces |
| 3637 | Teleports | DUNNO | Warnings |
| 996 | The following options control the warning messages for <col=ffffff>tel | TEXT | Warnings |
| 3638 | Tablets | DUNNO | Warnings |
| 968 | The following options control the warning messages for <col=ffffff>tel | TEXT | Warnings |
| 6434 | Leagues teleports | DUNNO | Warnings |
| 3639 | Items | DUNNO | Warnings |
| 4390 | Confirmations | DUNNO | Warnings |
| 6319 | Sailing Warnings | DUNNO | Warnings |
| 3730 | Other notifications | DUNNO | Warnings |
| 3729 | Popout Windows | DUNNO | Popout |
| 4500 | Loot Tracker | DUNNO | Popout |
| 4501 | Ground Items Overlay | DUNNO | Popout |
| 4502 |  | NOT_USED | Popout |
| 1073 | Hiscores | DUNNO | Popout |
| 1109 | Leagues | DUNNO | Leagues |

## Niet-CHECKBOX types, kort

- SLIDER: 14, 15, 30, 31, 32, 53, 168, 310, 319, 393 (0 zonder id)
- INPUT: 39, 43, 66, 233, 236, 249, 280, 328, 329, 330, 331, 332, 350, 389, 394, 449, 450, 507 (0 zonder id)
- TEXT: alleen -1-structs (8 zonder id)
- INPUT_LIST: 345, 349 (0 zonder id)
- BUTTON: 58, 74, 75, 76, 77, 80, 107, 108, 109, 117, 167, 228, 267, 341, 342, 351, 361, 395, 407, 412, 468, 489, 490, 491, 492 (0 zonder id)
- NOT_USED: alleen -1-structs (5 zonder id)
- DUNNO: alleen -1-structs (45 zonder id)

## League-world-only

Alleen drie echte settings (plus twee kopjes) hebben `settings_setting_league_world_only` (param 1272): **127** Display Relics, **418** Display Combat Masteries, **500** warning bij leagues-teleport naar Catacombs dragons stepping stones; kopjes 'Leagues teleports' (struct 6434) en 'Leagues' (struct 1109). 
`league_world_enhanced_client_only` (param 1273) staat op 128 'Tooltips for buffs' en het kopje 'Buff Bar'.

**De client verbergt league-only settings zelf op een gewone wereld.** In `[proc,settings_check_block]` (cs2 3955) geldt: `struct_param($struct, param_1272) = true & $boolean5 = false` waarbij `$boolean5 = ~league_world`. Dan wordt de rij geblokkeerd en niet getekend (`settings_create_setting` slaat een geblokkeerde struct over). Er is dus niets aan de serverkant nodig: de wereld is geen league-wereld, dus 127, 418 en 500 zijn onzichtbaar. Het tegenovergestelde (param 619, 'niet tonen op league') bestaat ook. Dit is gecontroleerd in de osrs-dumps, niet in een draaiende client.

## Taak E: wat is geimplementeerd

- **SLIDER**: geen enkele slider heeft serverstate nodig. Volume (30/31/32/319) staat in `AudioSettingsScript`; 14 (camerazoom), 15, 53, 168, 310, 393 zijn client-device-opties (cs2 `settings_slider_choose_onop` / `settings_set_slider`); `slider_transmitted` staat alleen op 168 en dat is draw distance (client). De `SettingType.SLIDER -> {}` blijft dus bewust leeg.
- **TEXT / DUNNO / NOT_USED / INPUT_LIST**: kopjes en uitlegtekst of enhanced-client-lijsten (345, 349); geen server. De `else`-tak logt via `logger.warn`, dus geen `println` meer nodig.
- **INPUT zonder rij**: alleen 507; rij toegevoegd. De overige INPUTs hebben al een rij.
- **Nieuwe `settings_configs`-rijen** in `or-cache/src/main/kotlin/dev/openrune/tables/SettingConfigs.kt`: 44 (dropdown, `varbit.loginlogout_setting`), 148, 503, 505, 506 (checkbox), 504 (kleur, `varp.settings_farming_patch_overlay_colour`), 507 (invoer, varbit `settings_hardcore_broadcast_level`, 0..126). Dbrow-ids 63801-63807 in `content/interfaces/settings/src/main/resources/gamevals.toml`. Daarna is `buildCache` nodig voor het in-game effect.
- **505** zet er bovenop `varbit.settings_quest_rating_prompts_ever_changed` op 1 (`AllSettingsScript`), zoals de client-cs2.
- Niet gedaan: 74-77 (waarschuwingsknoppen), 108, 489, 341 (reset all) en de 490-492 playlists: die hebben een eigen handler of beslissing nodig (zie TD9 sub-taken). 108 en 489 zijn kleine `ConfirmationAction`-uitbreidingen die ik niet heb gedaan om de wijzigingen klein te houden.
