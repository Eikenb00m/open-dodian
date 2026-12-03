# Vragen voor de gebruiker

Verzameld door de hoofdchat terwijl de agents werken. Beantwoorde vragen gaan naar het kopje
"Besloten" van de taak of naar de roadmap, en verdwijnen hier.

## Open

1. **Inlogachtergrond (T12):** de bovenste 18 pixels tekent de client zelf. Terugdraaien (de
   bovenkant van het plaatje, gespiegeld), een zwarte strook, of de huidige overvloeiing houden?
2. **"Read more" op het welkomstscherm (T39):** wat wordt het adres van de nieuwspagina?
3. **Wereldkaart:** de volledige OSRS-kaart met Dodian-spawns houden (nu), of alleen de kaarten van
   Dodian, zoals de eerdere poging?
4. **Commit en push:** mag ik het werk dat de agents afleveren (na nakijken en tests) per feature
   committen en naar `main` pushen, of wil je het eerst in de client zien?

5. **Boss-arena (T22-B):** `boss_area.toml` heeft ongeveer 35 kopieën van de bosses op
   (1792-1855, 4480-4543), uit oudere Dodian-data; de nieuwere Dodian heeft die arena niet meer.
   Daardoor bestaat bijna elke boss twee keer. Weghalen, of de arena houden als plek waar je alle
   bosses kunt vinden?
6. **Jungle Demon in Lumbridge (T22-B):** in `lumbridge.toml` staat een `npc.mm_demon` (de Jungle
   Demon) op 3229, 3214, midden in Lumbridge. Waarschijnlijk een importfout. Weghalen?
7. **Final Boss en Ogre Chieftain (T22):** op Dodian was de "Final Boss" een grap-NPC met 2
   hitpoints. Moeten die twee iets worden, of laten we ze weg?

8. **Deuren met crystal key en slayer 120 (T37):** op Dodian vraagt een dubbele deur op 2907, 9698
   (Taverley Dungeon) een crystal key en slayer 120, maar 120 is niet te halen bij level 99. Wat
   wordt de eis: alleen de crystal key, crystal key en slayer 99, of de deur dicht laten?
9. **Strange floor in Taverley Dungeon (T37):** Dodian vraagt 70 Agility met de crystal key, OSRS
   80 Agility. Nu: OSRS-level 80 plus de crystal key. Naar 70, zoals Dodian?
10. **Shiny key (T37):** de shiny key (om sleutels op te waarderen) heeft op Dodian geen bron;
    waarschijnlijk deelde staff hem uit. Moet hij ergens vallen of te koop zijn, of blijft het een
    staff-item?

11. **Wie verkoopt de skillcapes (T20):** op Dodian deed "Dori" dat (3080, 3509, Edgeville). Die
    id is in OSRS iemand anders (Doris, met eigen dialoog). De agent zette daar de Cape seller uit
    de Myths' Guild neer (`npc.myths_guild_cape_seller`) als verkoper. Goed zo, of een andere NPC?
12. **Max hood (T20):** op Dodian gaf "Mac" de max hood; die id is in OSRS een ander NPC. Nu geeft
    de Ranging Guild-verkoper (die ook de skillcape-hoods geeft) de max hood. Goed zo?

13. **Slayer-level om aan te vallen (T17):** Dodian geeft taken volgens zijn eigen levels (Gargoyles
    vanaf slayer 63), maar OSRS laat je een Gargoyle pas aanvallen met slayer 75. Je kunt dus een
    taak krijgen die je nog niet kunt doen. Taken alleen geven als je ook het OSRS-level hebt, de
    OSRS-aanvalseis weghalen voor Dodian-taken, of laten zoals het is?

14. **Gebieden van de mini-bosses (T22-G):** de agent tekende de gebieden "Bandit camp" en
    "Pollnivneach" (voor de gebiedsmelding) als geschatte rechthoeken. Graag in de game nakijken of
    ze kloppen; alleen spelers daarbinnen krijgen de melding.

15. **Item 13203 (T35):** op Dodian gaf optie 2 op item 13203 een "Spunky"-zin. In onze OSRS-cache
    is 13203 een masker (`obj.summer2015_mask`) dat je kunt dragen; met de Dodian-actie op optie 2
    kun je het mogelijk niet meer opzetten. Op dat item houden, of een ander item kiezen?
16. **Rainbow partyhat (T35):** Dodian's code gaf een rainbow partyhat zonder de twee genote
    partyhats weg te halen (in feite een dupe). De agent haalt nu de gebruikte genote partyhat weg.
    Goed zo?

17. **Legends' Guild-gebouw (T14-B):** de agent maakte naast de poort ook de gebouwdeur van de
    Legends' Guild voor iedereen open. Goed zo, of moet die dicht/met een eis?

## Ter info (geen vraag)

- **Prijs skillcapes:** 1,5 miljoen coins per cape, terugverkoop 1 miljoen (de echte Dodian-prijs;
  "×2" in de taak was een vergissing van de hoofdchat).

- **Fout in de NPC-import:** in de Magic Guild in Yanille stond Sedridor (`npc.head_wizard`, Wizards'
  Tower) in plaats van Wizard Distentor (`npc.guild_wizard`). T21 heeft dat rechtgezet. De import
  koppelde Dodian-NPC's op naam aan OSRS-NPC's; er kunnen meer van zulke fouten zijn. Handig om
  op te letten als je de spawns naloopt.
- **Barrows-reparatie (T36):** die was op Dodian nooit af (de code meldt alleen "WIP: Repair!").
  Daarom niets overgenomen; de OSRS-reparatie blijft. Wil je toch Dodian's idee (Karil's crossbow
  met een Seercull, Ahrim's staff met een Master wand), zeg het dan.
