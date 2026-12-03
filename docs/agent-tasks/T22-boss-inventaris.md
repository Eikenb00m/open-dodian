# T22: Boss-inventaris

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Een overzicht van elke Dodian-boss: wat hij op Dodian deed, met welke OSRS-NPC hij hier staat, en
wat er nog ontbreekt (spawn, gevecht, drops, melding). Uit dat overzicht maakt de hoofdchat
vervolgtaken T23+, één per boss die werk nodig heeft. **Deze taak schrijft geen gamecode.**

## Hoe het op Dodian werkt

Elke boss heeft op Dodian een eigen bestand in
`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/npc/` (NPC-id, stats, aanvallen,
speciale regels) en spawns en drops in de Dodian-data (dezelfde bron als de geïmporteerde spawns en
droptabellen). Bosses die daar in elk geval staan:
King Black Dragon, Kalphite Queen, Kalphite King, Dagannoth Prime, TzTok-Jad / JalTok-Jad,
Ice Queen, Black Knight Titan, San Tojalon, Venenatis (`Venenati.kt`), Mithril Dragon,
Abyssal Guardian, Ungadulu, Head Mourner, Jungle Demon, Bandit Boss, Menaphite Thug Boss,
Ogre Chieftain, `FinalBoss`. Kijk ook naar andere NPC's daar met boss-achtig gedrag (eigen
aanvallen, hoge stats, een slayer-taak in `skill/slayer/SlayerData.kt`).

## Wat er al is

- Dodian-spawns: `.data/raw-cache/map/npcs/*.toml` (Dodian-id's zijn bij de import omgezet naar
  OSRS-NPC's op naam en combat level; het commentaar in die bestanden noemt vaak de Dodian-naam).
- Dodian-droptabellen: `content/drops/src/main/resources/drops/tables/overrides/dodian/*.toml`.
- Boss kill-meldingen: `content/other/boss-kills/pack/src/main/resources/pack/configs/boss_kills.toml`.
- Upstream-bosses met een eigen gevecht: `content/bosses/*` (onder meer `kbd`, `kraken`,
  `callisto`, `chaos-elemental`, `barrows`) en de boss-DSL in `api/bosses`.
- NPC-configs (stats, combat level): `.data/raw-cache/server/npcs.toml` en de cache.

## Wat de agent moet doen

1. Maak `docs/agent-tasks/T22-resultaat.md` met per Dodian-boss één rij:

   | Kolom | Inhoud |
   |---|---|
   | Boss | Naam op Dodian |
   | Dodian-bron | Bestand en NPC-id op Dodian |
   | Hier als | De OSRS-gameval (`npc.*`) in onze spawns, of "niet gespawnd" |
   | Spawn | Bestand en tegel(s), of "ontbreekt" |
   | Gevecht | Upstream-module (`content/bosses/...`), alleen standaard NPC-combat, of "ontbreekt" |
   | Afwijkingen | Wat Dodian anders doet dan OSRS: stats, speciale aanvallen, immuniteiten, sleutel nodig |
   | Drops | De Dodian-droptabel, of "ontbreekt" |
   | Melding | Staat hij in `boss_kills.toml`? |
   | Werk | Wat er nog moet gebeuren, kort |

2. Zet onder de tabel een lijst voorgestelde vervolgtaken, met per taak de boss, wat er moet
   gebeuren, een schatting (klein/middel/groot) en Haiku of Sonnet.
3. Noteer losse vondsten (bijvoorbeeld een boss die gespawnd staat maar geen drops heeft, of een
   droptabel zonder spawn) in een aparte lijst.

## Buiten deze taak

- Geen gamecode, configs of droptabellen wijzigen: alleen het resultaatbestand schrijven.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] `docs/agent-tasks/T22-resultaat.md` bestaat met de tabel, de vervolgtaken en de losse vondsten.
- [ ] Elke rij noemt de bestanden waarop hij gebaseerd is, zodat de hoofdchat hem kan nalopen.

## Test in de client (door de hoofdchat)

Geen; de hoofdchat loopt een paar rijen steekproefsgewijs na (bijvoorbeeld de spawn van de
King Black Dragon en de Ice Queen) voordat er vervolgtaken van komen.
