# T16: Fletching overnemen uit OpenRune PR 262

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

Spelers kunnen fletchen zoals in OSRS, met OSRS-XP: pijlschachten en bogen snijden, bogen
spannen, pijlen, darts en bolts maken, crossbows bouwen, en de Fletching-cape werkt.

## Hoe het op Dodian werkt

Dodian (`../ub3r-monorepo/game-server/src/main/kotlin/net/dodian/uber/game/skill/fletching/`)
heeft een kleine subset van OSRS:

- Knife op logs: alleen oak t/m magic geeft shortbow (u) en longbow (u); knife op gewone logs
  geeft arrow shafts.
- Bowstring op een unstrung bow: bogen spannen.
- Feather op arrow shaft: headless arrows (15 tegelijk); arrowtips op headless arrows: bronze t/m
  dragon arrows.
- Feather op dart tip: bronze t/m rune darts.
- Geen bolts en geen crossbows. Levels zijn gelijk aan OSRS, de XP is verhoogd.

Alles wat Dodian heeft, zit ook in OSRS. Volledige OSRS-fletching met OSRS-XP dekt Dodian dus
helemaal; er hoeft niets Dodian-eigens bij.

## Wat er al is

- [OpenRune PR 262](https://github.com/OpenRune/OpenRune-Server/pull/262) (open, niet gemerged,
  branch `pr/fletching`): een complete OSRS Fletching-skill in een nieuwe module
  `content/skills/fletching/` met pack. 20 bestanden, ongeveer 3.000 regels:
  - `pack/.../FletchingTables.kt` (dbtables met alle recepten), `fletching_anim.toml`,
    `fletching_vars.toml`;
  - scripts: `CuttingEvents`, `StringingEvents`, `AttachingEvents`, `AssemblyEvents`,
    `GemTipEvents`, `FletchingAction`, `FletchingCapeScript`, enz.;
  - `src/main/resources/gamevals.toml` met eigen dbrow-, enum- en andere id's;
  - wijzigingen in `.data/gamevals/varbit.rscm` en `varp.rscm` (2 en 1 regel).
- Bekende problemen met die PR (comment van rodstern in de PR):
  - dbrow 63700-63738 botst met de `account_default_*`-rijen van
    `content/interfaces/settings/pack/src/main/resources/gamevals.toml`;
  - varbit `fletching_cape_day = 65448` botst met `sheep_shearer_saw_thing` in
    `content/quest/pack/src/main/resources/gamevals.toml`;
  - zijn fixes: [ced0505](https://github.com/rodstern/OpenRune-Server/commit/ced05058ff0ad0f7c796b4ae737eb8c6d115cb16)
    (dbrows hernummerd) en
    [fdd01a7](https://github.com/rodstern/OpenRune-Server/commit/fdd01a78f9dd64490296ec7a8759c8e63aa17c95)
    (varbit naar 65399). In deze repo kunnen die id's alsnog botsen: zelf opnieuw controleren.
- Voorbeeld van een eerder overgenomen PR: Agility uit PR 483 (`content/skills/agility/`).
- Deze repo draait rev 242. Eigen id's moeten boven wat de cache echt heeft: voor locs is dat nu
  63475, terwijl `.data/gamevals-binary/max-ids.toml` nog 63338 zegt. Niet op `max-ids.toml`
  vertrouwen.

## Wat de agent moet doen

1. Haal de PR op zonder iets te mergen:
   `git fetch upstream pull/262/head:pr/262-fletching`.
2. Neem alleen de module over: `git checkout pr/262-fletching -- content/skills/fletching`.
   Merge de branch níet: die loopt achter op upstream en zou andere bestanden terugdraaien.
3. Zet de varbit- en varp-regels uit de PR niet in `.data/gamevals/*.rscm`, maar in de eigen
   `content/skills/fletching/src/main/resources/gamevals.toml` (`[gamevals.varbit]`,
   `[gamevals.varp]`), zoals andere modules dat doen.
4. Controleer elk eigen id in die `gamevals.toml` tegen:
   - alle andere `content/**/src/main/resources/gamevals.toml` en `content/**/pack/**/gamevals.toml`;
   - de echte inhoud van de cache. Kies id's die nergens anders voorkomen; ga ervan uit dat ook
     andere tabellen dan dbrow en varbit kunnen botsen.

   Neem de hernummering van rodstern alleen over waar die hier ook vrij is.
5. Pas de code aan op de API van deze repo tot `gradlew :content:skills:fletching:compileKotlin`
   slaagt. Verander geen gedrag om het te laten compileren; meld het als iets niet aan te passen
   is.
6. Schrijf tests (verplicht volgens `AGENTS.md`, want fletching verplaatst items). Kijk naar de
   tests van `content/skills/crafting` of `content/skills/agility` voor de opzet. Dek in elk geval:
   - knife op logs: logs weg, product erbij, juiste XP;
   - een vol inventaris halverwege een make-X: de actie stopt, er gaat niets verloren;
   - spannen, pijlen en darts maken met stapels, inclusief een stapel op `Int.MAX_VALUE`;
   - het bronitem dat halverwege verdwijnt (gedropt of al op): geen dupe;
   - van elk item het totaal vóór en na klopt met wat de actie hoort te doen.
7. Controleer een handvol XP- en level-waarden tegen de OSRS Wiki (bijvoorbeeld oak shortbow (u)
   level 20 en 16,5 XP, magic longbow level 85 en 91,5 XP, rune arrows level 75). Meld
   afwijkingen; pas ze alleen aan als de PR echt fout zit.

## Buiten deze taak

- Geen andere modules aanpassen, ook het starterspakket niet (zie de vraag hieronder).
- De cache niet bouwen, de server niet starten, niet committen en niet in de client inloggen:
  dat doet de hoofdchat.
- De branch `pr/262-fletching` niet mergen of pushen.

## Klaar als

- [ ] `gradlew :content:skills:fletching:compileKotlin` slaagt.
- [ ] De nieuwe tests slagen (`gradlew :content:skills:fletching:test` of `:integration`).
- [ ] `gradlew :or-cache:checkGamevals` meldt niets nieuws voor fletching.
- [ ] Een lijst van elk id dat gewijzigd is ten opzichte van de PR, met het oude en nieuwe id.
- [ ] Een lijst van de API-aanpassingen en eventuele XP-afwijkingen.

## Test in de client (door de hoofdchat)

Na `freshCache` en een herstart, met een account dat de spullen krijgt via `::item`:

1. Knife op logs, oak logs en magic logs: het make-X-scherm verschijnt met de juiste opties;
   shafts en bogen komen in de inventaris, XP volgens de Wiki.
2. Bowstring op een unstrung bow: gespannen boog, XP.
3. Feather op arrow shafts, dan arrowtips: headless arrows en daarna pijlen.
4. Feather op dart tips: darts.
5. Bolts en een crossbow (stock, limbs, string).
6. Level te laag: de juiste melding en geen items weg.
7. Fletching-cape: emote en de dagelijkse perk.

## Besloten

- Geen knife in het starterspakket: spelers kopen of vinden er zelf een (2 december 2026).
