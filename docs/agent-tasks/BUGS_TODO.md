# Bugs en to-do (niet de T01-T44 takenlijst)

Status: ⬜ open · 🔧 bezig · 🧪 testen in de client · ❓ vraag aan de gebruiker · ✅ klaar · ⏸️ later · ❌ niet doen

Alles hieronder is nog open tenzij anders aangegeven. Dit bestand is de losse to-do/bug-lijst naast
de gestructureerde taken in `README.md` (T01-T44) en de roadmap in `docs/dodian-roadmap.md`.

---

## Bugs / fouten

| # | Beschrijving | Status |
|---|--------------|--------|
| B1 | Boss slain message wordt gebroadcast; moet een world message zijn die iedereen ziet (verduidelijking nodig: wat is nu het gedrag en wat moet het worden?). Nu een gewone game message voor iedere speler. Getest: de Ice Queen-kill gaf "Ice Queen has been slain by ... (Combat 126)"; de melding gaat naar alle online spelers. | ✅ |
| B2 | Home teleport animation moet hetzelfde zijn als alle andere teleports. De standaard home teleport gebruikt nu het gewone teleportpad. | ✅ |
| B3 | Shops moeten hetzelfde worden als op Dodian. Yanille en de cape shop zijn gedaan; de rest in T45. Zahur (Nardah) toont Talk-to/Trade en Trade opent de Herblore Store. Alle winkels uit Dodians catalogus getest in de client: General Store, Horvik, bow salesman, Aubury (Yanille en Varrock, met teleport naar Edgeville), slayer-winkel, Fishing Store (tanner) en Herblore Store (Zahur). | ✅ |
| B4 | Home teleport mag geen cooldown hebben (cooldown eraf). Cooldown weg voor alle home teleports. | ✅ |
| B5 | Wizard Distentor in de Magic Guild had geen teleport-functie. Opgelost: hij (en Aubury, Sedridor) tonen altijd Teleport; opencode's "Desentor" is weggehaald. | ✅ |
| B6 | Teleports boven in de Magic Tower mogen disabled worden voor nu; de objecten mogen voorlopig gewoon "portal" heten. (T47) | ✅ |
| B7 | Rockslide op Ice Mountain werkt niet; moet mineerbaar/passeerbaar zijn, alleen voor de uitvoerende speler, mining level 40. (T47) Gedaan op `loc.herorockslide` (2838,3517); door de gebruiker bevestigd als de goede rockslide. | ✅ |
| B8 | Ice Barrage van de Ice Queen zweeft halverwege de speler en start niet vanaf de voeten. (T50) Getest: het ijsblok van de barrage staat vanaf de voeten om de speler. | ✅ |
| B9 | Mazchna is de verkeerde NPC en geeft geen slayer-tasks. Spawn op `npc.slayer_master_2_mazchna`, de NPC die de slayer-dialoog kent. | ✅ |
| B10 | Ardy (Ardougne) skill-stalls (thieving kraampjes) werken niet. (T50) | ✅ |
| B11 | Geef de Armour Salesman een dialoog. Gedaan: Talk-to geeft een dialoog met winkel, hood en uitleg trimmed cape. | ✅ |
| B12 | Skillcape shop is helemaal leeg, ook als alle skills op 99 staan. Opgelost: toont nu alleen je 99-capes, trimmed vanaf 50M xp. | ✅ |
| B13 | Mac (Legends' Guild) moet alleen niet-combat skills checken voor de Rainbow Cape (eisen: lvl 10 HP, lvl 1 Attack, lvl 1 Strength, lvl 1 Defence, lvl 1 Prayer, lvl 1 Magic, lvl 1 Ranged); beloon met `pride24_cape` en hernoem die naar "skiller cape". Gedaan als T20-C: skiller max cape bij Mac. De eis-logica is gedekt door integratietests (99 non-combat, combat op 1, HP 10); Mac bood de cape aan in de client. | ✅ |
| B14 | Legends Guards bij de Legends Gate missen. `npc.legends_guild_guard1` op 2727,3349 en 2730,3349, zoals Dodian. | ✅ |
| B15 | Verwijder de banker in de Legends' Guild (boven is een bank). (T47) | ✅ |
| B16 | Disabled teleports hebben nu een naam; noem deze "Unknown Teleport". Naam en omschrijving "Unknown Teleport". | ✅ |
| B17 | Taverley Dungeon, alle upper floors vereisen een crystal key. (T46) | ✅ |
| B18 | Disable Cerberus lair met de melding "It looks scary in there, you better stay out for now." of soortgelijk. (T47) | ✅ |
| B19 | Alle Slayer-monsters die in Dodian alleen met task gedood mogen worden, moeten dat hier ook. (T49) | ✅ |
| B20 | Death instelbaar maken: niets verliezen bij dood tenzij in de Wilderness (daar OSRS-regels), of alle OSRS-regels bij dood. (T48) Nu instelbaar in game.yml (`gameplay.death`): items houden buiten/in de Wilderness, gravestones in de Wilderness, Death's Office-tutorial. Death's Office alleen nog voor gravestones. | ✅ |
| B21 | Crystal key vereist chissel. Opencode's chisel-check op de crystal chest is weggehaald (Dodian heeft hem niet). De gebruiker koos: de twee helften samenvoegen vraagt een chisel in je inventory. | ✅ |
| B22 | Keys mogen niet dropable zijn, wel destroy; ook niet verhandelbaar (no-trade). Vijfde optie "Destroy" in plaats van "Drop"; niet verhandelbaar. | ✅ |
| B23 | Shiny key werkt niet op key-plekken (Yanille Dungeon) (T46) Op Dodian werkt de shiny key alleen item-op-item op sleutels, nooit op deuren; zo is het hier ook. De gebruiker koos een loper: met de shiny key in inventory of bank tellen de red, orange, yellow en crystal key als aanwezig (deuren, obstakels, key-NPCs, slayer). | ✅ |
| B24 | Yanille Dungeon agility-objecten mogen geen agility XP geven. (T46) Getest: monkeybars, ledge, pipe en rode deur geven geen XP en werken ook met de shiny key. | ✅ |
| B25 | Taverley Dungeon agility-objecten mogen geen agility XP geven. (T46) | ✅ |
| B26 | Voeg de Gnome Tree Stronghold toe. Alleen de teleport (2461, 3444) staat aan. | ✅ |
| B27 | Disable spirit trees. Spirit trees zeggen dat ze rusten. Er staan geen spirit trees in de wereld; een neergezette spirit tree zegt in een dialoog dat hij je nog nergens heen kan brengen. | ✅ |
| B28 | Run energy altijd vol houden voor iedereen, behalve in de Wilderness (daar geldt het normale OSRS-gedrag). (T48) | ✅ |
| B29 | Webs slashen (bijv. Yanille 2569,3118) doet niets: er is geen web-script. Voorheen teleporteerde het je per ongeluk naar de Wilderness; dat is opgelost. Opgelost 12 december: slashen kan met een scherp wapen (getest in de Wilderness). | ✅ |
| B30 | Uitloggen in een random-event-kamer. Opnieuw getest op 16 december met de maze: in orde. Het event stopt en je staat weer op je oude plek (na een crash: Yanille). De lege wereld bij de volgende login is opgelost: de logout wacht nu tot de client de kamer uit is. Getest met de mime (visit) en de maze (room): uitloggen, inloggen, de wereld is gewoon zichtbaar. | ✅ |
| B31 | Settings, "Quest list sorting": de 12e keuze ("Classic") valt onder de rand van het settings-venster en is niet aan te klikken. Besloten 16 december: niet oplossen, de quests worden mogelijk nog aangepast. | ❌ |

---

## Nieuwe to-do's

| # | Beschrijving | Status |
|---|--------------|--------|
| TD1 | Central cache server | ⬜ |
| TD2 | Central server en admintool samenvoegen tot een goede, niet-scratchy tool | ⬜ |
| TD3 | phpBB forum opzetten met board / news / homepage / discord. Draait op `uberon.net` (28 december) | ✅ |
| TD4 | Central server login koppelen aan phpBB login. Uitgewerkt samen met TD5: [forumregistratie](TD4-TD5-forumregistratie.md). Gebouwd; de teststappen nog doorlopen. | 🧪 |
| TD5 | Account creation koppelen aan phpBB en central server ([forumregistratie](TD4-TD5-forumregistratie.md)); gebouwd, de teststappen nog doorlopen | 🧪 |
| TD6 | Website met phpBB (forum en portal op `uberon.net`) | 🧪 |
| TD7 | Webclient: ClientLabs, via `web.uberon.net` | ✅ |
| TD8 | RSPROX custom build voor Uberon; wordt gebouwd in `../uber-osrs-launcher` | 🔧 |
| TD9 | [Settings-menu's](TD9-settings-menus.md) van de client volledig werkend maken. Nagelopen op 16 december met een script dat elke instelling aanklikt en de var controleert: alle ~150 checkboxen en ~20 dropdowns zetten hun waarde en weer terug, sliders slepen werkt, en de knoppen "Enable/Disable tablet warnings" en "Enable/Disable Wilderness teleport warnings" zijn gebouwd. Over: B31. | ✅ |
| TD10 | [Bank-interface](TD10-bank-interface.md) volledig werkend maken: alle knoppen, tabs, instellingen (bank settings-menu, placeholders, noted/item, quantity, rearrange, zoeken, inventory/equipment storen, worn items, PIN-instellingen) doen wat ze in OSRS doen. Keuzes gemaakt. Gebouwd en getest 12 december: bank-PIN (instellen, bevestigen, vragen na inloggen), Empty containers, quiver (Dizana's). Potion storage en GIM verborgen (GIM komt bij de Group Ironman-modus). Bank tags werken sinds 12 december (RuneLite-scripts blijven byte-gelijk aan Jagex). De andere knoppen zijn 12 december in de client nagelopen en werken, ook "Deposit Lock Settings" (13 december gebouwd). | ✅ |
| TD11 | Gameserver: `GameDatabase` maakt geen nieuwe databaseverbinding als Postgres een stille verbinding verbreekt. Na ruim 8 uur zonder spelers geeft inloggen "Connection is closed" en helpt alleen een herstart. De verbinding moet gecontroleerd en zo nodig opnieuw geopend worden. Gezien 17 december. Opgelost 26 december: `GameDatabase` controleert de verbinding vóór elke transactie en verbindt zo nodig opnieuw (`GameDatabaseReconnectTest`); nog een nacht laten staan op Unraid. | 🧪 |
| TD12 | Gameserver: `character_progress.last_login` slaat de lokale tijd op in een `TIMESTAMP` zonder tijdzone. Central en het beheerpaneel lezen die als UTC en tonen de laatste login daardoor een uur te laat. Opslaan als UTC (of `TIMESTAMPTZ`). De container op Unraid draait in UTC, dus daar speelt het niet; op de pc nog wel. | ⬜ |
| TD13 | Gameserver: race bij uitloggen. `PlayerLogoutProcessor` meldt het uitloggen aan Central voordat de save is weggeschreven, dus een snelle login op een andere world kan een oude save laden. Opgelost: Central hoort het uitloggen pas na de laatste save (`SessionStateEvent.LogoutSaved`), en een save die ouder is dan een bewerking in het beheerpaneel wordt geweigerd (`save_version`). | ✅ |
| TD17 | 2FA voor spelers en staff, zelf gebouwd in de forumextensie (`dodian/gamelink`): aanzetten op het forum met een authenticator-app en herstelcodes, code vragen bij de forumlogin en bij het inloggen in de game. De gameserver en Central hebben al kolommen voor het geheim en de herstelcodes (V20, V24) en een TOTP-controle bij het inloggen. Bestaande phpBB-extensie (`paul999/phpbb_2fa`) is sinds 2020 niet bijgewerkt. Eerst een spec. | ⬜ |
| TD19 | [Bugtracker](TD19-bugtracker.md): bugs uit Discord, ingedeeld door Qwen, in een privélijst op GitHub die Claude Code kan oppakken. Ook vanaf het forum ([TD20](TD20-forum-bugs.md)). Ontwerp akkoord; [bouwplan](TD19-bouwplan.md) ligt klaar. | ✅ |
| TD23 | [Droplijst op het forum](TD23-droplijst.md): Dodian-drops met plaatjes uit de cache, eigen container en forumplugin. Live sinds 29 december 2026. | ✅ |

---

## Opmerkingen

- De taken T01–T44 staan in `agent-tasks/README.md` met status per taak (⬜ / ✏️ / 📄 / 🔧 / 🧪 / ✅ / ⏸️ / ❌).
- De roadmap staat in `docs/dodian-roadmap.md` (hoofdstuk 4: "Nog te doen voor een Dodian-kloon").
- Open vragen en besluiten staan in `agent-tasks/vragen.md`.
- Nieuwe content-taken volgen het sjabloon in `agent-tasks/_sjabloon.md` en krijgen een eigen `Txx-*.md` spec.
- Code, comments en commitberichten blijven Engels; docs en overleg met de gebruiker zijn in het Nederlands.

---

## MCP test instructies (voor later uitvoeren)

De MCP-server draait op `http://127.0.0.1:7780/mcp` (OpenRune-Developer-Tools plugin in de client). Belangrijke tools: `walk_to`, `interact_npc`, `interact_object`, `click_component`, `get_dialogue`, `continue_dialogue`, `select_option`, `get_inventory`, `get_skills`, `get_var`, `get_var_history`, `get_chat_history`, `list_interfaces`, `dump_interface`, `screenshot`, `type_chat`, `wait_for`.

Test stappen per opgeloste bug:

| Bug | Wat testen | Hoe (via MCP) |
|-----|-----------|---------------|
| B16 | Disabled teleport zegt "Unknown Teleport" | `walk_to` naar een disabled teleport (bijv. Civitas illa Fortis, Gnome Stronghold, Pandemonium, Woodcutting Guild), klik erop via `click_component` of `interact_object`, check chat dat "Unknown Teleport" verschijnt |
| B4 | Home teleport zonder cooldown | `walk_to` naar home teleport object, klik, check dat er geen "You need to wait..." melding komt en de teleport direct werkt |
| B1 | Boss slain message = world message | Dood een boss, check via `get_chat_history` dat iedereen de melding ziet (niet alleen de speler) |
| B2 | Home teleport animation = andere teleports | Gebruik home teleport, kijk of de animatie hetzelfde is als bijv. Varrock teleport |
| B5 | Wizard Desentor in Magic Guild heeft teleport-functie | `interact_npc` met Wizard Desentor, check of er een teleport optie is |
| B12 | Skillcape shop niet leeg bij level 99 | `interact_npc` met skillcape verkoper, open shop, check dat capes zichtbaar zijn |
| B13 | Mac beloon met skiller cape (pride24_cape) bij alleen niet-combat skills | Zorg dat alleen niet-combat skills 99 zijn, spreek Mac, check of je skiller cape krijgt |
| B16 | (zie boven) | |
| B21 | Crystal key vereist chissel | Voeg de twee sleutelhelften samen zonder chisel (melding, geen key) en met chisel (crystal key) |
| B22 | Keys: niet dropable, wel destroy, niet verhandelbaar | Probeer een key te droppen (mag niet), te vernietigen (mag), te ruilen (mag niet) |
| B23 | Shiny key werkt op Yanille Dungeon key-plekken | Gebruik shiny key op de juiste deur/object in Yanille Dungeon |
| B27 | Spirit trees disabled | Probeer een spirit tree te gebruiken, check dat deze disabled is |
| B28 | Run energy vol behalve in Wilderness | Loop buiten Wilderness, check dat run energy op 100% blijft; loop in Wilderness, check dat deze normaal daalt |

**Belangrijk:** De MCP-agent kan zelf niet inloggen (login scherm reageert niet op MCP clicks). Jij moet eerst handmatig inloggen in de client, daarna kan de MCP gebruikt worden voor testen.

