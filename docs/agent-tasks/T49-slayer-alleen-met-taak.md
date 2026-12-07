# T49: slayer-monsters alleen met taak

**Model:** Sonnet · **Status:** 🔧 agent bezig · **Bug:** B19

## Doel

Monsters die je op Dodian alleen met een slayer-taak mag aanvallen, kun je hier ook alleen
aanvallen als je die taak hebt.

## Hoe het op Dodian werkt

Zoek in `../ub3r-monorepo/game-server` waar Dodian een aanval weigert zonder taak (grep "slayer",
"task", "assigned", "You need a slayer task"). Noteer in `T49-resultaat.md`: welke monsters, het
bericht, en of een slayer-level ook meetelt (bestand en regel).

## Wat er al is

- Slayer-module van T17: `content/skills/slayer` (taken, masters, level-eisen). Lees eerst hoe een
  taak opgeslagen is en of er al een "aanvallen mag niet"-check is (T17 deed de level-eis).
- Data hoort in de cache (enum/dbtable), niet in een Kotlin-lijst; zie `AGENTS.md`.

## Wat de agent moet doen

1. Onderzoek, resultaat in `T49-resultaat.md`.
2. Leg de lijst "alleen met taak" vast in de cache (een kolom in de bestaande slayer-dbtable, of een
   enum) en weiger de aanval zonder taak met het Dodian-bericht.
3. Tests: de check zelf (met en zonder taak, juist monster, ander monster).

## Eigen id's

enum 64610-64614, dbrow 50060-50099, varbit 64610-64614 (controleer vrij).

## Buiten deze taak

Mazchna's spawn en de slayer-dialogen niet aanpassen. Geen cache-build, server of commit.
Code die gegenereerde accessors gebruikt die nog niet bestaan: schrijf hem toch en meld het; de
hoofdchat bouwt de cache.

## Klaar als

- [ ] Compileert (op nieuwe gegenereerde accessors na), tests geschreven; `T49-resultaat.md` klaar.

## Test in de client (door de hoofdchat)

Zo'n monster aanvallen zonder taak: geweigerd met het bericht. Met taak: gewoon vechten.
