# TD9: Settings-menu's volledig werkend

**Model:** Sonnet (inventaris door Sonnet, uitvoering per sub-taak) · **Status:** ✏️ inventaris klaar, uitvoering nog niet gestart

> Deze inventaris komt uit code lezen en de OSRS-dumps (`Joshua-F/osrs-dumps`: `interface/settings.if3`,
> `interface/settings_side.if3`, `[clientscript,settings_*]`). Er is **niets in een client getest**.
> Alles wat hieronder "onbekend, testen in client" heet, moet eerst met de dev-tools MCP worden bekeken.

## Doel

Elke knop, toggle, slider en dropdown in het zijpaneel (`interface.settings_side`, het moersleutel-tabblad
met Controls / Audio / Display) en in het grote instellingenvenster (`interface.settings`, categorieen +
zoekbalk) doet wat hij in OSRS doet, en de waarden blijven bewaard na uit- en inloggen.

## Hoe het in OSRS werkt (belangrijk om te begrijpen wat de server moet doen)

Het venster wordt bijna helemaal door de client opgebouwd uit **structs** (`param.settings_setting_*`),
enums (`settings_search_categories`, `settings_non_search_categories`, de dropdown-enums) en varps/varbits.
Er zijn drie soorten instellingen:

1. **Pure client**: de cs2 past alleen iets in de client aan (device options). Server hoeft niets.
   - Helderheid (setting 15, `setdeviceoption(brightness)`), draw distance (168), FPS-limiet (45),
     renderer (502), minimap-zoom (310) en reset minimap zoom (167), interface scaling reset (80),
     minimenu spacing (393, `%settings_minimenu_spacing`).
2. **Server beantwoordt de `transmitop`**: de component stuurt een `IF_BUTTON` en de server moet de varp/varbit
   zetten (en dus bewaren). De cs2 zet hem lokaal ook (`%var = calc(1 - %var)`), dus de client toont het
   meteen, maar zonder serverantwoord is het na uitloggen weg. Dit is het grootste deel
   (alle checkboxes, dropdowns, kleuren, getalinvoer, keybinds, volumes).
3. **Server-logica**: run-modus (`option_run`), accept aid (iron-man-check), skull prevention,
   huisopties (`poh_options`), bond pouch, volume/muziek-start-stop, venstertype (`ifMoveTop`), enz.

Opslag: `CharacterAccountRepository.kt:64` bewaart alleen varps met `scope == VarpLifetime.Perm`.
`VarpServerType.scope` staat standaard op `Perm` (`or-cache/.../VarpServerType.kt:11`), dus alle
instellingen worden standaard bewaard, behalve varps die expliciet als `Temp` zijn gedefinieerd
(vermoedelijk UI-toestand zoals `settings_category`, `settings_selected_setting`, `floater_is_searching`,
wat goed is). Of er per ongeluk een settings-varp op Temp staat is **onbekend, testen in client**
(zet toggle, log uit/in, kijk of hij blijft).

## Huidige staat in de code

Alle code: `content/interfaces/settings/` (map `src/main/kotlin/org/rsmod/content/interfaces/settings/scripts/`,
hierna `S/`). Data: `or-cache/src/main/kotlin/dev/openrune/tables/SettingConfigs.kt` (dbtable
`settings_configs`, 444 rijen: setting-id -> varp/varbit, default, dropdown-enum, min/max, prompt) en
`pack/.../AccountDefaultVarsTable.kt` (defaults voor nieuwe accounts).

Generiek mechanisme: `settings_clickzone` (`AllSettingsScript.kt:147`) zoekt het `Setting`-struct op en
`selectSetting` (`:190`) doet per type iets. Alles hangt dus aan een rij in `settings_configs`; een setting
zonder rij (57 stuks, zie onder) doet server-side niets tenzij er een aparte handler voor is.

### Zijpaneel (`settings_side`)

| Onderdeel | Component / var | Status | Waar |
|---|---|---|---|
| Tabs Controls/Audio/Display | `settings_tab`, `audio_tab`, `display_tab`, varbit `settings_side_panel_tab` | werkt (alleen in `toplevel_osrs_stretch`) | `SettingsSideScript.kt:25-29`, test `SettingsSideScriptTest` |
| Stone-toets (wrench-icoon op/langs de zijkant) | `toplevel_osrs_stretch:stone11` op 2/3/4 | partieel: alleen de stretch-toplevel, de andere toplevels (`toplevel`, `toplevel_pre_eoc`) hebben geen handler | `SettingsSideScript.kt:29,43` |
| Loop/Run-knop | `settings_side:runmode`, `orbs:runbutton`, varp `option_run` | werkt | `RunModeScript.kt:190-191` |
| Accept aid | `settings_side:acceptaid`, setting 59 | werkt, iron-man-blokkade; **in Dodian vermoedelijk geen trade/aid, zie open vragen** | `ControlSettingsScript.kt:94,116` |
| PK Skull Prevention | `skull_prevention`, setting 206 | werkt (toggle). De cs2 `settings_side_skull_prevention_message_toggle_op` heeft een eigen op; onbekend of die nog iets nodig heeft | `ControlSettingsScript.kt:84,99` |
| Attack priority speler/NPC | `attack_priority_player_buttons` (1..5), `attack_priority_npc_buttons` (1..4), setting 55/56 | werkt (via `setDropdown`); of het gevecht er daadwerkelijk op reageert is **onbekend, testen in client** (zie `docs/agent-tasks/OVERDRACHT.md` voor combat) | `ControlSettingsScript.kt:86-92,106-114` |
| Auto retaliate, combat-style | elders (combat-tab) | buiten TD9 | - |
| Huisopties | `houseoptions` | partieel: opent alleen `interface.poh_options`; de knoppen daarin hebben geen handler (grep vindt geen) | `ControlSettingsScript.kt:95,126` |
| Bond pouch | `bondoptions` | partieel: opent `interface.bond_main`, rest onbekend. Bonds bestaan niet in Dodian | `ControlSettingsScript.kt:96,130` |
| "All settings" (grote venster openen) | `settings_open` | werkt; geeft melding als de speler "access protected" is | `AllSettingsScript.kt:129` |
| Volume-iconen mute/unmute (master/music/sound/area) | `master_icon`, `music_icon`, `sound_icon`, `areasound_icon` | werkt, spaarvar `*_saved` | `AudioSettingsScript.kt:58,66,74,82` |
| Volume-sliders (bobble containers, 0..21 -> 0..100) | `*_bobble_container`, varbits `option_*_desktop` + legacy varps | werkt (klik); muziek stopt/hervat via `MusicPlayer` en `timer.music_resume` | `AudioSettingsScript.kt:59-88` |
| Volume-sliders slepen | `*_slider_bobble` met `IfEvent.ScriptTrigger` | **onbekend, testen in client**: events worden bij `onPlayerLogin` gezet, dus voordat het paneel openstaat; kan stil niets doen | `AudioSettingsScript.kt:46-56` |
| Helderheid | `brightness_bobble_container` | client-eigen; de server doet alleen `resyncVar(option_brightness_remember)`. Waarschijnlijk goed, **testen** | `DisplaySettingsScript.kt:153` |
| Zoom aan/uit | `zoom_toggle` (op1,2), varbit `camera_zoom_mouse_disabled` | werkt (alleen toggle; zoom-slider is client) | `DisplaySettingsScript.kt:156` |
| Client-type dropdown (Fixed / Resizable-classic / Resizable-modern) | `display_dynamic_setting_1_buttons` 1..3 | werkt wat de server-toplevel betreft (`ifMoveTop`); de client schakelt venstermodus zelf; fout bij comsub 0 geeft een `error()` (crash-risico), **testen** | `DisplaySettingsScript.kt:159-171` |
| `display_dynamic_setting_2` | heeft `transmitop=1` | missing: geen handler. Wat die dropdown in 240.2 doet is onbekend, **testen in client** (mogelijk renderer/FPS = pure client) | - |
| `display_dynamic_setting_1` verwisseling tussen Dodian (fixed 503?) | - | onbekend | - |

### Groot instellingenvenster (`settings`)

| Onderdeel | Component / var | Status | Waar |
|---|---|---|---|
| Openen/sluiten | `settings_side:settings_open`, `settings:close` | werkt | `AllSettingsScript.kt:103,129` |
| Categorietabs | `categories_clickzone` (0..9) | werkt; houdt `selectedCategory` (attr, geen varbit: AGENTS.md wil liever varbit, klein puntje) | `:114,167` |
| Checkbox (toggle) | `settings_clickzone`, type CHECKBOX | werkt voor alle settings met een `settings_configs`-rij (generiek via `VarPlayerIntMapSetter.toggle`). Collection-log-chat/-popup zijn twee bits van een varbit (85, 171) | `:198-206` |
| Dropdown | `dropdown_buttons` | werkt; leest allowed keys uit de enum; level-up popups (315) apart afgehandeld met twee varbits | `:140`, `SettingUtils.kt:27-57` |
| Slider (volume 30/31/32/319) | ScriptTrigger op `settings_clickzone` | werkt volgens code, **testen** (zelfde login-timing als hierboven) | `AudioSettingsScript.kt:90` |
| Slider (helderheid 15, draw distance 168, minimenu 393, minimap-zoom 310) | cs2 client-only | geen server nodig (`settings_set_slider`) | n.v.t. |
| Slider `SettingType.SLIDER -> {}` | overige sliders met een eigen varp | **onbekend welke er zijn**; als ze `slider_transmitted` zijn moet de server de waarde zetten, nu gebeurt er niets | `:208` |
| Getalinvoer | `INPUT` -> `countDialog` + `setNumber` (min/max uit tabel) | werkt voor 38, 43, 66, 280, 389 (prompts uit `settings_overrides.toml`); andere INPUT-types onbekend | `:210,226`, `SettingUtils.kt:13` |
| Kleurkiezer | `colour_pallet` + `onDialogInput` | partieel: palette-klik gaat via `resume_countdialog` (`onDialogInput`), `pallet_colours`/`pallet_custom_clickzone` krijgen events maar hebben geen eigen handler; **testen in client** | `:85-92,99,234-254` |
| Reset-knoppen met bevestiging | 107 opaque chat, 109 split chat, 228 questlist, 468 volume, 58 keybinds | werkt | `:356-417` |
| Wipe playlist 1/2/3 | settings 490, 491, 492 | missing: `ConfirmationAction.NoOp`, doet na "Yes" niets (eigen muziek-playlist ontbreekt) | `:378-392` |
| Keybinds (esc to close, F-toetsen enz.) | `dropdown_buttons`, type KEYBIND | werkt: botsende toets wordt op 0 gezet. De hotkey-loadout (`osm_hotkey_*`) en `hotkey_settings_new` interface: **onbekend**, geen server-handler | `SettingUtils.kt:35-45` |
| Tooltip in interface / declutter | `tooltip_inside_if_clickzone`, `declutter_button_clickzone` | werkt (toggle varbit) | `:121,125` |
| Zoekbalk openen | `searchbar_image` zet `isSearching` en `listen_for_keyboard` | werkt voor het openen; de tekst-invoer zelf is client (`floater_search_listen_for_keyboard`); **testen in client** of typen en resultaten kloppen | `:109,157` |
| Zoeken vanuit een item (looting bag op4) | `SettingsSearch.open` -> cs2 5968 (`settings_search_override`) | werkt volgens code, **testen** | `SettingsSearch.kt`, `LootingBagScript.kt:44` |
| `dropdown_close` | transmitop=1 | geen handler; waarschijnlijk alleen sluiten client-side. **testen** | - |
| Standaardwaarden nieuw account | `settings_configs.default` + `account_default_vars` | werkt, getest | `:326-339`, `AccountDefaultsTest` |
| Persistentie | `Perm`-varps | volgens code ok; **niet getest per instelling** | zie boven |

### Settings zonder `settings_configs`-rij (57 ids, server doet niets generiek)

`12 14 15 30 31 32 44 45 52 53 58 74-80 107 108 109 117 148 158 167 168 169 211 228 267 310 315 318 319 341 342 345 349 351 361 393 395 407 411 412 438 440 468 489 490 491 492 495-499`

Daarvan zijn bekend en afgedekt: 15/168/310/393/45 (client), 30/31/32/319 (volume), 58/107/109/228/468
(reset-knoppen), 315 (level-up popup), 490-492 (NoOp). De rest (12, 14, 44, 52, 53, 74-80, 108, 117, 148,
158, 167?, 169, 211, 267, 318, 341, 342, 345, 349, 351, 361, 395, 407, 411, 412, 438, 440, 489, 495-499)
is **onbekend**: de types (SLIDER/BUTTON/TEXT/NOT_USED/DUNNO) staan alleen in de cache-structs, niet in de repo.
De agent van sub-taak A moet dit per id uitprinten.

## Wat ontbreekt (sub-taken, elk klein genoeg voor een agent)

**A. Inventaris uit de cache (eerst doen, klein).**
Schrijf een tijdelijke dump (test of `main` in `tools/`) die voor elk setting-id uit
`Settings.allSettings` + `nonSearchableCategories` print: id, naam, type, categorie, of er een
`settings_configs`-rij is, welke var, `desktop`/`mobile`/`ironman` vlaggen, `hasCustomCheck`. Sla het op als
`docs/agent-tasks/TD9-settings-lijst.md`. Doel: de 57 onbekende ids en alle niet-CHECKBOX types benoemen.
Geen gradle-bouw nodig voor de agent behalve `gradlew run` van de dump (hoofdchat start die).

**B. Persistentie controleren en vastleggen.**
Unit-test (alleen waar logica) niet nodig; wel een controle in de client (zie onder). Als een
settings-varp `Temp` blijkt, zet hem op `Perm` in het varp-config.

**C. Audio: sliders slepen betrouwbaar maken.**
`onPlayerLogin` -> `ifSetEvents(..., ScriptTrigger)` verplaatsen naar `onIfOpen("interface.settings_side")` en
`onIfOpen("interface.settings")` (net als `updateIfEvents()` in `SettingsSideScript.kt:23`), want de
componenten bestaan bij login nog niet. Controleer dat slepen (`*_slider_bobble`) en klikken beide werken en
dat muziek stopt bij volume 0 en hervat daarna. Test dat de legacy varp en desktop varbit gelijk blijven.

**D. Alle toplevels.**
`SettingsSideScript.kt:29` bindt alleen `component.toplevel_osrs_stretch:stone11`. Voeg de stone van de
overige toplevels (fixed `toplevel`, `toplevel_pre_eoc`, mobiel indien gebruikt) toe en controleer of het
Dodian-gameframe (`content/interfaces/gameframe/`) de settings-tab daar wel toont.
`DisplaySettingsScript.toggleClientType` mag niet `error()` gooien op een onbekende comsub; log en ga door.

**E. Sliders en overige types met eigen varp.**
Op basis van A: voor elke SLIDER die `slider_transmitted`/`sliderCustomOnOpScript` heeft en geen client-only
device option is, de waarde zetten in `SettingType.SLIDER -> {}` (`AllSettingsScript.kt:208`). Ook
`DUNNO`, `TEXT`, `INPUT_LIST` types doorlopen: nu valt alles buiten de lijst in
`else -> println("... not implemented")` (zou `logger` moeten zijn).

**F. Kleurkiezer afmaken.**
Controleer in de client: palette-klik, "custom" (hex-invoer), terugzetten naar standaardkleur, en dat
`varp.option_chat_colour_*` na de klik echt verandert. Zo nodig `onIfOverlayButton("component.colour_pallet:pallet_colours")`
en `pallet_custom_clickzone` toevoegen. Test tevens `settingsColourModalOpened` wordt gereset bij sluiten van de popup.

**G. Zoeken.**
Test in de client: typen in de zoekbalk, resultaten, categorie-klik beeindigt zoeken, Esc/hotkey, en
`SettingsSearch.open` (looting bag). Als typen niets doet: `floater_search_listen_for_keyboard` en
cs2 `settings_search_override` / `settings_show_keyboard` nalopen; reference is `settings.if3` onload
`settings_init(...)` (laatste argumenten `searchbar_image`, `search_text`).

**H. Muziek-playlists (490-492 en bijbehorende instellingen).**
Alleen als Dodian muziek-playlists wil; anders de knoppen verbergen of niets doen (zie vragen).
`ConfirmationAction.NoOp` vervangen door echte playlist-wipe op de varps die de playlist bewaren.

**I. Huisopties en bond pouch.**
`poh_options` heeft geen knop-handlers. Als er geen huis is in Dodian: knop verbergen of "Je hebt geen huis"-melding
sturen. Idem bond pouch.

**J. Keybinds en hotkey-loadouts.**
Controleer dat alle F-toets-instellingen (settings 16..28, 46-51 enz.) na instellen echt de juiste
tab openen (de `stone_*_key` varbits zijn client-gebruik, maar de server moet de dropdown-keuze bewaren) en dat
de `osm_hotkey_*` / `hotkey_settings_new` interface werkt of uit staat.

**K. Controleren dat server-gedrag erop reageert.**
Een setting heeft pas zin als de server het gebruikt. Lijst die server-logica nodig hebben, per setting nakijken:
`option_attackpriority`/`_npc` (combat), `take_ammo_toggle`/`take_runes_toggle`, `emptyondeath_*`,
loot/killcount-notificaties (38/40/41), drop-item-warnings (42, 43), alchemy-waarschuwing (66),
`option_level_up_message_disabled`, max-hit-drempel (280), auto-run drempel (389), accept aid,
XP-drops (staat apart in `content/interfaces/xp-drops`). Voor elk: bestaat er een plek waar de server de var leest?

## Buiten deze taak

Bank-interface (TD10), combat-tab, emote-/quest-tab, XP-drops-interface zelf (eigen module), nieuwe
instellingen toevoegen die OSRS niet heeft, mobiele layout (tenzij Dodian die gebruikt).

## Klaar als

- [ ] Elke rij in de tabellen hierboven staat op "werkt", "client-only" of is bewust uitgezet (zie vragen).
- [ ] Compileert (`gradlew :content:interfaces:settings:compileKotlin`).
- [ ] Tests alleen voor logica (volume-berekening, keybind-conflict, getal-limieten); geen tests voor pure wiring.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.
- [ ] Alle instellingen blijven na uit- en inloggen staan.

## Test in de client (door de hoofdchat, OpenRune dev-tools MCP, zie `docs/client-mcp.md`)

Voor elke categorie: `list_interfaces` -> `screenshot {interfaceId}` -> `dump_interface` (alle componenten) en
vergelijk met een echte OSRS-client. Per setting:

1. Klik: `click_component {componentId}` (packed id = group << 16 | child; settings = interface 134).
2. `get_var_history {sinceMs: 3000}` -> verandert de verwachte varp/varbit?
3. `get_script_history {sinceMs: 3000}` -> draaide de verwachte cs2?
4. Log uit en in (`type_chat`/logout-knop), `get_var_history` of `get_widget` -> staat de waarde er nog?

Concreet:
- Zijpaneel: `click_component` op `settings_tab`/`audio_tab`/`display_tab`; run-knop en `get_client_state`
  (`runEnergy`); sleep een volume-slider (`left_click_drag`-achtig via `click_component`/`set_widget`), kijk of de
  muziek stopt bij 0.
- Groot venster: `settings_side:settings_open`, doorloop `categories_clickzone` 0..9, kies een checkbox, dropdown,
  getalinvoer (`get_dialogue`/`type_chat`), kleur (palette-klik), reset-knop (bevestig `choice2`), zoekbalk
  (`type_chat` of toetsinvoer) en controleer resultaten.
- Persistentie: toggle 5 verschillende settings (checkbox, dropdown, getal, kleur, volume), uitloggen, inloggen,
  `dump_interface` en vergelijk.
- Voor een verse account: controleer de defaults (`AccountDefaultsTest` dekt dit al in code).

## Open vragen (voor de gebruiker)

1. Welke instellingen horen in Dodian niet thuis (accept aid, bond pouch, huisopties, muziek-playlists, PvP-
   en league-instellingen)? Verbergen of laten staan?
2. Gebruikt Dodian de mobiele layout en de "pre-EoC" layout, of alleen fixed/resizable? Bepaalt sub-taak D.
3. Moet `selectedCategory` van een attr naar een varbit (AGENTS.md "attrs zijn laatste redmiddel")? Klein, maar
   hoort bij schone code.
4. Zijn er in Dodian eigen instellingen die in OSRS niet bestaan? Zo ja, hoort die een eigen categorie te krijgen
   of in het bestaande venster?
5. Mag de agent van sub-taak A een tijdelijk dump-programma starten (vraagt `gradlew run` / cache), of doet de
   hoofdchat dat?

## Wat ik niet kon controleren

- De types en varps van de 57 settings zonder rij (staan alleen in de cache-structs).
- Of de `ifSetEvents` op de volume-sliders (login-timing) werken.
- Of settings-varps in de cache toevallig `Temp` zijn.
- Of de kleurkiezer en zoekbalk van begin tot eind werken.
- Of Dodian-combat de attack-priority-varps leest.
- `display_dynamic_setting_2` en `dropdown_close`: wat de client er in 240.2 mee doet.

## Voortgang

- 8 december: C, D en de opruimstap van E gedaan. De slider-events worden gezet als het paneel opent (getest in de client: muziekvolume slepen 5 -> 93), de settings-tab werkt op alle drie de toplevels, een onbekend client-type crasht niet meer. A, B, E (sliders), F-K wachten nog; H en I hangen af van de open vragen.
- 13 december: F-K nagelopen tegen de Jagex-cs2 (osrs-dumps). Gedaan in code: kleurkiezer (Save/Cancel via `resume_countdialog` -> `onDialogInput`, sluit de popup, reset `settings_colour_modal_opened` en `floater_chatbox_opened`; huidige kleur werd met +1 doorgegeven, nu goed; `chatbox_opened` blijft niet meer hangen na getalinvoer), reset-knoppen 108 en 489 erbij (en 91, 193, 198 in de reset-lijsten), playlist-wipe 490-492 (wist `varp.music_playlist_N_1..50`), knop 412 opent `hotkey_settings_new`, huisopties (tele/standaard-bouwmodus/deuren zetten de varbits; bouwmodus, viewer, expel, leave, servant geven een melding want er is geen POH), bond-knoppen geven een melding, `println` in `SettingUtils` is een logger. League-instellingen verbergt de client zelf (geen league-wereld); alle settings-varps zijn `Perm`. Zoeken en keybinds hebben geen server-wijziging nodig. Nog te testen in de client: kleurkiezer (palette, hex, Cancel, Esc), zoeken, 412, huisopties-knoppen, bond-knoppen, playlist-wipe, reset 108/489.
- 14 december: in de client getest. Gevonden en opgelost: sinds 8 december kwam geen enkele klik in het grote venster (checkbox, kleur, getal, reset) nog bij de server. De engine slaat een bereik `-1..-1` op als "-1 tot oneindig" en de laatste passende regel wint, dus de slider-events overschreven de `Op1`-events van `settings_clickzone`. De slider-regel staat nu eerst. Werkt in de client: checkbox (blijft na uit- en inloggen), kleurkiezer (Save zet de kleur en sluit, Esc sluit), getalinvoer vanuit de zoekresultaten (auto-run drempel 35), reset opaque chatkleuren, huisopties en bond-knoppen. Knop 412 (Hotkey settings) staat niet in het desktopmenu. Niet getest: playlist-wipe, reset 108/489.
- 14 december (K): server leest nu `take_ammo_toggle` (pickup van ammo gaat naar de gedragen ammo-stack of Dizana's quiver als die hetzelfde type heeft), `take_runes_toggle` (runes gaan naar een rune pouch die die rune al bevat), `alchemy_warning_valuethreshold` en `alchemy_warning_untradeables` (Yes/No-vraag voor High/Low Alchemy; waarde = GE-prijs, niet alch-waarde) en `emptyondeath_runepouch`/`_essencepouch` (zoals `_tacklebox`). Niet gedaan: bolt pouch, herb sack en seed box bestaan nog niet; knoppen 74-77 en 341 (gedrag niet bevestigd door wiki of cs2); 117/267 (de highlighting-clientscripts bestaan niet in deze cache, dus client-only). Nog te testen in de client.
