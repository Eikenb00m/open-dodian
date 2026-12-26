# Vragen voor de gebruiker

Verzameld door de hoofdchat terwijl de agents werken. Beantwoorde vragen gaan naar het kopje
"Besloten" hieronder (en naar de taak of de roadmap), met de taak die het uitvoert.

## Open

(geen)

## Besloten

| Vraag | Besluit | Uitvoering |
|---|---|---|
| Final Boss en Ogre Chieftain (T22), geparkeerd | Niet doen. Varrock Sewers blijven zoals ze zijn (bestaande OSRS-spawns: giant rats, spinnen, skeletten, zombies, ghosts); er komen geen 10 ratten met 2 hp bij. Ogre Chieftains staan al in de Ogre Enclave (id 4362, 9 spawns) als gewone ogres zonder Dodian-stats of drops — oude unfinished content, niets eraan doen. JalTok-Jad bij 3326,3333 ook laten zoals het is. | Geen |
| Gebieden van de mini-bosses (T22-G) | De minibossen (Bandit Boss, Menaphite Thug Boss, Pollnivneach Bandit Boss, Dwayne) blijven staan, maar worden getrokken naar de andere bosses en hun mechanics: gebiedsmeldingen, drops, kill-meldingen via `enum.dodian_bosses` / `dodian_miniboss_areas`, zoals T22-D en T22-E. | T22-G |
| Inlogachtergrond, bovenste 18 pixels | Zwarte strook | T12 |
| "Read more" op het welkomstscherm | Gaat naar het adres uit het admin-paneel; geparkeerd tot het samenvoegen met de Central Server | T39 ⏸️ |
| Wereldkaart | Volledige OSRS-kaart met Dodian-spawns (zoals nu) | Niets te doen |
| Commit en push | Ja, per feature naar `main` na nakijken en tests | Gedaan |
| Boss-arena (`boss_area.toml`) | Weghalen; elke boss alleen op zijn echte Dodian-plek | T22-B |
| Jungle Demon in Lumbridge | Weghalen (importfout) | T22-B |
| Crystal key-deur op 2907, 9698 (slayer 120) | Deur dicht laten, zoals in de praktijk op Dodian | T37-B |
| Strange floor in Taverley Dungeon | 70 Agility plus de crystal key, zoals Dodian | T37-B |
| Shiny key | Red, orange, yellow en crystal key samen craften tot één shiny key (alle vier weg), met 90 Crafting | T37-B |
| Capes | Edgeville (Dori, 3080, 3509): teamcapes. Legends' Guild: één verkoper voor skillcapes met hood (2725, 3369) en Mac (2735, 3370) | T20-B |
| Mac | Neerzetten zoals Dodian: max cape en max hood voor 13,37M bij max total level | T20-B |
| Slayer-level om aan te vallen | De aanvalseis volgt de Dodian-taaklevels, zodat elke taak doenbaar is | T17-B |
| Item 13203 ("Spunky"-zinnen) | Weglaten; het masker blijft een gewoon OSRS-item | T35-B |
| Rainbow partyhat | De gebruikte partyhat verdwijnt (geen dupe), zoals de agent het bouwde | Niets te doen |
| Legends' Guild-gebouwdeur | Open voor iedereen | Niets te doen |
| Dragon Dungeon | Smoke Dungeon: draken in 12946 en 13202, 12690 en de route erheen leeg, KBD achter de poort (5 dragon bones, noted of los, in de inventaris) | T24-A |
| Kalphite King | Volledig geschrapt | T22-F |
| Reizen | Alleen de standaard teleports; teleport-sprites, boat-teleports en reis-NPC's later | T25-T27 ⏸️ |
| Anti-bot-rust | Geen "You take a rest"-melding bij gathering-skills | Nooit overnemen |
| XP-lampen | Geen Dodian-lampen of eventpakketten; lampen via de Genie, plus meer random events, ook met eigen kamer en hun outfits | T34, T34-B |
| Genegeerd random event | Speler teleporteert naar een willekeurige tegel op het plein van Yanille (later misschien een jail) | T34 |
| Settings verbergen | Alleen de league-instellingen; de rest blijft staan | TD9 |
| Layouts | Alle OSRS-layouts, ook mobiel; pre-EoC is niet van toepassing | TD9 |
| Bank PIN | Ja, werkend maken | TD10 D |
| Banktags | Ja, moeten werken | TD10 C2 |
| Bankcapaciteit | Gebruiker heeft geen voorkeur; voorlopig OSRS (800 + 400 koopbaar) | TD10 E1 |
| Potion storage (bank) | Voorlopig niet gebruiken, knop verbergen | TD10 B2 |
| GIM-opslag (bank) | Voorlopig overslaan; hoort bij een latere Group Ironman-modus (dan pas bouwen) | TD10 B2, later GIM |
| Dizana's quiver in de bank | Ja, toevoegen | TD10 B2 |
| Empty containers (bank) | Ja, toevoegen | TD10 B2 |
| Accountregistratie (26 december) | Spelers maken hun account op een phpBB-forum op een gewone webhost; daar ook wachtwoord en e-mail wijzigen. Forumnaam = inlognaam = display name. Bestaande accounts claimen geen forumaccount. E-mailactivatie aan. Nooit een wachtwoord in platte tekst over de lijn: het forum stuurt alleen een hash, in een ondertekende aanvraag via een Cloudflare Tunnel. De extensie krijgt een eigen repo `dodian-forum`. Tunneldomein: later. | TD4/TD5 |
| Adres van het forum (26 december) | Het hoofddomein, geen `forum.`-subdomein; PHP 8.3. De tunnel naar Central komt op `api.` | TD3, `docs/livegang-todo.md` stap 6 |
| 2FA (26 december) | Belangrijk, en zelf bouwen in onze forumextensie; niet de verouderde phpBB-extensie gebruiken. Later, na de koppeling van het forum | TD17 |
| Highscores (26 december) | Op het forum: elke skill (sailing inbegrepen), Overall op totaal level, en een skillerlijst (combat level 3). Moderators staan erin, administrators en eigenaars niet. Iconen van de OSRS Wiki (Category:Skill_icons), lokaal in de extensie. | T42, deel 2 van TD4/TD5 |

## Ter info (geen vraag)

- **Prijs skillcapes:** 1,5 miljoen coins per cape, terugverkoop 1 miljoen (de echte Dodian-prijs;
  "×2" in de taak was een vergissing van de hoofdchat).
- **Fout in de NPC-import:** de import koppelde Dodian-NPC's op naam aan OSRS-NPC's. Zo stond
  Sedridor in de Magic Guild (rechtgezet in T21) en staan er zombies waar Dodian ratten had. Er
  kunnen meer van zulke fouten zijn; let erop bij het nalopen van de spawns (T11).
- **Barrows-reparatie (T36):** die was op Dodian nooit af ("WIP: Repair!"); de OSRS-reparatie
  blijft.
