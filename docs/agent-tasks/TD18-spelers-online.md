# TD18: spelers online op het forum

Goedgekeurd in de chat op 27 december 2026. Bouwplan: [TD18-bouwplan.md](TD18-bouwplan.md).

## Doel

Een zijblok in Board3 Portal toont hoeveel spelers er in totaal in de game online zijn, zodat
bezoekers zien dat de server leeft (aanname, niet door de gebruiker bevestigd).

```
┌ Players online ──────┐
│          12          │
└──────────────────────┘
```

## Gedrag

- Alleen het totaal, geen regels per world en geen spelersnamen (keuze van de gebruiker).
- Het totaal is de som van `players` van alle worlds in `GET /worlds.js` van Central. Daar staan
  alleen worlds in die aanstaan.
- 0 spelers wordt als `0` getoond.
- Het forum bewaart het getal 60 seconden. Het blok ververst bij het laden van een pagina.
- Bij een storing staat er "Currently unavailable", geen oud getal. Het forum wacht hooguit 2
  seconden en probeert het daarna 30 seconden niet opnieuw.
- De beheerder voegt het blok toe in het ACP en kan het links of rechts zetten.

## Grenzen

- Geen wijziging in de code van Central of de gameserver.
- Geen instellingen voor het blok, geen JavaScript, geen grafiek of geschiedenis.
- `dodian/gamelink` moet blijven werken als Board3 Portal uitstaat.
- PHP 7.4 tot 8.3.

## Aanpak

| Aanpak | Afweging |
|---|---|
| **`/worlds.js` lezen (gekozen)** | Bestaat al. Vraagt één extra regel in de Cloudflare Tunnel, die de launcher (TD8) ook nodig heeft. Maakt de adressen van de worlds openbaar; de client heeft die toch nodig. |
| Ondertekend adres in Central | Houdt de adressen privé, maar vraagt een wijziging en uitrol van Central. |
| Database van Central lezen | Zou de database openstellen voor de webhost. Afgevallen. |

Het blok komt in `dodian/gamelink`, omdat die extensie de verbinding met Central al heeft.

## Nodig voor livegang

`https://api.uberon.net/worlds.js` geeft nu 404 (gemeten 27 december 2026). De tunnel moet precies
dit pad doorgeven. Dat doet de gebruiker, of de hoofdchat na akkoord.
