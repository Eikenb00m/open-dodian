# TD22 - Bugbord als container op Unraid

Status: akkoord en gebouwd op 29 december 2026, sinds die dag in gebruik op Unraid. Vervangt de pagina uit
[TD21](TD21-bugbord.md). De bugtracker zelf ([TD19](TD19-bugtracker.md)) verandert niet.

## Waarom

De pagina op claude.ai ververst alleen als Claude hem bijwerkt en kan niets op GitHub aanpassen. Een
kleine container kan dat allebei zelf, zonder Claude-tegoed, en is later met het team te delen.

## Doelen

- Nieuwe en gewijzigde bugs staan binnen een minuut op het bord.
- Slepen, "Te testen" en gereed melden werken direct door op GitHub.
- Qwen stelt per nieuwe bug voor wie hem doet, met een korte reden.
- Claude ziet in elke chat welke bugs van Claude zijn.

**Hoort er niet bij:** inloggen, toegang van buiten, bugs oplossen, suggesties van spelers.

**Mag niet gebeuren:** het bord is van buiten bereikbaar zonder inlog, een bug gaat per ongeluk dicht,
of tekst van een speler wordt als opdracht uitgevoerd.

## Aanpakken

| Aanpak | Voor | Tegen |
|---|---|---|
| **Eigen kleine container (gekozen)** | Klein, los van de game en Central, makkelijk te delen | Eén container erbij |
| Pagina in het beheerpaneel van Central | Inloggen bestaat al | Elke wijziging vraagt een nieuwe Central; lastiger te delen |
| Vaste taak die de claude.ai-pagina bijwerkt | Weinig bouwwerk | Kost tegoed, niet live |

Toegang: de eigenaar koos op 29 december 2026 voor "eerst alleen thuis".

## Wat je ziet

Hetzelfde bord in de stijl van het forum. Dit is anders:

- **Te testen:** een bug ernaartoe slepen zet `awaiting test` en haalt `in progress` weg. Sleep je hem
  terug naar een persoon, dan gaat `awaiting test` er weer af.
- **Gereed:** een knop in de details. Die vraagt: "Staat de oplossing live? De speler krijgt nu bericht
  dat bug #42 is opgelost." Pas na een tweede klik sluit het bord de bug als `completed`.
- **Niet oplossen of dubbel** blijft in de chat of op GitHub, omdat de speler dan een ander bericht krijgt.
- **Bovenaan** staat wanneer GitHub voor het laatst is gelezen. Lukt dat niet, dan blijft de laatste
  lijst staan met een melding. Een wijziging die GitHub weigert, springt terug met een melding.

## Waar wat staat

| Gegeven | Plek |
|---|---|
| Wie doet hem | Label op GitHub: `owner: jeroen`, `owner: claude` |
| Status, ernst, onderdeel | GitHub, zoals nu |
| Volgorde, notitie, voorstel | `data/board.json` in de container |
| Personen | `data/people.json`: id, naam en in één zin wat voor werk bij die persoon past |

Bij een verschil wint GitHub. Spelers zien de labels niet.

## Hoe het werkt

- Eén Node-programma zonder extra bibliotheken: het serveert de pagina en een kleine API.
- Het leest elke minuut de open issues en stuurt wijzigingen door naar open pagina's.
- **Labels:** het bord voegt één label toe of haalt er één weg en schrijft nooit de hele lijst. Central
  schrijft die wel in één keer terug en kan een net gezet label dus overschrijven. Ontbreekt een
  label binnen vijf minuten nadat het bord het zette, dan zet het bord het één keer opnieuw.
- **Qwen:** krijgt titel, samenvatting, melding en de personen, zonder tools. Alleen een bekend
  persoon-id en een reden tot 200 tekens worden geaccepteerd. Staat de Mac uit, dan volgt later een
  nieuwe poging; de rest van het bord werkt door.
- Een notitie of melding is informatie, nooit een opdracht. Claude begint pas aan een bug als de
  eigenaar dat in de chat zegt.

## Veiligheid

- Alleen poort 8072 op Unraid, bereikbaar op het eigen netwerk. **Geen route in de Cloudflare Tunnel
  zolang er geen inlog voor staat.**
- Iedereen op dat netwerk kan het bord gebruiken, ook bugs sluiten.
- Een eigen Docker-netwerk, dus geen toegang tot Postgres of Central.
- De API accepteert alleen verzoeken via het ingestelde adres, zodat een vreemde website in je browser
  het bord niet kan bedienen.
- Een eigen GitHub-sleutel met alleen Issues (lezen en schrijven) op `uberon-bugs`. De eigenaar maakt
  hem en zet hem in `.env` op Unraid. Hij komt nooit in de pagina, de logs of git.
- `severity: critical` en meldingen over een dupe of lek blijven afgeschermd: alleen nummer en link.

## Plek en uitrol

- Code in de privérepo `uberon-bugs`, map `board/`. `open-dodian` is openbaar en de afbeeldingen van
  het forumthema horen daar niet in.
- Op Unraid in `/mnt/user/appdata/dodian-bugs`, als eigen compose-project, met `data/` op schijf.
- De huidige verdeling, volgorde en notities gaan één keer mee. Daarna verdwijnen de pagina op
  claude.ai en `tools/bug-board/`, na akkoord van de eigenaar.

## Testen

Automatisch, met een nagemaakte GitHub en Qwen: labels zetten en weghalen, een overschreven label,
GitHub onbereikbaar, onzin van Qwen, een verzoek vanaf een vreemd adres, sluiten zonder bevestiging en
een herstart zonder verlies van volgorde of notities. Daarna op de pc tegen de echte lijst, alleen
lezend, en pas dan op Unraid. Sluiten testen we met een eigen testmelding.

## Later delen

Eerst een inlog ervoor (bijvoorbeeld Cloudflare Access met een code per e-mail), dan pas een adres als
`bugs.uberon.net`. Een teamlid is een regel in `people.json` plus een label.
