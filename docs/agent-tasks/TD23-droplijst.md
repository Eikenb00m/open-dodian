# TD23: Droplijst op het forum

**Status:** ✏️ ontwerp goedgekeurd op 29 december 2026 · [bouwplan](TD23-bouwplan.md)

## Doel

Spelers zien op het forum wat elk monster op Uberon dropt: de Dodian-drops, niet die van OSRS. Met
item-iconen, en zoeken op monster of item.

Besloten door de gebruiker (29 december 2026):

- Een losse forumplugin.
- De lijst staat in een eigen kleine container op Unraid, los van Central.
- Geen getallen voor de kansen, alleen Always, Common, Uncommon, Rare en Very rare.
- De gameworlds maken de lijst niet bij het opstarten; er komen er meer.

## Gekozen aanpak

| Aanpak | Voor en tegen |
|---|---|
| **Export op de pc, losse container deelt hem uit** (gekozen) | Geen nieuwe servercode, en een storing raakt alleen de droplijst. Eén container meer |
| Zelfde export, Central deelt hem uit | Geen extra container, maar nieuwe routes in het programma dat ook de logins doet |
| Export direct naar de webhost | Minder code, maar de lijst staat dan alleen bij het forum |
| Elke gameworld stuurt de lijst naar Central | Altijd gelijk aan de world, maar dubbel werk per world bij het opstarten |

```text
droptabellen + cache ──exportDropList──► map droplist/ ──kopiëren──► container dodian-droplist
                                                                       │ api.uberon.net/droplist
                       forumplugin (bewaart een kopie) ◄──lijst────────┤
                       browser van de speler           ◄──iconen───────┘
```

## Wat er al is

- 63 Dodian-tabellen in `content/drops/src/main/resources/drops/tables/overrides/dodian`. Live staat
  `overrides-only: true`, dus andere NPC-tabellen doen niet mee.
- `ItemSpriteDumper` in de cachebibliotheek `dev.or2:tools` tekent item-iconen naar PNG. Nog niet
  geprobeerd op onze cache van 243.
- `exportSaveCatalog` in `or-cache`: hetzelfde patroon, een exporttaak die de cache leest.
- `ext/dodian/gamelink` in het forum: voorbeeld voor het ophalen met een bewaarde kopie.

## Onderdelen

### 1. Export (open-dodian)

`gradlew :or-cache:exportDropList` schrijft de map `droplist/` met `drops.json` en `icons/<id>.png`.

- Alleen iconen van items die in de lijst staan: ongeveer 300 stuks, elk 36x32 pixels zoals in de game. PNG, want de iconen zijn getekende
  3D-modellen; SVG levert niets op.
- `package_unraid.sh` draait de export mee en zet het resultaat als apart pakket naast dat van de
  gameserver. Zo horen lijst en server bij dezelfde versie.
- De export stopt met een foutmelding bij een onbekend item of monster, of een icoon dat niet lukt.

Per monster: naam, combat level en drops. Per drop: item, aantal, zeldzaamheid en eventueel een
voorwaarde, zoals "Only with a ring of wealth".

| Zeldzaamheid | Kans per kill | Regels nu, ongeveer |
|---|---|---|
| Always | gegarandeerd | - |
| Common | 1 op 25 of vaker | 160 |
| Uncommon | 1 op 100 tot 1 op 25 | 149 |
| Rare | 1 op 1000 tot 1 op 100 | 74 |
| Very rare | zeldzamer dan 1 op 1000 | 11 |

- `drops.json` bevat **geen** kansen of gewichten. De volgorde is op zeldzaamheid en dan op naam, zodat
  ook die niets verraadt.
- NPC's uit één tabel worden één monster. Hetzelfde item met hetzelfde aantal wordt één regel, met de
  kansen opgeteld.
- Noted items tonen het gewone icoon en "(noted)". Clue scrolls tonen hun niveau.
- De gedeelde tabel van de Kalphite Queen wordt één regel "Rare drop table", zonder inhoud.
- De Brimstone key krijgt de voorwaarde "Only on a Konar task".

### 2. Container `dodian-droplist`

- nginx met de map `droplist/`, alleen lezen. Geen eigen code, geen geheimen, geen poort op Unraid.
- Een eigen netwerk `dodian-droplist` met alleen de tunnel erbij, dus geen toegang tot Postgres of Central.
- `/droplist/drops.json` en `/droplist/icons/<id>.png`; al het andere geeft 404.
- Bijwerken is de map vervangen, zonder herstart. Iconen mogen lang bewaard blijven; hun adres bevat de
  versie van de lijst, zodat een nieuw icoon meteen zichtbaar is.
- In de Cloudflare Tunnel komt een eigen regel voor `api.uberon.net/droplist`. Dat doet de gebruiker.

### 3. Forumplugin (dodian-forum)

Losse extensie `ext/dodian/droplist`, die ook zonder `gamelink` werkt, met de pagina
`/app.php/droplist` en een link in het menu.

```text
Drop list            [ zoek een monster of item...  ]

Black dragon (level 227)
[icoon] Dragon bones          1    Always
[icoon] Black dragonhide      1    Always
[icoon] Runite bar            1    Common
```

- Zoeken op item toont welke monsters het droppen.
- Teksten in het Engels, in de stijl van het forum. Zichtbaar voor gasten, net als de highscores.
- Haalt de lijst hoogstens eens per dag (of meteen met "Refresh now" in het beheer) op en bewaart de laatste goede kopie. Is de container weg,
  dan blijft de pagina werken; zonder kopie staat er "temporarily unavailable".
- Het adres van de lijst is instelbaar in het ACP.

## Buiten deze taak

- Kisten, pickpockets en stalls.
- Pets uit `dbtable.pet_drops`: die horen nu alleen bij monsters zonder Dodian-tabel.
- Een aparte lijst per realm. Alle worlds draaien dezelfde server, dus dezelfde drops.

## Let op

open-dodian is openbaar, dus de exacte kansen staan nu al leesbaar in de TOML-bestanden op GitHub. De
droplijst verbergt ze op het forum, maar niet voor wie de repo kent.

## Klaar als

- [ ] De export geeft 63 tabellen, een icoon voor elk item, en nergens een kans of gewicht.
- [ ] Tests voor de grenzen van de zeldzaamheid, het samenvoegen en het
      terugvallen op de bewaarde kopie.
- [ ] De iconen zijn met het oog vergeleken met de client.
- [ ] De pagina werkt op uberon.net, ook met de container uit.

## Gewijzigd tijdens het bouwen (29 december 2026)

Dit gaat voor op de tekst hierboven.

- **Pagina:** per monster een blok met plaatje, naam en level links en gekleurde vakjes per drop rechts, onder de titelbalk "Dodian's Drop List". Geen tabellen en geen locatie.
- **Voorwaarden:** zijn eruit. De Brimstone key staat niet in de lijst (geen Konar-taken); van drops met en zonder ring of wealth staat alleen de kans zonder ring erin.
- **Monsterplaatjes:** `monsters/<key>.png`, hoogstens 128x150, 40 graden gedraaid met het gezicht naar de drops. Correcties per NPC staan in `MonsterRenderer.kt`; kijk die na bij een nieuwe cache.
- **Coins:** het icoon hangt af van het aantal (995 tot 1004, grenzen uit de cache). Dit geldt alleen voor coins.
- **Inpakken:** `bash tools/scripts/package_unraid.sh droplist` maakt alleen de droplijst en laat het gamepakket met rust.
