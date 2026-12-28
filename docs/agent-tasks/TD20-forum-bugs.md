# TD20: bugs van het forum in de buglijst

Ontwerp. Bouwt voort op [TD19](TD19-bugtracker.md): dezelfde lijst, dezelfde Qwen, dezelfde teksten.

## Doel

Een onderwerp in Bug Reports (`https://uberon.net/viewforum.php?f=12`) komt vanzelf in de privérepo
`Eikenb00m/uberon-bugs`, en de melder krijgt antwoord in zijn onderwerp, net als in Discord.

**Hoort er niet bij:** onderwerpen verplaatsen, afbeeldingen kopiëren, de oude
Discord-kanalen overzetten, en andere delen van het forum lezen.

**Mag niet gebeuren:** een melding of antwoord dat stil verdwijnt, twee keer hetzelfde bericht van de
bot, of iemand anders dan Central die via de extensie leest of plaatst.

## Aanpakken

| Aanpak | Voor | Tegen |
|---|---|---|
| **Central haalt op (gekozen)** | Niets kwijt als Central uit staat; werkt zonder bezoekers | Elke minuut een verzoek aan de webhost |
| Forum stuurt op | Een bug komt direct binnen | Antwoorden wachten op een bezoeker; het forum moet een wachtrij bijhouden |
| Alleen de openbare feed lezen | Geen extensie nodig | De bot kan niets terugzeggen |

De eigenaar koos op 28 december 2026 voor de eerste, met een losse extensie en een eigen gebruiker.

## Wat de speler ziet

```text
Speler:       [Highscores show the wrong level]
Uberon:       Thanks! Noted as bug #11.
Uberon:       What did you do right before it happened?
Speler:       I searched my own name.
Uberon:       Thanks, noted! Bug #11 is now filed under: website.
```

- Het eerste antwoord komt meestal binnen twee minuten.
- Vragen, bevestigen en de berichten bij sluiten en heropenen zijn gelijk aan Discord.
- Sluit de eigenaar de bug op GitHub, dan gaat het onderwerp na het bericht op slot. Heropenen haalt het
  slot er weer af. In Discord blijft de post open (besluit van de eigenaar, 29 december 2026).
- Het issue krijgt het label `source: forum` en een link naar het onderwerp.
- Alleen berichten van de melder zelf tellen mee.
- Berichten die op goedkeuring wachten tellen pas mee als ze zijn goedgekeurd. Vastgezette onderwerpen
  en mededelingen zijn geen bug.

## De extensie `dodian/bugtracker`

Staat in `dodian-forum`, los van `gamelink`: eigen instellingen en eigen geheim, apart aan en uit te
zetten.

- **Lezen:** geeft de goedgekeurde berichten uit het ingestelde forumdeel als platte tekst, met
  onderwerp, melder, titel en het aantal bijlagen.
- **Plaatsen:** zet een antwoord in een onderwerp in dat forumdeel, onder de naam van de botgebruiker.
  Elk antwoord heeft een nummer; hetzelfde nummer plaatst hij nooit twee keer.
- **Toegang:** elk verzoek is ondertekend, op dezelfde manier als bij `gamelink`. Zonder geldige
  handtekening, met een oud verzoek of zonder ingesteld geheim komt er niets terug.
- **Beheerpaneel:** forumdeel, botgebruiker en geheim. Het geheim wordt nooit teruggetoond.

De botgebruiker is een gewoon lid zonder beheerrechten. Zijn wachtwoord staat nergens in Central of in
de extensie.

## Central

- Nieuwe bron `forum` naast `discord`. Hij vraagt elke minuut om nieuwe berichten en kijkt bij het
  starten en elk uur 14 dagen terug, zodat later goedgekeurde berichten ook meekomen.
- Alles wat al bekend is slaat hij over, zoals nu bij Discord.
- Twee nieuwe instellingen in het blok `bugs`: het adres van het forum en het geheim. Leeg betekent
  uit; Discord werkt dan gewoon door.
- Is het forum onbereikbaar, wacht het onderwerp op goedkeuring of staat het in een ander forumdeel, dan
  probeert hij het later opnieuw, ongeveer een week lang. Bij een verwijderd onderwerp vervalt het antwoord.
- De tekst "see the Discord post" bij bijlagen wordt "see the post".

## Testen

- Extensie: een script in `tools/` voor de handtekening, het omzetten van tekst en dubbele antwoorden.
- Central: nieuwe melding, antwoord van melder en van een ander, later goedgekeurd bericht, forum
  onbereikbaar, verloren antwoord van het forum zonder dubbel bericht.
- Live: één testonderwerp van melding tot en met sluiten.

## Wat de eigenaar doet

1. De gebruiker `Uberon` aanmaken op het forum.
2. De extensie uploaden en aanzetten, en daar de drie instellingen invullen.
3. Hetzelfde geheim en het adres in de instellingen van Central zetten.
4. In de omschrijving van het forumdeel zetten dat een dupe of lek privé naar staff moet.
