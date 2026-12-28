# Wat we aan OpenRune kunnen bijdragen

Onderzocht op 28 december 2026 tegen OpenRune `main` op `fe87af638` (revisie 243). "Past" betekent dat
git de commit zonder conflict op die versie kan zetten. Dat zegt nog niet dat hij ook
bouwt.

**Fix 1, 2 en 3 zijn op 28 december getest op 243 en als pull request verstuurd:**

| # | Branch | Pull request |
|---|---|---|
| 1 | `fix/examine-item` | [OpenRune/OpenRune-Server#695](https://github.com/OpenRune/OpenRune-Server/pull/695) |
| 2 | `fix/keep-original-clientscripts` | [OpenRune/OpenRune-Server#696](https://github.com/OpenRune/OpenRune-Server/pull/696) |
| 3 | `fix/database-reconnect` | [OpenRune/OpenRune-Server#697](https://github.com/OpenRune/OpenRune-Server/pull/697) |

Na de review van 28 december zijn 1 en 3 aangepast. **Onze eigen server heeft de verbeterde versie van 3 nog niet:**
is de database onbereikbaar, dan kan het spel daar seconden stilstaan. Neem de commits van `fix/database-reconnect`
over in `main`.

Aanpassingen na een reactie doe je in werkmap `build/pr-openrune`. Laat de branches staan tot de pull request is
afgehandeld. De rest van de lijst is nog niet op 243 gebouwd.

## Eerst: kleine fixes die iedereen raken

Bij de eerste vier is nagekeken dat de oude code nog in OpenRune staat.

| # | Wat | Commit | Past | Waarom nuttig |
|---|---|---|---|---|
| 1 | Item-examine doet niets: de marktprijs voor clientscript 6003 moet een lang getal (`long`) zijn | `c4c2b2747` | ja | Twee regels, zichtbaar voor elke speler. De volgorde hoeft niet te veranderen; onze eigen versie wijkt daarin nog af van live |
| 2 | RuneLite-overlays (banktags, chattijden, vriendenlijst) vallen weg omdat elke cache-build alle clientscripts opnieuw compileert | `9afda9639` | ja | Twee regels. Op 243 wijken zonder de fix 10.344 van de 10.345 scripts af, met de fix 2. Een bestaande cache heeft één `freshCache` nodig |
| 3 | De database wordt niet opnieuw verbonden na een verbroken verbinding; daarna kan niemand meer inloggen | `87c5c86e2` | ja | Met test. Belangrijk voor elke server die 's nachts leeg is |
| 4 | Een web in Yanille doorsnijden teleporteert je naar de Wilderness: een transportregel geldt voor hetzelfde object overal | `7e5fb229c` | 1 bestand | Met test. Kleine aanpassing nodig |
| 5 | Schuifbalken in de instellingen, en geen fout meer bij een onbekend clienttype | `fd169d8a4` | ja | Klein. Nakijken of het op 243 nog speelt |

Voor Central (`OpenRune/OpenRune-Central-Server`):

| # | Wat | Commit | Waarom nuttig |
|---|---|---|---|
| 6 | Elke login op een world met een inlogbeperking verbreekt de verbinding met Central | `737a9fb` | De fout staat nog in hun `main`. De test leunt op ons beheerpaneel en moet los herschreven worden |

## Daarna: losse functies

Vraag eerst op hun Discord of in een issue of ze het willen.

| Wat | Commits | Past | Opmerking |
|---|---|---|---|
| Kijkrichting en loopafstand per NPC-spawn | `ed34d0e9b` | ja | Met test; oude kaarten blijven gelijk |
| Onderdelen uitzetten in `game.yml` (`disabled-script-packages`) | deel van `b1691955f` | nee | Alleen de schakelaar en zijn test; het verplaatsen van quests is van ons |
| Moderne muziek per gebied | `c6a41cafa` | ja | Muziek voor 35 gebieden. Bevat ook een wijziging in de Wilderness |
| Bank-PIN, containers legen, extra bankvakken | `5899ae72e`, `ef6e5e5fe` | nee | OpenRune heeft de bank zelf verbouwd (624). Alleen de PIN en de tests zijn kansrijk |
| Instellingen: klikken, buitmeldingen, ontbrekende rijen | `f546c7476`, `2c12cf820`, `ba631ab96` | nee | Opdelen in kleine stukken |
| Looting bag | `010eb54e3`, `678cd3321` | nee | Vergelijk met wat zij al hebben |
| Meldknop met het echte OSRS-scherm | `92926ed59` | nee | Losmaken van onze staff-commando's |
| Random events met eigen kamers | `80fc4a4d4`, `a3b8cdce1` | 1 bestand | Bouwt op eerdere commits; de uitgang naar Yanille moet eruit |

## Niet aanbieden

| Wat | Reden |
|---|---|
| WebSocket | OpenRune heeft een eigen versie, met certificaten (`d54918bff`) |
| Fletching en extra vergrendelde bankvakken | Staan al in OpenRune (262, 624) |
| Dizana's quiver | Er ligt al een pull request (569). Daar kunnen we op reageren |
| Handel tussen spelers | Er ligt al een pull request (632). Onze duels kunnen daar later op aansluiten |
| Terug naar revisie 241 | Alleen voor onze webclient |
| Yanille-start, Dodian-bosses, -winkels, -sleutels, -slayer, -capes, -teleports en droptabellen | Dodian |
| Forumkoppeling, Discord-rollen, highscores en beheerpaneel | Voor onze opzet gemaakt. Het beheerpaneel kan interessant zijn, maar is te groot zonder overleg |
| `deploy/`, `docs/agent-tasks/` | Onze eigen server |

## Zo maak je een bijdrage

Eén onderwerp per pull request, vanaf een verse `upstream/main` en nooit vanaf onze `main`, want dan
gaan alle Dodian-commits mee.

```bash
git fetch upstream
git worktree add -b fix/examine-item build/pr-examine upstream/main
cd build/pr-examine
git cherry-pick c4c2b2747
```

1. Bouw en test op 243, met de cache van die versie. Onze eigen server blijft op 241.
2. Haal verwijzingen naar onze taken (`TD11`) en naar Dodian uit de code en het commitbericht.
3. Push naar je fork en open daar de pull request. Die fork is open-dodian zelf (`origin`):

   ```bash
   git push origin fix/examine-item
   ```

4. Beschrijf wat je ziet zonder de fix en hoe je hem hebt getest.

Voorgestelde volgorde: 1, 2, 3, 6, 4, 5. De eerste drie zijn klein en los te beoordelen.
