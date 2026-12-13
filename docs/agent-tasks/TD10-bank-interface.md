# TD10: bank-interface volledig werkend

**Model:** Sonnet (inventaris + deeltaken) · **Status:** ✏️ inventaris klaar, deeltaken nog niet gestart

Alles is uit de code gehaald (statisch, niets gedraaid). Wat niet uit code te bewijzen is staat als
"onbekend, testen in client". Bronnen: `content/interfaces/bank/`, `content/generic/generic-locs/.../banks/BankLocs.kt`,
`content/generic/generic-npcs/.../banker/Banker.kt`, `content/other/looting-bag/`, `content/interfaces/deposit-box/`,
en de dumps `interface/bankmain.if3`, `interface/bankside.if3` + `[clientscript,bankmain_*]` / `bankmenu_*`
uit https://github.com/Joshua-F/osrs-dumps (lokale kopie: `C:\Users\Jeroen\AppData\Local\Temp\claude\bank-inv\`).

Paden hieronder zijn relatief aan `content/interfaces/bank/src/main/kotlin/org/rsmod/content/interfaces/bank/`.
`BankInvScript.kt` = `scripts/BankInvScript.kt`.

## Doel

Elke knop, tab en instelling van de OSRS-bank doet op open-dodian wat hij in OSRS doet, en elke
instelling blijft staan na uitloggen. Geen item kan verdubbeld of kwijtraken.

## Hoe de bank in elkaar zit (belangrijk voor de agent)

- De **client** (CS2) doet veel zelf: zoeken (`bankmain_search_toggle` -> meslayer mode objsearch), tab
  wisselen/tekenen (`bankmain_switchtab`), het uiterlijk van de knoppen, tooltips, de animatie van de
  deposit-knoppen, banktags. De client schrijft ook zelf varbits (`%bank_insertmode = ...`).
- De **server** moet daarnaast dezelfde varbit zetten bij `onIfModalButton` (anders gaat de waarde verloren
  bij herinlog, en gebruikt de server een oude waarde bij withdraw). Dat doet `BankSettingsScript` voor de
  meeste knoppen. Een knop die de client alleen lokaal verwerkt en waarvoor de server niets heeft, is dus
  alleen "werkt" voor de sessie; wordt niet bewaard.
- Itemverkeer: `BankInvScript.kt` (`invMoveFromSlot`, `invMoveInv`, `invDeposit`, tab-slots via varbits
  `bank_tab_1..9/main`).

## Huidige staat

Legenda: ✅ werkt (code aanwezig, en/of integratietest) · 🟡 gedeeltelijk · ❌ ontbreekt · ❓ onbekend, testen in client.

### Hoofdknoppen / items

| Onderdeel | Component / gameval | Handler (file:line) | Status |
|---|---|---|---|
| Item uit bank halen: Op1 (default qty), 2=1, 3=5, 4=10, 5=laatste X, 6=X-dialoog, 7=alles, 8=alles-min-1, 9=alles + placeholder | `component.bankmain:items` | `BankInvScript.kt:90,120-188` | ✅ (tests: `BankInvScriptTest` withdraw-cases) |
| Examine (Op10) | idem | `BankInvScript.kt:112-117` | ✅ |
| Placeholder aanklikken verwijdert hem | idem | `BankInvScript.kt:124-128` | ✅ geen test |
| Bank filler aanklikken (Release / Clear all) | `obj.bank_filler` | `BankInvScript.kt:129-137`, `removeFillers` `:908` | 🟡 geen test, geen dupe-test |
| Noted/Item (`bank_withdrawnotes`) | `component.bankmain:note` | `BankSettingsScript.kt:20` | ✅ (cert-test aanwezig) |
| Swap/Insert (`bank_insertmode`) | `component.bankmain:swap_insert` | `BankSettingsScript.kt:19` + `dragMainInv*` `BankInvScript.kt:607-805` | ✅ (tests: shift/swap in `QuirksTest`) |
| Always set placeholders (`bank_leaveplaceholders`) | `component.bankmain:placeholder` | `BankSettingsScript.kt:21`; gebruikt in `:120-188` (`placehold=`) | ✅ placeholder-aanmaak zelf: geen test |
| Quantity 1/5/10/All | `component.bankmain:quantity1/5/10/all` | `BankSettingsScript.kt:22-25,226` | ✅ |
| Quantity X (Op1 kiest, Op2 = "Set custom quantity" met dialoog) | `component.bankmain:quantityx` | `BankSettingsScript.kt:26,243-248` | ✅ (let op: `lastQtyInput==0` valt terug op qty 1) |
| Zoeken | `component.bankmain:search` | geen server-handler nodig; server sluit meslayer op sluiten `BankOpenScript.kt:85` | ❓ client-zoeken filtert zelf; testen met typen + item pakken uit zoekresultaat (slot-index!) |
| Capaciteit + tooltip | `component.bankmain:capacity` | `BankOpenScript.kt:66-73`, `setDefaultCapacity` `BankInvScript.kt:1266` (800 + `varbit.bank_extra_blocks_purchased` bij banker) | ✅ ❓ Dodian-capaciteit nog niet vastgelegd (zie vragen) |

### Tabs

| Onderdeel | Component | Handler | Status |
|---|---|---|---|
| Tab selecteren (Op1), lege tab-melding | `component.bankmain:tabs` (comsub 10 = main, 11-19 = tab 1-9) | `selectTab` `BankInvScript.kt:841-865` | ✅ |
| Tab samenvouwen ("Collapse tab", Op6) | idem | `collapseTab` `:938-994` | ✅ (geen directe test; compress-tests dekken deels) |
| Release placeholders van tab (Op7) | idem | `removePlaceholders(tab)` `:867` | ✅ geen test |
| Item naar tab slepen / nieuwe tab maken | `bankmain:items` -> `bankmain:tabs` drag | `dragIntoTab` `:807-840`, extended slots `:635` | ✅ (tests: `drag between tab invs`, `drag into extended tab slots`) |
| Tabs onderling verslepen | `bankmain:tabs` drag | `dragTab` `:539` | ✅ (`drag bank tabs`) |
| Bank comprimeren bij sluiten | `queue.bank_compress` | `BankOpenScript.kt:89`, `compressBank` `:1085` | ✅ (`compress bank on close`) |
| Tab-weergave (item / cijfers / Romeins) | `component.bankmain:dropdown_content` (`bank_tab_display`) | `BankSettingsScript.kt:29,251-260` | ✅ ❓ `else -> throw NotImplementedError` bij onverwachte comsub (comsub 1/3/5 aangenomen: in client controleren) |
| Tab hernoemen / rename | bestaat niet in OSRS-bank zelf (dat zijn banktags) | n.v.t. | n.v.t. |
| Banktags (tag-tabs, import/export) | `bankmain:banktags_*` | geen server-code | ❓ in OSRS volledig CS2 + varcs/serverside-vars (`bank_serverside_vars`); testen of tag-pad crasht of niets doet |

### Settings-menu (tandwiel `bankmain:menu_button`)

| Onderdeel | Component | Handler | Status |
|---|---|---|---|
| Incinerator aan/uit | `incinerator_toggle` (`bank_showincinerator`) | `BankSettingsScript.kt:30` | ✅ |
| Incinerator zelf (item slepen op target, confirm) | `component.bankmain:incinerator_confirm` | `incinerate` `BankInvScript.kt:1104-1122`; events `BankOpenScript.kt:186` | ✅ geen test (item verdwijnt, geen dupe-risico maar wel test voor "obj komt niet overeen") |
| Bank tutorial-knop tonen/verbergen | `banktut_toggle` (`bank_hidebanktut`) | `BankSettingsScript.kt:31` | ✅ |
| Bank tutorial (knop zelf) | `component.bankmain:bank_tut` | `BankTutorialScript.kt:27-95` | ✅ ❓ |
| Side-ops (extra klik op inventory) | `sideops_toggle` (`bank_hidesideops`) | `BankSettingsScript.kt:32,262` | ✅ |
| Deposit-inventory-knop tonen | `depositinv_toggle` (`bank_hidedepositinv`) | `BankSettingsScript.kt:33` | ✅ |
| Deposit-worn-knop tonen | `depositworn_toggle` (`bank_hidedepositworn`) | `BankSettingsScript.kt:34` | ✅ |
| Release placeholders (alle) | `release_placeholders` | `BankSettingsScript.kt:35,267`; `releasePlaceholders` `BankInvScript.kt:1207`, `removePlaceholders()` `:888` | ✅ geen test |
| Bank fillers 1/10/50/X/All + Fill | `bank_filler_1/10/50/x/all`, `bank_filler_confirm` | `BankSettingsScript.kt:36-41,274`; `addBankFillers` `BankInvScript.kt:1224-1262` | 🟡 geen test. Verdachte plek: telt `completed >= count` i.p.v. `cappedCount` (kan over de capaciteit vullen met `count` > vrije ruimte? `emptySlots` is wel begrensd) en filler gaat altijd in main-tab: controleren |
| "Empty containers" knop onderaan en toggle | `component.bankmain:depositcontainers`, `depositcontainers_toggle` (`bank_hidedepositcontainers`) | geen | ❌ (OSRS: stort herb sack / gem bag / rune pouch / seed box e.d.). Dodian heeft deze containers waarschijnlijk niet, dus verbergen of negeren |
| Bank ops toggle | `bankops_toggle` (`bank_bankops_toggle_on`) | geen | ❌ alleen lokaal door client; niet bewaard bij herinlog |
| Deposit potion toggle | `depositpotion_toggle` (`bank_depositpotion`) | geen | ❌ idem (hoort bij potion store, ontbreekt) |
| Chugging barrel toggle | `chuggingbarrel_toggle` (`bank_chugging_fill_open`) | geen | ❌ n.v.t. voor Dodian; verbergen |
| "Forget popup tab" toggle | `popup_tab_forgetpos` (`bank_setting_forget_popup`) | geen | ❌ mobiel/popup; niet bewaard |
| Potion store | `potionstore_*` | geen | ❌ buiten scope Dodian (OSRS-feature) |
| GIM-opslag | `gim_storage`, `bank_gimstorage_draw` | geen | ❌ n.v.t. |
| Locks (inventory slot locks) | `locks` (op1/op2) | geen | ❌ |

### Worn items / inventory-kant (`bankside`)

| Onderdeel | Component | Handler | Status |
|---|---|---|---|
| Inventory-deposit: Op2 = default qty, 3=1, 4=5, 5=10, 6=laatste X, 7=X, 8=alles | `component.bankside:items` | `sideInvOp` `BankInvScript.kt:190-216`; `invDeposit` `:253-340` | ✅ (tests: deposit single/full/unbankable/MAX_VALUE) |
| Op1/Op9 inventory: eten, drinken, aantrekken (extra op) | idem | `clickBanksideExtraOp` `:1152`, `setBanksideExtraOps` `PlayerExtensions.kt:45-93` | ✅ (test: `BankEquipmentTest` in generic-locs) ❓ extra-ops voor Dodian-items |
| Deposit inventory | `component.bankmain:depositinv` | `depositInv` `:363` | ✅ |
| Deposit worn | `component.bankmain:depositworn` | `depositWorn` `:371` | ✅ (`deposit full worn`) |
| Unbankable items (`params.no_bank`) | - | `depositInventory` `:387` | ✅ |
| Worn items-weergave (stats, bonussen, undead/slayer) | `bankmain:stabatt` e.d. | `setBankWornBonuses` `PlayerExtensions.kt:95-128` | ✅ ❓ waarden vs. wiki |
| Worn item uittrekken (Op1) / deponeren (Op2) / examine (Op10) | `component.bankmain:wornslot0..13` | loop `BankInvScript.kt:104-107`, `wornOp` `:1174-1205` | ✅ |
| Worn-lijst in bankside (Op1 aantrekken, Op9 deponeren) | `component.bankside:wornops` | `wornInvOp` `:344-361`; `BankEquipmentTest` | ✅ |
| Pijlenkoker-extra-slot (Dizana) | `extra_quiver_ammo` (op1/2/10) | geen | ❌ n.v.t. (Dodian heeft geen Dizana's quiver). Verbergen of negeren |
| Sleep inventory / worn in bank (rearrange side) | `bankside:items`, `wornops` | `dragSideInv` `:600` | ✅ (`drag side inv`) |
| Looting bag in bank: items | `component.bankside:lootingbag_items` | `lootingBagOp` `:218-242` | ✅ (LootingBagTest) |
| Looting bag: "Bank all" | `component.bankside:lootingbag_bankall` | `depositLootingBag` `:244` | ✅ geen test |
| View-wissel inventory/looting bag (`bank_viewcontainer`) | `bankside_switchview` (CS2) | `LootingBagScript.kt:46` zet 1; `BankOpenScript.kt:76` reset 0 | ❓ client wisselen; werkt de view terug na her-openen |
| Rune pouch / andere containers in bank-side | `bankside_runepouch_*` | geen | ❌ buiten scope |

### Openen / toegang

| Onderdeel | Handler | Status |
|---|---|---|
| Bank booth/chest: Bank (Op1/2), Collect (Op3), noted->unnoted gebruiken | `BankLocs.kt:17-24` | ✅ |
| Banker NPC: Bank (Op3), Collect (Op4), praten, bank-slots kopen | `Banker.kt:36-47`, `BankSpaceShop` | ✅ ❓ Dodian-bankers/booths aanwezig? |
| Ultimate ironman blokkade | `BankAccess.kt:6`, `BankOpenScript.kt:56` | ✅ |
| Deposit box (aparte interface) | module `content/interfaces/deposit-box` | ❓ buiten deze taak tenzij gevraagd; eigen quantity/worn-toggle bestaan |

### Bank PIN

| Onderdeel | Handler | Status |
|---|---|---|
| PIN-instellingen openen | `Banker.kt:212` (`ifOpenMainModal("interface.bankpin_settings")`) | 🟡 interface opent, geen server-handlers voor knoppen |
| PIN invoeren/instellen/verwijderen (`interface.bankpin_*`, CS2 `bankpin_keypad_init`) | geen (grep op `bankpin` vindt alleen Banker.kt en een foundry-winkel) | ❌ geen opslag van PIN, geen controle bij openen. Dodian heeft dit mogelijk niet: zie vragen |

### Tests

- `src/integration/.../BankInvScriptTest.kt`: withdraw (enkel, MAX_VALUE, niet-notable, boven capaciteit voor stapelbaar en
  niet-stapelbaar), deposit (enkel, MAX_VALUE, volle inv, volle worn, unbankable enkel/inv), deposit in focused tab,
  drag side/main/tabs/into tab, compress on close.
- `BankInvScriptQuirksTest.kt`: meldingen, extended tab slots, shift-richtingen, tab-compress bij deposit.
- `generic-locs/.../BankEquipmentTest.kt`: equip via bankside.
- **Niet gedekt**: placeholders (aanmaken, vrijgeven, Op9), bank fillers (fill, clear), incinerator, collapse tab,
  quantity-modes (`resolveLeftClickQty` incl. X), withdraw "all but one", withdraw met `cert` voor stapelbare items,
  `invDeposit` op looting bag (twee-inventory dupe-pad), `depositLootingBag`, same-tick dubbele clicks.

## Wat ontbreekt (deelopdrachten, elk voor één agent)

Eerst A en B (hoogste risico), de rest los.

**A. Dupe-tests voor bestaande itemstromen (verplicht per `AGENTS.md`)**
- A1. Placeholders: withdraw-all met `alwaysPlacehold` en Op9 maakt precies één placeholder, stack-overflow, placeholder
  aanklikken verwijdert alleen de placeholder, "Release all" laat echte items staan. Telt elk obj vóór/na.
- A2. Withdraw-qty: `QuantityMode.One/Five/Ten/X/All`, Op8 (alles min 1 bij count 1), X met `lastQtyInput=0`, bron
  verdwijnt tussen check en take (bank slot al leeg -> geen crash, `resendSlot`), vol inventaris rolt volledig terug,
  stapelbaar `Int.MAX_VALUE` in inventaris.
- A3. Deposit-looting-bag en `lootingBagOp`/`depositLootingBag`: volle bank, unbankable, gedeeltelijk deponeren, telling.
- A4. Bank fillers: `addBankFillers` (cap op capaciteit, count X/All, vrije slots), `removeFillers`, filler telt niet als dupe.
- A5. Incinerator: obj komt niet overeen met slot, placeholder, lege slot, item echt weg en `HeldDropEvents.Dispose` komt.
- A6. Tab: `collapseTab`, `removePlaceholders(tab)` met placeholders in meerdere tabs; telling van tab-groottes blijft kloppen.

**B. Instellingen die nu niet bewaard worden of niet geldig zijn (klein)**
- B1. `selectTabDisplay`: `throw NotImplementedError` vervangen door negeren + resend, bevestig comsubs 1/3/5 in client.
- B2. Beslissen en afhandelen van `depositcontainers`, `bankops_toggle`, `depositpotion_toggle`, `chuggingbarrel_toggle`,
  `popup_tab_forgetpos`, `potionstore_button`, `gim_storage`, `locks`, `extra_quiver_ammo`: per knop kiezen
  (a) verbergen in de interface (`ifSetHide`), (b) server-handler met varbit-toggle zodat het bewaard wordt, (c) negeren.
  Voorstel: alles wat niet in Dodian bestaat verbergen (zie vragen).
- B3. `onUnimplementedIf...`-achtig vangnet of log zodat een knop zonder handler zichtbaar wordt (nu stil).

**C. Zoeken, tags, tab-gedrag (vooral testen)**
- C1. Zoeken: zoek op "rune", haal item uit zoekresultaat, controleer juiste slot en dat withdraw/placeholder werkt (client-slot
  vs `bank[slot]`); sluit meslayer bij tab-klik (staat in `selectTab`).
- C2. Banktags: uitzoeken of het tag-pad iets op de server nodig heeft (`bank_serverside_vars`) of veilig client-only is.

**D. Bank PIN (alleen als Dodian het wil)**
- D1. Opslag (varp/varbit of DB), instellen / wijzigen / verwijderen (`interface.bankpin_*`), controle bij `tryOpenBank`,
  herstel-timer. Zonder besluit niet beginnen. Dupe-tests niet nodig, wel test voor "geen PIN = geen toegang".

**E. Rest**
- E1. Capaciteit per Dodian vastleggen (nu 800 + 400 koopbaar via `bank_constants`, `configs/BankConstants.kt`).
- E2. Tutorial (`BankTutorialScript`) en worn-bonus teksten controleren op Dodian-items.
- E3. Deposit box (`content/interfaces/deposit-box`) tegen dezelfde quantity/placeholder regels naast de bank zetten.

## Buiten deze taak

Potion store, GIM-opslag, rune pouch, Dizana quiver, mobile popup-tabs, het herschrijven van de interface-layout
(blijft cache/CS2). Geen aanpassing van drop-tabellen of winkels.

## Klaar als

- [ ] Compileert (`gradlew :content:interfaces:bank:compileKotlin` of het juiste pad).
- [ ] Tests voor A1-A6 slagen (`gradlew :content:interfaces:bank:integrationTest` of de bestaande taaknaam voor `src/integration`).
- [ ] Geen knop in het settings-menu doet niets of crasht; verborgen knoppen zijn echt verborgen.
- [ ] Instellingen blijven staan na uitloggen/inloggen.
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws.

## Test in de client (door de hoofdchat)

Via de OpenRune dev-tools MCP (`docs/client-mcp.md`). Interface-id bankmain/bankside: `list_interfaces`.

1. `interact_object {nameFilter: "bank booth", option: "Bank"}` -> `screenshot {interfaceId}` + `dump_interface`.
2. Per setting: `click_component` op de knop, dan `get_var_history {sinceMs: 3000}`: verwacht varbit `bank_*` verandert.
   Log uit/in en kijk of de waarde terugkomt (`get_var_history` bij login).
3. Withdraw/deposit: `get_inventory {inventoryId: 95}` (bank) en `{inventoryId: 93}` (inventaris) vóór/na; tel items.
4. Tabs: sleep item naar de "+"-tab met `click_component` drag; controleer `bank_tab_1..9` varbits; Collapse via rechtermuismenu.
5. Placeholders: aanzetten, alles opnemen, daarna "Release placeholders" via het menu.
6. Fillers: Fill 1/10/50/X/All; `get_inventory {95}` telt `obj.bank_filler`.
7. Incinerator aanzetten, item slepen; controleer dat het slot leeg is.
8. Zoeken: `click_component` op het vergrootglas, `type_chat` de zoekterm (let op: gaat dit naar de meslayer?), item pakken.
9. Worn items: knop "Worn items", item uittrekken/deponeren, bonus-tekst vergelijken.
10. Looting bag: bag in inventaris, in bank wisselen naar bag-view, "Bank all".
11. Elke ❌-knop uit de tabel klikken en kijken of er iets raars gebeurt (`get_script_history`, serverlog op fouten).

## Open vragen (voor de gebruiker)

1. Bank PIN: willen we dat op Dodian? (Originele Dodian-server heeft geen PIN, voor zover ik weet: controleren.) Zo niet: PIN-opties bij de banker verbergen of uitzetten.
2. Bankcapaciteit op Dodian: 800 + 400 koopbaar (OSRS) of een ander getal?
3. Moeten potion store, rune pouch, GIM, Dizana quiver en "Empty containers" verborgen worden (voorstel: ja)?
4. Banktags (tag-tabs): in scope of negeren?
5. Instellingen zoals `bankops_toggle` bewaren bij uitloggen (server-handler) of mogen ze per sessie resetten?

## Voortgang

- 8 december: A1-A6 en B1 gedaan. De bank-tests draaiden nooit (de integratie-suite was niet aangesloten); nu `:content:interfaces:bank:integration`, 91 tests groen. Gevonden bug: een negatief aantal (`Int.MIN_VALUE`) uit de X-dialoog crashte; aantallen worden nu op minimaal 0 gezet. Onbekende tab-ops en tab-weergaven worden genegeerd in plaats van te crashen. B3 overgeslagen (geen bestaand patroon). B2, C, D, E wachten; B2, D en E1 hangen af van de open vragen.
- 12 december: in de client nagelopen en werkend: bank tags (tag-tab filtert), placeholders (ook "Release all placeholders" met bevestiging), fillers (10 erbij), incinerator (bevestigen na 1 seconde, item weg), zoeken en uit het zoekresultaat opnemen (juiste slot), tabweergave (Roman numeral), "Bank item options", worn items met bonussen, "Equipment Effects", "View DPS" (opent de wiki in de browser, client-zijde). Tabweergave en "Bank item options" blijven staan na uit- en inloggen. "Deposit Lock Settings" is 13 december gebouwd zoals in OSRS (pop-up, Lock-slot/Unlock-slot, Deposit inventory slaat gelockte slots over, ook in de deposit box) en in de client getest.
