# T45: alle Dodian-winkels, en Aubury in Yanille

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bug:** B3

## Doel

Elke winkel die op Dodian open kan, staat hier op dezelfde plek, bij dezelfde verkoper, met dezelfde
voorraad. Aubury in Yanille verkoopt runen en teleporteert naar Edgeville.

## Hoe het op Dodian werkt

`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/`:

- `shop/catalog/*.kt`: de voorraad per winkel. Alleen winkels in deze catalogus kunnen open;
  `Client.openUpShop` zegt anders "This shop is currently unavailable." De oude `WanneShop`-nummers
  (2, 4-8, 16, 22, 30, 32, 33, 35, 36) staan niet in de catalogus en bestaan dus niet.
- `npc/*.kt`: wie welke winkel opent en waar die staat (`NpcSpawnDef` / `point(x, y)`), plus de
  dialoog (`talkTo`, `trade`). `engine/systems/dialogue/DialogueOptionService.kt` opent een paar
  winkels vanuit oude dialogen (Jatix: shop 39).
- `sellModifier`/`buyModifier`: 1 = de winkel koopt alles in (general store), 2 = alleen de eigen
  voorraad, 3 = koopt niets in.
- Aubury (`npc/Aubury.kt`, npc 637) staat op 2594,3104 (Yanille) en 3253,3402 (Varrock). Talk-to:
  "Do you want to buy some runes?" met Yes/No; Trade: Aubury's Magic Store; Teleport: naar Edgeville
  3086,3488 (willekeurig binnen 2 tegels), bericht "Welcome to Edgeville!".

## Wat er al is

- Voorbeeld om te kopiëren: `content/areas/city/yanille/src/main/kotlin/.../npcs/YanilleShops.kt`
  met `pack/src/main/resources/pack/configs/yanille_shops.toml`. Daar zijn General Store (Yanille),
  Weapon and Armour (Horvik) en Range Store (bow salesman) al gedaan. Elke Dodian-verkoper is een
  eigen kopie (`[[npc]] id = "npc.yanille_x" inherit = "npc.<osrs>"`), zodat de OSRS-winkel van die
  NPC elders blijft werken. De spawn in `.data/raw-cache/map/npcs/<stad>.toml` wijst naar de kopie.
- **Belangrijk:** zet nooit `isServerOnly = true` op een `[[inventory]]` met een eigen id. Dan kent de
  client de grootte niet en toont hij een lege winkel.
- Cape Shop en teamcapes: klaar (`content/other/skillcapes`), niet aankomen.
- Aubury in Yanille staat in `.data/raw-cache/map/npcs/yanille.toml` als `npc.aubury_2op`. Aubury
  in Varrock (`content/skills/runecrafting`, op4 = teleport naar de essence mine) blijft zoals hij is.

## Wat de agent moet doen

1. Loop alle catalogus-winkels langs (3, 9, 10, 11, 15, 18, 19/39, 20, 25, 40; niet 34 en 55) en zoek
   per winkel wie hem opent en waar die staat. Maak een tabel in `T45-resultaat.md`: winkel,
   verkoper (Dodian npc-id), plek, de NPC en spawn bij ons, wat je gedaan hebt. Winkels die op Dodian
   door niemand geopend worden: alleen in de tabel noteren, niet bouwen.
2. Bouw de ontbrekende winkels zoals in `YanilleShops.kt`: kopie-NPC, spawn op de Dodian-plek,
   `[[inventory]]` met de Dodian-voorraad (`allStock = true` alleen bij modifier 1), korte dialoog bij
   Talk-to als Dodian er een heeft, anders een korte eigen dialoog in dezelfde stijl. Zet de code in
   de content-module van de stad waar de verkoper staat.
3. Ook de General Store in Varrock (Dodian 3216,3416) en Aubury's Magic Store.
4. Aubury in Yanille: een kopie `npc.yanille_aubury` (inherit van de Aubury-variant mét Teleport,
   `npc.aubury_3op`), met Talk-to en Trade zoals hierboven en Teleport naar Edgeville zoals Dodian.
   Gebruik voor de teleport dezelfde animatie/gfx als de andere teleports op de server (zoek hoe
   `WizardDistentor.kt` of `SpellTeleportScript.kt` teleporteert).
5. Item-namen: zoek het gameval-symbool bij elk Dodian-item-id op in de cache (bijvoorbeeld met een
   tijdelijke integratietest die `RSCM.getReverseMapping(RSCMType.OBJ, id)` print, en verwijder die
   daarna). Gamevals altijd voluit.

## Eigen id's

npc 64963-64975, inv 64963-64975. Controleer met
`grep -rn "= <id>$" content --include=gamevals.toml` dat ze vrij zijn in die tabel.

## Buiten deze taak

Geen cache-build, geen server, geen commit, niet inloggen. Prijzen volgen de OSRS-waarde (Dodian
gebruikt een eigen prijstabel); koop 100%, inkoop 40% (general) of 60% (de rest), verandering 3%.
Slayer-masters niet aanpassen behalve hun Trade-optie (de slayer-dialoog is van T17).

## Klaar als

- [ ] Elke aangepaste module compileert (`gradlew :content:...:compileKotlin`).
- [ ] `T45-resultaat.md` met de tabel.
- [ ] Lijst van nieuwe gamevals en spawns voor de hoofdchat.

## Test in de client (door de hoofdchat)

Bij elke verkoper Talk-to en Trade; de winkel is gevuld en de voorraad klopt met Dodian. Aubury in
Yanille: Teleport brengt je naar Edgeville.
