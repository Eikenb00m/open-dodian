# T38: Pronoun-dropdown en de character designer afmaken

**Model:** Sonnet · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

In de character designer (het scherm bij een nieuw account, en bij de Makeover Mage) kies je je
voornaamwoorden (He/him, She/her, They/them), en de dropdown blijft staan op wat je koos. Wat er in
het scherm verder ontbreekt ten opzichte van OSRS, werkt ook.

## Wat er al is

- `content/other/player-design/.../PlayerDesignScript.kt`: opent `interface.player_design` voor nieuwe
  accounts, kit- en kleurknoppen, man/vrouw, en `component.player_design:pronouns_buttons`
  (`ifSetEvents` op slots 0..8; `comsub - 1` wordt `appearance.pronoun`), confirm sluit.
- Bekend probleem (roadmap 4.8): de dropdown springt terug naar He/him, en sommige onderdelen voelen
  alsof ze ontbreken.
- Makeover Mage: `content/areas/city/rimmington/.../MakeoverMageScript.kt`.

## Hoe Jagex het bouwt

Zoek in [osrs-dumps](https://github.com/Joshua-F/osrs-dumps) `interface/player_design.if3` en de
clientscripts die het gebruikt (zoek in `script/` naar `player_design` en `pronoun`). Daar zie je
welke var (varbit/varp) de dropdown leest om zijn tekst te tonen, welke scripts bij openen draaien
(`onload`), en welke componenten en ops er zijn. Vermoedelijk moet de server die var zetten (en
eventueel een clientscript draaien) als je een pronoun kiest en als het scherm opent.

## Wat de agent moet doen

1. Uitzoeken welke var en scripts de pronoun-dropdown gebruikt; die zetten bij openen (de huidige
   keuze) en bij kiezen. De keuze moet ook na uit- en inloggen blijven (kijk of `appearance.pronoun`
   al bewaard wordt).
2. De rest van het scherm vergelijken met de dump: welke knoppen of onderdelen hebben geen handler
   of geen events? Maak ze werkend, of meld wat er ontbreekt en waarom het niet kan.
3. Tests alleen voor eigen logica als die er komt (wiring hoeft niet).

## Buiten deze taak

- Het uiterlijk van het scherm zelf (komt uit de cache).
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Id-reeks

Geen nieuwe id's verwacht. Nodig: meld het.

## Klaar als

- [ ] Compileert, `checkGamevals` meldt niets nieuws.
- [ ] Verslag: welke var/scripts, wat er verder ontbrak en wat je eraan deed.

## Test in de client (door de hoofdchat)

Nieuw account of Makeover Mage: They/them kiezen, de dropdown blijft op They/them; opnieuw openen en
na opnieuw inloggen ook.
