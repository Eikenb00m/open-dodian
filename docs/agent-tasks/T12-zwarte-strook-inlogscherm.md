# T12: Zwarte strook boven het inlogscherm

**Model:** Haiku · **Status:** 📄 uitgewerkt, klaar voor een agent

## Doel

De bovenste 18 pixels van het inlogscherm tekent de client zelf. Daar komt een strakke zwarte
strook (besloten 3 december) in plaats van de gespiegelde, overvloeiende strook van nu.

## Wat er al is

- Admin-portaal (andere repo): `../uber-osrs-portal/server/repo/images.js`, functie
  `clientBackground`: maakt de bovenste `LOGO_TOP` (18) rijen symmetrisch en laat de `STRIP_FADE`
  (12) rijen eronder overvloeien. Tests in `../uber-osrs-portal/test/files.test.js`.
  **Let op:** die repo heeft al ongecommitte wijzigingen (`server/app.js`, `images.js`,
  `files.test.js`, `Branding.jsx`, `styles.css`) van een eerdere sessie; laat die staan en werk
  eroverheen, niets terugdraaien.
- Server-pack: `content/other/login/pack/src/main/resources/pack/title/background.png` is het plaatje
  zoals het portaal het wegschrijft (met de overvloeiing erin);
  `login-source/background.png` is het origineel. `PackTitleBackground.kt` zet het in de cache.

## Wat de agent moet doen

1. In `clientBackground`: de bovenste 18 rijen volledig zwart (RGB 0, 0, 0), geen spiegeling en geen
   overvloeiing meer. `STRIP_FADE` en de spiegelcode weg.
2. Tests in het portaal bijwerken (`npm test` in `../uber-osrs-portal`).
3. `pack/title/background.png` opnieuw maken uit `login-source/background.png` met de nieuwe
   functie (een klein node-script in de portal-map dat `clientBackground` aanroept; script daarna
   weggooien). Controleer dat de bovenste 18 rijen zwart zijn en de rest gelijk aan het origineel.

## Buiten deze taak

- Het logo en de rest van de branding-pagina.
- De cache niet bouwen, de server niet starten, niet committen en niet inloggen.

## Klaar als

- [ ] Portal-tests slagen.
- [ ] Het nieuwe `background.png` heeft een zwarte strook van 18 pixels.

## Test in de client (door de hoofdchat)

Na `buildCache`: inlogscherm openen, bovenaan een strakke zwarte strook zonder overgang.
